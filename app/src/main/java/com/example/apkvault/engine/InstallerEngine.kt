package com.example.apkvault.engine

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageInfo
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.apkvault.data.BackupStorageManager
import com.example.apkvault.utils.ZipUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

class InstallerEngine(
    private val context: Context,
    private val storageManager: BackupStorageManager
) {

    companion object {
        private const val ACTION_INSTALL_STATUS = "com.example.apkvault.INSTALL_STATUS"
        private const val EXTRA_SESSION_ID = "com.example.apkvault.SESSION_ID"
    }

    interface InstallListener {
        fun onInstallStarted()
        fun onInstallSuccess(packageName: String?)
        fun onInstallFailed(errorMessage: String?)
        fun onUserConfirmationRequired(intent: Intent)
    }

    private var activeListener: InstallListener? = null
    private var installReceiver: BroadcastReceiver? = null

    fun setListener(listener: InstallListener?) {
        this.activeListener = listener
    }

    /**
     * Installs an APK or APKS backup file.
     * Works on files inside internal/external storage (including SD card) or content URIs.
     */
    suspend fun installBackup(
        filePath: String,
        listener: InstallListener
    ) = withContext(Dispatchers.Main) {
        setListener(listener)
        activeListener?.onInstallStarted()

        val isApks = filePath.endsWith(".apks")
        if (isApks) {
            installApksFlow(filePath)
        } else {
            installApkFlow(filePath)
        }
    }

    private suspend fun installApkFlow(filePath: String) {
        try {
            // Register receiver for PackageInstaller session
            registerInstallReceiver()

            withContext(Dispatchers.IO) {
                val packageInstaller = context.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                params.setInstallLocation(PackageInfo.INSTALL_LOCATION_PREFER_EXTERNAL)
                
                // Get app package details if possible to pre-configure session
                var tempFile: File? = null
                try {
                    val pathForParsing = if (filePath.startsWith("content://")) {
                        val temp = File(context.cacheDir, "temp_install_${System.currentTimeMillis()}.apk")
                        storageManager.openInputStream(filePath).use { input ->
                            temp.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        tempFile = temp
                        temp.absolutePath
                    } else {
                        filePath
                    }
                    val packageInfo = context.packageManager.getPackageArchiveInfo(pathForParsing, 0)
                    if (packageInfo != null) {
                        params.setAppPackageName(packageInfo.packageName)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                        }
                    }
                } catch (e: Exception) {
                    // Ignore parsing failure and let installer handle it
                } finally {
                    tempFile?.delete()
                }

                val sessionId = packageInstaller.createSession(params)
                val session = packageInstaller.openSession(sessionId)

                session.use { activeSession ->
                    val inputStream = storageManager.openInputStream(filePath)
                    val outputStream = activeSession.openWrite("base.apk", 0, -1)
                    
                    inputStream.use { input ->
                        outputStream.use { output ->
                            input.copyTo(output)
                        }
                    }
                    
                    val intent = Intent(ACTION_INSTALL_STATUS).apply {
                        `package` = context.packageName
                        putExtra(EXTRA_SESSION_ID, sessionId)
                    }
                    
                    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    } else {
                        PendingIntent.FLAG_UPDATE_CURRENT
                    }
                    
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        sessionId,
                        intent,
                        flags
                    )
                    
                    activeSession.commit(pendingIntent.intentSender)
                }
            }
        } catch (e: Exception) {
            cleanupReceiver()
            activeListener?.onInstallFailed("Failed to initiate APK install session: ${e.localizedMessage}")
        }
    }

    private suspend fun installApksFlow(filePath: String) {
        val tempDir = File(context.cacheDir, "install_apks_${System.currentTimeMillis()}")
        if (!tempDir.exists()) {
            tempDir.mkdirs()
        }

        try {
            registerInstallReceiver()

            withContext(Dispatchers.IO) {
                // 1. Unzip APKS contents
                val extractedFiles = storageManager.openInputStream(filePath).use { zipStream ->
                    ZipUtils.unzip(zipStream, tempDir)
                }

                val baseApkFile = File(tempDir, "base.apk")
                if (!baseApkFile.exists()) {
                    throw Exception("Missing base.apk inside backup.")
                }

                // 2. Read manifest details if manifest exists
                val packageInstaller = context.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                params.setInstallLocation(PackageInfo.INSTALL_LOCATION_PREFER_EXTERNAL)
                
                val manifestFile = File(tempDir, "manifest.json")
                if (manifestFile.exists()) {
                    try {
                        val manifestStr = manifestFile.readText()
                        val manifest = com.example.apkvault.model.ApksManifest.fromJsonString(manifestStr)
                        params.setAppPackageName(manifest.packageName)
                    } catch (e: Exception) {
                        // Suppress manifest reading errors and fallback to base.apk parsing
                    }
                }

                // Attempt package name parsing from base.apk
                try {
                    val packageInfo = context.packageManager.getPackageArchiveInfo(baseApkFile.absolutePath, 0)
                    if (packageInfo != null) {
                        params.setAppPackageName(packageInfo.packageName)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                        }
                    }
                } catch (e: Exception) {
                    // Suppress
                }

                // 3. Create Session
                val sessionId = packageInstaller.createSession(params)
                val session = packageInstaller.openSession(sessionId)

                session.use { activeSession ->
                    // 4. Stream all APK files
                    extractedFiles.forEach { apkFile ->
                        if (apkFile.isFile && apkFile.name.endsWith(".apk")) {
                            val outputStream = activeSession.openWrite(apkFile.name, 0, apkFile.length())
                            apkFile.inputStream().use { input ->
                                outputStream.use { output ->
                                    input.copyTo(output)
                                }
                            }
                        }
                    }

                    // 5. Commit session
                    val intent = Intent(ACTION_INSTALL_STATUS).apply {
                        `package` = context.packageName
                        putExtra(EXTRA_SESSION_ID, sessionId)
                    }
                    
                    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    } else {
                        PendingIntent.FLAG_UPDATE_CURRENT
                    }
                    
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        sessionId,
                        intent,
                        flags
                    )
                    
                    activeSession.commit(pendingIntent.intentSender)
                }
            }
        } catch (e: Exception) {
            cleanupReceiver()
            tempDir.deleteRecursively()
            activeListener?.onInstallFailed("Failed to initiate APKS install session: ${e.localizedMessage}")
        }
    }

    private fun registerInstallReceiver() {
        cleanupReceiver()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                if (intent == null || intent.action != ACTION_INSTALL_STATUS) return

                val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                val packageName = intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)

                when (status) {
                    PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                        // User needs to confirm the installation (triggers standard OS install confirmation UI)
                        val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(Intent.EXTRA_INTENT)
                        }
                        if (confirmIntent != null) {
                            // Launch activity context flags
                            confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            activeListener?.onUserConfirmationRequired(confirmIntent)
                        } else {
                            activeListener?.onInstallFailed("Failed to launch confirmation dialog")
                            cleanupReceiver()
                        }
                    }
                    PackageInstaller.STATUS_SUCCESS -> {
                        activeListener?.onInstallSuccess(packageName)
                        cleanupReceiver()
                    }
                    else -> {
                        activeListener?.onInstallFailed(message ?: "Installation failed with status code: $status")
                        cleanupReceiver()
                    }
                }
            }
        }

        installReceiver = receiver
        val filter = IntentFilter(ACTION_INSTALL_STATUS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
    }

    fun cleanupReceiver() {
        installReceiver?.let { receiver ->
            try {
                context.unregisterReceiver(receiver)
            } catch (e: Exception) {
                // Ignore
            }
            installReceiver = null
        }
    }
}
