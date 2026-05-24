package com.example.apkvault.engine

import android.content.Context
import android.os.Build
import com.example.apkvault.data.BackupStorageManager
import com.example.apkvault.model.AppInfoModel
import com.example.apkvault.model.ApksManifest
import com.example.apkvault.model.DeviceInfo
import com.example.apkvault.utils.ZipUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ExtractorEngine(
    private val context: Context,
    private val storageManager: BackupStorageManager
) {

    /**
     * Extracts an app and returns the path/URI of the saved backup.
     */
    suspend fun extractApp(
        appInfo: AppInfoModel,
        onProgress: (Float) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val cleanAppName = appInfo.appName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        
        if (appInfo.isSplitApk) {
            extractSplitApp(appInfo, cleanAppName, onProgress)
        } else {
            extractSingleApp(appInfo, cleanAppName, onProgress)
        }
    }

    private suspend fun extractSingleApp(
        appInfo: AppInfoModel,
        cleanAppName: String,
        onProgress: (Float) -> Unit
    ): String {
        val fileName = "${cleanAppName}_v${appInfo.versionName}_${appInfo.packageName}.apk"
        val sourceFile = File(appInfo.sourceDir)
        if (!sourceFile.exists()) {
            throw Exception("Source APK file not found at: ${appInfo.sourceDir}")
        }

        onProgress(0.1f)
        val result = storageManager.createBackupFile(fileName, "application/vnd.android.package-archive")
        
        onProgress(0.3f)
        val totalBytes = sourceFile.length()
        var bytesCopied = 0L

        FileInputStream(sourceFile).use { input ->
            result.outputStream.use { output ->
                val buffer = ByteArray(1024 * 64)
                var bytes = input.read(buffer)
                while (bytes >= 0) {
                    output.write(buffer, 0, bytes)
                    bytesCopied += bytes
                    if (totalBytes > 0) {
                        val progress = 0.3f + 0.7f * (bytesCopied.toFloat() / totalBytes)
                        onProgress(progress.coerceAtMost(0.99f))
                    }
                    bytes = input.read(buffer)
                }
            }
        }
        onProgress(1.0f)
        return result.filePath
    }

    private suspend fun extractSplitApp(
        appInfo: AppInfoModel,
        cleanAppName: String,
        onProgress: (Float) -> Unit
    ): String {
        val fileName = "${cleanAppName}_v${appInfo.versionName}_${appInfo.packageName}.apks"
        val tempDir = File(context.cacheDir, "extract_${appInfo.packageName}_${System.currentTimeMillis()}")
        if (!tempDir.exists()) {
            tempDir.mkdirs()
        }

        try {
            onProgress(0.1f)
            val filesToZip = mutableMapOf<String, File>()
            
            // 1. Copy base APK
            val baseSourceFile = File(appInfo.sourceDir)
            if (!baseSourceFile.exists()) {
                throw Exception("Base APK file not found at: ${appInfo.sourceDir}")
            }
            val baseTempFile = File(tempDir, "base.apk")
            baseSourceFile.copyTo(baseTempFile, overwrite = true)
            filesToZip["base.apk"] = baseTempFile
            
            onProgress(0.2f)

            // 2. Copy splits
            val splitFilesList = mutableListOf<String>()
            splitFilesList.add("base.apk")
            
            val totalSplitsCount = appInfo.splitSourceDirs.size
            appInfo.splitSourceDirs.forEachIndexed { index, splitPath ->
                val sourceSplit = File(splitPath)
                if (sourceSplit.exists()) {
                    val splitName = sourceSplit.name
                    val tempSplitFile = File(tempDir, splitName)
                    sourceSplit.copyTo(tempSplitFile, overwrite = true)
                    filesToZip[splitName] = tempSplitFile
                    splitFilesList.add(splitName)
                }
                
                val progressStep = 0.2f + 0.3f * ((index + 1).toFloat() / totalSplitsCount)
                onProgress(progressStep)
            }

            // 3. Create manifest.json
            val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            dateFormat.timeZone = TimeZone.getTimeZone("UTC")
            val isoDate = dateFormat.format(Date())

            val abis = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                Build.SUPPORTED_ABIS.toList()
            } else {
                listOf(Build.CPU_ABI, Build.CPU_ABI2)
            }

            val densityDpi = context.resources.displayMetrics.densityDpi
            val densityName = when {
                densityDpi <= 120 -> "ldpi"
                densityDpi <= 160 -> "mdpi"
                densityDpi <= 240 -> "hdpi"
                densityDpi <= 320 -> "xhdpi"
                densityDpi <= 480 -> "xxhdpi"
                else -> "xxxhdpi"
            }

            val locale = Locale.getDefault().toString()

            val manifest = ApksManifest(
                appName = appInfo.appName,
                packageName = appInfo.packageName,
                versionName = appInfo.versionName,
                versionCode = appInfo.versionCode,
                createdAt = isoDate,
                files = splitFilesList,
                device = DeviceInfo(
                    sdk = Build.VERSION.SDK_INT,
                    abis = abis,
                    density = densityName,
                    locale = locale
                )
            )

            onProgress(0.6f)

            // 4. Zip all files
            val result = storageManager.createBackupFile(fileName, "application/octet-stream")
            ZipUtils.createApks(filesToZip, manifest.toJsonString(), result.outputStream)
            
            onProgress(1.0f)
            return result.filePath

        } finally {
            // Clean up temporary directory
            tempDir.deleteRecursively()
        }
    }
}
