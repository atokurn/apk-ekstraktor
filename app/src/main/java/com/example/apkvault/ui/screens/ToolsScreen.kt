package com.example.apkvault.ui.screens

import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.PlayForWork
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.apkvault.theme.CrimsonRed
import com.example.apkvault.theme.GlowingGreen
import com.example.apkvault.theme.SurfaceBorder
import com.example.apkvault.theme.TextSecondary
import com.example.apkvault.ui.components.GlassCard
import com.example.apkvault.viewmodel.AppViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

@Composable
fun ToolsScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val backups by viewModel.backups.collectAsState()
    val isBatchExtracting by viewModel.isBatchExtracting.collectAsState()
    val batchStatusMessage by viewModel.batchStatusMessage.collectAsState()

    var showClearBackupsDialog by remember { mutableStateOf(false) }

    // File picker launcher for SD Card / Storage installer
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                viewModel.installExternalBackup(uri)
            }
        }
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("System Tools", style = MaterialTheme.typography.headlineMedium)

        // 1. Batch extraction progress box if running
        AnimatedVisibility(visible = isBatchExtracting || batchStatusMessage.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Batch Extractor Status", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(batchStatusMessage, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (isBatchExtracting) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        // 2. Storage Installer Card (SD Card APK installer)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.FileOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Install from SD Card / Storage", style = MaterialTheme.typography.titleMedium)
                    Text("Select and install any .apk or .apks file directly from your device storage or SD Card.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        documentPickerLauncher.launch(
                            arrayOf(
                                "application/vnd.android.package-archive", // APK
                                "application/octet-stream",               // APKS / General
                                "application/zip",                       // APKS
                                "*/*"                                    // General fallback
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = Color.Black),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PlayForWork, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Browse")
                }
            }
        }

        // 3. Export App List Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.ImportExport,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Export Application List", style = MaterialTheme.typography.titleMedium)
                    Text("Share the list of all your installed apps and their versions in JSON format.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { exportAppList(context, viewModel) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Export")
                }
            }
        }

        // 4. Cleanup Card
        val backupSizeSum = backups.sumOf { it.fileSize }
        val backupSizeFormatted = Formatter.formatShortFileSize(context, backupSizeSum)

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.CleaningServices,
                    contentDescription = null,
                    tint = CrimsonRed,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Clean Backups Storage", style = MaterialTheme.typography.titleMedium)
                    Text("Current backups space: $backupSizeFormatted (${backups.size} files). Clean up files to free up space.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { showClearBackupsDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                    shape = RoundedCornerShape(12.dp),
                    enabled = backups.isNotEmpty()
                ) {
                    Text("Clear")
                }
            }
        }
    }

    // Clear confirmation dialog
    if (showClearBackupsDialog) {
        AlertDialog(
            onDismissRequest = { showClearBackupsDialog = false },
            title = { Text("Delete All Backups?") },
            text = { Text("This will permanently delete all extracted .apk and .apks files inside your active backup folder. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        backups.forEach { viewModel.deleteBackup(it) }
                        showClearBackupsDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = CrimsonRed)
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearBackupsDialog = false }) {
                    Text("Cancel")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

/**
 * Serializes application details and launches share sheet.
 */
private fun exportAppList(context: android.content.Context, viewModel: AppViewModel) {
    try {
        val array = JSONArray()
        viewModel.filteredApps.value.forEach { app ->
            val obj = JSONObject().apply {
                put("appName", app.appName)
                put("packageName", app.packageName)
                put("versionName", app.versionName)
                put("versionCode", app.versionCode)
                put("isSystemApp", app.isSystemApp)
                put("isSplitApk", app.isSplitApk)
                put("apkSize", app.apkSize)
            }
            array.put(obj)
        }

        val jsonStr = array.toString(2)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "APK Vault App List Export")
            putExtra(Intent.EXTRA_TEXT, jsonStr)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Export App List"))
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
