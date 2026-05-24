package com.example.apkvault.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.core.content.FileProvider
import com.example.apkvault.model.BackupFileType
import com.example.apkvault.model.BackupModel
import com.example.apkvault.model.CompatibilityStatus
import com.example.apkvault.model.ValidationStatus
import com.example.apkvault.theme.CrimsonRed
import com.example.apkvault.theme.GlowingGreen
import com.example.apkvault.theme.NeonYellow
import com.example.apkvault.theme.SurfaceBorder
import com.example.apkvault.theme.TextSecondary
import com.example.apkvault.ui.components.AsyncAppIcon
import com.example.apkvault.ui.components.GlassCard
import com.example.apkvault.ui.components.StatusBadge
import com.example.apkvault.viewmodel.AppViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupsScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val backups by viewModel.backups.collectAsState()
    val isScanningBackups by viewModel.isScanningBackups.collectAsState()

    var activeDetailBackup by remember { mutableStateOf<BackupModel?>(null) }
    var backupToDelete by remember { mutableStateOf<BackupModel?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        // Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Backup Library", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = if (backups.isEmpty()) "No backups created yet" else "${backups.size} backups available",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            IconButton(
                onClick = { viewModel.loadBackups() },
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh backups")
            }
        }

        if (isScanningBackups) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Loading and validating backups...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        } else if (backups.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("No backup files found.", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Go to the Apps tab, select an application, and click Extract to create your first backup.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(backups, key = { it.filePath }) { backup ->
                    BackupItemCard(
                        backup = backup,
                        onItemClick = { activeDetailBackup = backup },
                        onInstallClick = { viewModel.installBackup(backup) },
                        onShareClick = { shareBackupFile(context, backup) },
                        onDeleteClick = { backupToDelete = backup }
                    )
                }
            }
        }
    }

    // Delete Confirmation Dialog
    if (backupToDelete != null) {
        val backup = backupToDelete!!
        AlertDialog(
            onDismissRequest = { backupToDelete = null },
            title = { Text("Delete Backup?") },
            text = { Text("Are you sure you want to permanently delete the backup file for ${backup.appName}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteBackup(backup)
                        backupToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = CrimsonRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { backupToDelete = null }) {
                    Text("Cancel")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // Backup Details Bottom Sheet
    if (activeDetailBackup != null) {
        val backup = activeDetailBackup!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeDetailBackup = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            tonalElevation = 8.dp
        ) {
            BackupDetailsSheetContent(
                backup = backup,
                onInstall = {
                    viewModel.installBackup(backup)
                    activeDetailBackup = null
                },
                onShare = { shareBackupFile(context, backup) },
                onDismiss = { activeDetailBackup = null }
            )
        }
    }
}

@Composable
fun BackupItemCard(
    backup: BackupModel,
    onItemClick: () -> Unit,
    onInstallClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current
    val sizeText = Formatter.formatShortFileSize(context, backup.fileSize)

    val validationColor = when (backup.validationStatus) {
        ValidationStatus.VALID -> GlowingGreen
        ValidationStatus.WARNING -> NeonYellow
        ValidationStatus.INVALID -> CrimsonRed
        ValidationStatus.UNKNOWN -> TextSecondary
    }

    val compatColor = when (backup.compatibilityStatus) {
        CompatibilityStatus.COMPATIBLE -> GlowingGreen
        CompatibilityStatus.WARNING -> NeonYellow
        CompatibilityStatus.INCOMPATIBLE -> CrimsonRed
        CompatibilityStatus.UNKNOWN -> TextSecondary
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onItemClick
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncAppIcon(packageName = backup.packageName, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(backup.appName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "v${backup.versionName} • $sizeText",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                StatusBadge(
                    text = backup.fileType.name,
                    backgroundColor = if (backup.fileType == BackupFileType.APKS) GlowingGreen else MaterialTheme.colorScheme.primary,
                    textColor = if (backup.fileType == BackupFileType.APKS) GlowingGreen else MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Diagnostic Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusBadge(
                    text = "Integrity: ${backup.validationStatus.name}",
                    backgroundColor = validationColor,
                    textColor = validationColor
                )
                StatusBadge(
                    text = "Compat: ${backup.compatibilityStatus.name}",
                    backgroundColor = compatColor,
                    textColor = compatColor
                )
            }

            // Warnings if any
            if (backup.validationStatus == ValidationStatus.INVALID || backup.compatibilityStatus == CompatibilityStatus.INCOMPATIBLE) {
                Spacer(modifier = Modifier.height(8.dp))
                val errMsg = backup.validationMessage ?: backup.compatibilityMessage ?: "Critical backup error"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(CrimsonRed.copy(alpha = 0.1f))
                        .border(1.dp, CrimsonRed.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(errMsg, style = MaterialTheme.typography.bodySmall, color = CrimsonRed)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(SurfaceBorder))
            Spacer(modifier = Modifier.height(4.dp))

            // Quick actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonRed)
                }
                IconButton(onClick = onShareClick) {
                    Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(
                    onClick = onInstallClick,
                    enabled = backup.validationStatus != ValidationStatus.INVALID && backup.compatibilityStatus != CompatibilityStatus.INCOMPATIBLE
                ) {
                    Icon(
                        Icons.Default.InstallMobile,
                        contentDescription = "Install / Restore",
                        tint = if (backup.validationStatus != ValidationStatus.INVALID && backup.compatibilityStatus != CompatibilityStatus.INCOMPATIBLE) GlowingGreen else TextSecondary.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
fun BackupDetailsSheetContent(
    backup: BackupModel,
    onInstall: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sizeText = Formatter.formatShortFileSize(context, backup.fileSize)
    val dateText = remember(backup.createdAt) { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(backup.createdAt)) }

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
            AsyncAppIcon(packageName = backup.packageName, modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(backup.appName, style = MaterialTheme.typography.headlineSmall)
                Text(backup.packageName, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Diagnostic information
        Text("Validation Diagnostic", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DiagnosticRow(label = "Validation Status", status = backup.validationStatus.name, msg = backup.validationMessage)
            DiagnosticRow(label = "Compatibility Status", status = backup.compatibilityStatus.name, msg = backup.compatibilityMessage)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Metadata
        Text("Backup Metadata", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InfoRow(label = "Version", value = "v${backup.versionName} (${backup.versionCode})")
            InfoRow(label = "Backup Date", value = dateText)
            InfoRow(label = "File Size", value = sizeText)
            InfoRow(label = "Backup Format", value = backup.fileType.name)
            InfoRow(label = "File Path", value = backup.filePath.substringAfterLast("/"))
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
            
            IconButton(
                onClick = onShare,
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
            }

            Button(
                onClick = onInstall,
                enabled = backup.validationStatus != ValidationStatus.INVALID && backup.compatibilityStatus != CompatibilityStatus.INCOMPATIBLE,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GlowingGreen,
                    contentColor = Color.Black
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.InstallMobile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Restore App")
            }
        }
    }
}

@Composable
fun DiagnosticRow(label: String, status: String, msg: String?) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        if (!msg.isNullOrEmpty() && msg != "APK is valid" && msg != "Backup is valid" && msg != "Compatible with this device" && msg != "Signatures match") {
            Spacer(modifier = Modifier.height(4.dp))
            Text(msg, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

/**
 * Triggers standard Android share sheet.
 */
private fun shareBackupFile(context: Context, backup: BackupModel) {
    try {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = if (backup.fileType == BackupFileType.APKS) "application/octet-stream" else "application/vnd.android.package-archive"
            
            val uri = if (backup.filePath.startsWith("content://")) {
                Uri.parse(backup.filePath)
            } else {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(backup.filePath))
            }
            
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        
        val chooser = Intent.createChooser(shareIntent, "Share Backup File: ${backup.appName}")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
