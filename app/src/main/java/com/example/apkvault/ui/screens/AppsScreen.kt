package com.example.apkvault.ui.screens

import android.text.format.Formatter
import java.io.File
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.apkvault.model.AppInfoModel
import com.example.apkvault.theme.GlowingGreen
import com.example.apkvault.theme.NeonYellow
import com.example.apkvault.theme.SurfaceBorder
import com.example.apkvault.theme.TextSecondary
import com.example.apkvault.ui.components.AsyncAppIcon
import com.example.apkvault.ui.components.GlassCard
import com.example.apkvault.ui.components.StatusBadge
import com.example.apkvault.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val apps by viewModel.filteredApps.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    
    val filterUser by viewModel.filterUserApps.collectAsState()
    val filterSystem by viewModel.filterSystemApps.collectAsState()
    val filterSingle by viewModel.filterSingleApk.collectAsState()
    val filterSplit by viewModel.filterSplitApk.collectAsState()

    val selectedApps by viewModel.selectedApps.collectAsState()
    val extractionStatus by viewModel.extractionStatus.collectAsState()
    val extractionProgress by viewModel.extractionProgress.collectAsState()

    var activeDetailApp by remember { mutableStateOf<AppInfoModel?>(null) }
    var showFilters by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Search & Refresh
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.searchQuery.value = it },
                    placeholder = { Text("Search apps or package name...", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(20.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.searchQuery.value = "" }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = SurfaceBorder,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { viewModel.scanInstalledApps() },
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                        .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh list")
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { showFilters = !showFilters },
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (showFilters) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                            RoundedCornerShape(12.dp)
                        )
                        .border(
                            1.dp,
                            if (showFilters) MaterialTheme.colorScheme.primary else SurfaceBorder,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Icon(
                        Icons.Default.FilterList,
                        contentDescription = "Filters",
                        tint = if (showFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Expandable Filter Chips
            AnimatedVisibility(visible = showFilters) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(8.dp)
                ) {
                    Text("Filters", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = filterUser,
                            onClick = { viewModel.filterUserApps.value = !filterUser },
                            label = { Text("User Apps") },
                            leadingIcon = if (filterUser) { { Icon(Icons.Default.Check, modifier = Modifier.size(16.dp), contentDescription = null) } } else null
                        )
                        FilterChip(
                            selected = filterSystem,
                            onClick = { viewModel.filterSystemApps.value = !filterSystem },
                            label = { Text("System Apps") },
                            leadingIcon = if (filterSystem) { { Icon(Icons.Default.Check, modifier = Modifier.size(16.dp), contentDescription = null) } } else null
                        )
                        FilterChip(
                            selected = filterSingle,
                            onClick = { viewModel.filterSingleApk.value = !filterSingle },
                            label = { Text("Single APK") },
                            leadingIcon = if (filterSingle) { { Icon(Icons.Default.Check, modifier = Modifier.size(16.dp), contentDescription = null) } } else null
                        )
                        FilterChip(
                            selected = filterSplit,
                            onClick = { viewModel.filterSplitApk.value = !filterSplit },
                            label = { Text("Split APK") },
                            leadingIcon = if (filterSplit) { { Icon(Icons.Default.Check, modifier = Modifier.size(16.dp), contentDescription = null) } } else null
                        )
                    }
                }
            }

            // Main App List
            if (isScanning) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Scanning installed applications...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            } else if (apps.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No applications found.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        AppItemCard(
                            app = app,
                            isSelected = selectedApps.contains(app.packageName),
                            isMultiSelectActive = selectedApps.isNotEmpty(),
                            extractionStatus = extractionStatus[app.packageName],
                            extractionProgress = extractionProgress[app.packageName] ?: 0f,
                            onToggleSelection = { viewModel.toggleSelection(app.packageName) },
                            onItemClick = {
                                if (selectedApps.isNotEmpty()) {
                                    viewModel.toggleSelection(app.packageName)
                                } else {
                                    activeDetailApp = app
                                }
                            },
                            onExtractClick = { viewModel.extractApp(app) }
                        )
                    }
                }
            }
        }

        // Floating Batch Action Button
        AnimatedVisibility(
            visible = selectedApps.isNotEmpty(),
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        ) {
            FloatingActionButton(
                onClick = { viewModel.extractBatch() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(56.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Archive, contentDescription = "Extract batch")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Extract Batch (${selectedApps.size} apps)", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.width(12.dp))
                    IconButton(
                        onClick = { viewModel.clearSelection() },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    // App Details Bottom Sheet
    if (activeDetailApp != null) {
        val app = activeDetailApp!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeDetailApp = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            tonalElevation = 8.dp
        ) {
            AppDetailsSheetContent(
                app = app,
                extractionStatus = extractionStatus[app.packageName],
                extractionProgress = extractionProgress[app.packageName] ?: 0f,
                onExtract = {
                    viewModel.extractApp(app)
                    activeDetailApp = null
                },
                onDismiss = { activeDetailApp = null }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppItemCard(
    app: AppInfoModel,
    isSelected: Boolean,
    isMultiSelectActive: Boolean,
    extractionStatus: String?,
    extractionProgress: Float,
    onToggleSelection: () -> Unit,
    onItemClick: () -> Unit,
    onExtractClick: () -> Unit
) {
    val context = LocalContext.current
    val sizeText = Formatter.formatShortFileSize(context, app.apkSize)

    GlassCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onItemClick,
                    onLongClick = onToggleSelection
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelectActive) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelection() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.padding(end = 8.dp)
                )
            }

            AsyncAppIcon(
                packageName = app.packageName,
                modifier = Modifier.size(52.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${app.packageName} • v${app.versionName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (app.isSplitApk) {
                        StatusBadge(
                            text = "Split APK (${app.splitSourceDirs.size + 1} files)",
                            backgroundColor = GlowingGreen,
                            textColor = GlowingGreen
                        )
                    } else {
                        StatusBadge(
                            text = "Single APK",
                            backgroundColor = MaterialTheme.colorScheme.primary,
                            textColor = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = sizeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Extraction Status or Action
            when (extractionStatus) {
                "Extracting..." -> {
                    CircularProgressIndicator(
                        progress = { extractionProgress },
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 3.dp
                    )
                }
                "Success" -> {
                    StatusBadge(
                        text = "Backed Up",
                        backgroundColor = GlowingGreen,
                        textColor = GlowingGreen
                    )
                }
                else -> {
                    TextButton(
                        onClick = onExtractClick,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("Extract")
                    }
                }
            }
        }
    }
}

@Composable
fun AppDetailsSheetContent(
    app: AppInfoModel,
    extractionStatus: String?,
    extractionProgress: Float,
    onExtract: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sizeText = Formatter.formatShortFileSize(context, app.apkSize)
    
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
    val installDate = remember(app.installTime) { dateFormatter.format(Date(app.installTime)) }
    val updateDate = remember(app.updateTime) { dateFormatter.format(Date(app.updateTime)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        // App header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncAppIcon(packageName = app.packageName, modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(app.appName, style = MaterialTheme.typography.headlineSmall)
                Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Info table
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoRow(label = "Version Name", value = app.versionName)
            InfoRow(label = "Version Code", value = app.versionCode.toString())
            InfoRow(label = "Total Size", value = sizeText)
            InfoRow(label = "Install Date", value = installDate)
            InfoRow(label = "Last Update", value = updateDate)
            InfoRow(label = "App Type", value = if (app.isSystemApp) "System Application" else "User Installed Application")
            InfoRow(label = "File Format", value = if (app.isSplitApk) "Split APK (.apks)" else "Single APK (.apk)")
        }

        if (app.isSplitApk) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Split Components", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Base
                Text("• base.apk (${Formatter.formatShortFileSize(context, File(app.sourceDir).length())})", style = MaterialTheme.typography.bodyMedium)
                // Splits
                app.splitSourceDirs.forEach { splitPath ->
                    val file = File(splitPath)
                    val splitSize = if (file.exists()) Formatter.formatShortFileSize(context, file.length()) else "unknown size"
                    Text("• ${file.name} ($splitSize)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            ) {
                Text("Close")
            }
            
            Button(
                onClick = onExtract,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Archive, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Extract Backup")
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
