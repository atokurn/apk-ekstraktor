package com.example.apkvault.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.apkvault.ui.components.StatusBadge
import com.example.apkvault.viewmodel.AppViewModel

@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    // Directory Tree picker for SAF Folder
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                viewModel.updateBackupFolder(uri)
            }
        }
    )

    val isSafUsed = remember(viewModel.storageManager.getBackupDirectoryUri()) {
        viewModel.storageManager.isSafariConfigured()
    }
    
    val currentPathText = remember(viewModel.storageManager.getBackupDirectoryUri()) {
        val uri = viewModel.storageManager.getBackupDirectoryUri()
        if (uri != null && viewModel.storageManager.isSafariConfigured()) {
            // Get visible folder display name or URI path segments
            val decodedPath = uri.lastPathSegment ?: uri.path ?: "Public Folder"
            decodedPath.substringAfterLast(":")
        } else {
            "Internal App Directory (Private fallback)"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        // 1. Folder Selection Settings
        Text("Storage Options", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Backup Folder Location", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Current: $currentPathText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Google Play requires Scoped Storage. Selecting a public directory like Downloads or SD Card allows you to easily share and view backup files in your file manager.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (isSafUsed) {
                        TextButton(
                            onClick = {
                                viewModel.storageManager.clearBackupDirectory()
                                viewModel.loadBackups() // Refresh lists
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = CrimsonRed)
                        ) {
                            Text("Reset Folder")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Button(
                        onClick = { folderPickerLauncher.launch(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Select Public Folder")
                    }
                }
            }
        }

        // 2. About & Disclaimer
        Text("About & Disclaimer", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("APK Vault v1.0 (Google Play Edition)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "This application is designed to create local backup copies of installed apps for restoration and security. It is NOT intended to bypass application licensing, modify signatures, or violate copyright policies. Restoring backups on incompatible hardware might fail due to differing CPU ABIs or API levels.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                StatusBadge(
                    text = "Play Store Target SDK: API 36",
                    backgroundColor = GlowingGreen,
                    textColor = GlowingGreen
                )
            }
        }
    }
}
