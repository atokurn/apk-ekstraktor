package com.example.apkvault.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

class BackupStorageManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("apk_vault_settings", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_BACKUP_URI = "backup_directory_uri"
    }

    /**
     * Set the backup directory tree URI chosen by the user via SAF.
     */
    fun setBackupDirectoryUri(uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            prefs.edit().putString(KEY_BACKUP_URI, uri.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Get the current backup directory tree URI. Null if not set.
     */
    fun getBackupDirectoryUri(): Uri? {
        val uriStr = prefs.getString(KEY_BACKUP_URI, null) ?: return null
        return Uri.parse(uriStr)
    }

    /**
     * Returns true if a custom SAF directory is configured and has active permission.
     */
    fun isSafariConfigured(): Boolean {
        val uri = getBackupDirectoryUri() ?: return false
        val persistedUriPermissions = context.contentResolver.persistedUriPermissions
        return persistedUriPermissions.any { it.uri == uri && it.isWritePermission }
    }

    /**
     * Clear custom SAF directory and revert to app-specific fallback.
     */
    fun clearBackupDirectory() {
        prefs.edit().remove(KEY_BACKUP_URI).apply()
    }

    /**
     * Gets the fallback app-specific directory for backups.
     */
    fun getFallbackDirectory(): File {
        val dir = File(context.getExternalFilesDir(null), "APKVaultBackups")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Create a backup file in the active storage (either SAF or fallback) and return its OutputStream.
     * @param fileName The name of the file (e.g. "AppName_v1.0.apk")
     * @param mimeType The mime type (e.g. "application/vnd.android.package-archive")
     */
    fun createBackupFile(fileName: String, mimeType: String): OpenBackupResult {
        val treeUri = getBackupDirectoryUri()
        if (treeUri != null && isSafariConfigured()) {
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
            if (rootDoc != null && rootDoc.exists()) {
                // Check if file already exists
                val existingFile = rootDoc.findFile(fileName)
                existingFile?.delete()

                val newFile = rootDoc.createFile(mimeType, fileName)
                    ?: throw Exception("Failed to create file in public folder: $fileName")
                
                val outputStream = context.contentResolver.openOutputStream(newFile.uri)
                    ?: throw Exception("Failed to open output stream for: $fileName")

                return OpenBackupResult(
                    outputStream = outputStream,
                    uri = newFile.uri,
                    filePath = newFile.uri.toString(),
                    name = fileName
                )
            }
        }

        // Fallback to app-specific external storage
        val fallbackDir = getFallbackDirectory()
        val targetFile = File(fallbackDir, fileName)
        if (targetFile.exists()) {
            targetFile.delete()
        }
        targetFile.createNewFile()
        val outputStream = FileOutputStream(targetFile)
        val uri = Uri.fromFile(targetFile)

        return OpenBackupResult(
            outputStream = outputStream,
            uri = uri,
            filePath = targetFile.absolutePath,
            name = fileName
        )
    }

    /**
     * Lists all backup files in the active backup directory.
     */
    fun listBackups(): List<BackupItem> {
        val items = mutableListOf<BackupItem>()
        val treeUri = getBackupDirectoryUri()

        if (treeUri != null && isSafariConfigured()) {
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
            if (rootDoc != null && rootDoc.exists()) {
                rootDoc.listFiles().forEach { file ->
                    if (file.isFile && (file.name?.endsWith(".apk") == true || file.name?.endsWith(".apks") == true)) {
                        items.add(
                            BackupItem(
                                name = file.name ?: "",
                                uri = file.uri,
                                path = file.uri.toString(),
                                size = file.length(),
                                lastModified = file.lastModified()
                            )
                        )
                    }
                }
                return items.sortedByDescending { it.lastModified }
            }
        }

        // Fallback file system scanner
        val fallbackDir = getFallbackDirectory()
        fallbackDir.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.endsWith(".apk") || file.name.endsWith(".apks"))) {
                items.add(
                    BackupItem(
                        name = file.name,
                        uri = Uri.fromFile(file),
                        path = file.absolutePath,
                        size = file.length(),
                        lastModified = file.lastModified()
                    )
                )
            }
        }
        return items.sortedByDescending { it.lastModified }
    }

    /**
     * Delete a backup file by path or Uri.
     */
    fun deleteBackup(path: String): Boolean {
        try {
            if (path.startsWith("content://")) {
                val uri = Uri.parse(path)
                val doc = DocumentFile.fromSingleUri(context, uri)
                if (doc != null && doc.exists()) {
                    return doc.delete()
                }
            } else {
                val file = File(path)
                if (file.exists()) {
                    return file.delete()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    /**
     * Open an InputStream for a backup file by path or Uri.
     */
    fun openInputStream(path: String): InputStream {
        return if (path.startsWith("content://")) {
            context.contentResolver.openInputStream(Uri.parse(path))
                ?: throw Exception("Failed to open stream for URI: $path")
        } else {
            File(path).inputStream()
        }
    }
}

data class OpenBackupResult(
    val outputStream: OutputStream,
    val uri: Uri,
    val filePath: String,
    val name: String
)

data class BackupItem(
    val name: String,
    val uri: Uri,
    val path: String,
    val size: Long,
    val lastModified: Long
)
