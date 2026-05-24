package com.example.apkvault.engine

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.apkvault.data.BackupItem
import com.example.apkvault.data.BackupStorageManager
import com.example.apkvault.model.ApksManifest
import com.example.apkvault.model.BackupFileType
import com.example.apkvault.model.BackupModel
import com.example.apkvault.model.CompatibilityStatus
import com.example.apkvault.model.ValidationStatus
import com.example.apkvault.utils.ZipUtils
import java.io.File
import java.util.zip.ZipFile

class BackupValidation(
    private val context: Context,
    private val storageManager: BackupStorageManager
) {

    /**
     * Validates a backup file and returns a BackupModel representing its status.
     */
    fun validateBackup(item: BackupItem): BackupModel {
        val fileType = if (item.name.endsWith(".apks")) BackupFileType.APKS else BackupFileType.APK
        
        return if (fileType == BackupFileType.APK) {
            validateApk(item)
        } else {
            validateApks(item)
        }
    }

    private fun validateApk(item: BackupItem): BackupModel {
        var validationStatus = ValidationStatus.VALID
        var validationMessage = "APK is valid"
        var appName = item.name.substringBefore("_v")
        var packageName = ""
        var versionName = ""
        var versionCode = 0L
        var compatibilityStatus = CompatibilityStatus.COMPATIBLE
        var compatibilityMessage = "Compatible with this device"

        // For APKs not inside content://, we can check package details directly using package manager
        var tempFile: File? = null
        try {
            val filePath = if (item.path.startsWith("content://")) {
                // Copy to temp file for package manager parsing
                val temp = File(context.cacheDir, "validate_${System.currentTimeMillis()}.apk")
                storageManager.openInputStream(item.path).use { input ->
                    temp.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                tempFile = temp
                temp.absolutePath
            } else {
                item.path
            }

            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }

            val packageInfo = context.packageManager.getPackageArchiveInfo(filePath, flags)
            if (packageInfo != null) {
                // Read properties
                packageName = packageInfo.packageName
                versionName = packageInfo.versionName ?: "1.0"
                versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    packageInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    packageInfo.versionCode.toLong()
                }

                // Load app name from APK if possible
                packageInfo.applicationInfo?.let { appInfo ->
                    appInfo.sourceDir = filePath
                    appInfo.publicSourceDir = filePath
                    try {
                        appName = context.packageManager.getApplicationLabel(appInfo).toString()
                    } catch (e: Exception) {
                        // Keep fallback appName
                    }
                }

                // Check SDK compatibility
                val minSdk = packageInfo.applicationInfo?.minSdkVersion ?: 1
                if (Build.VERSION.SDK_INT < minSdk) {
                    compatibilityStatus = CompatibilityStatus.INCOMPATIBLE
                    compatibilityMessage = "Requires newer Android version (Min SDK: $minSdk, Device: ${Build.VERSION.SDK_INT})"
                } else {
                    // Check signature mismatch with installed app
                    val sigStatus = checkSignatureMatch(packageName, packageInfo)
                    if (!sigStatus.first) {
                        compatibilityStatus = CompatibilityStatus.WARNING
                        compatibilityMessage = sigStatus.second
                    }
                }

            } else {
                validationStatus = ValidationStatus.INVALID
                validationMessage = "Android Package Manager failed to parse this APK. The file may be corrupt."
                compatibilityStatus = CompatibilityStatus.UNKNOWN
                compatibilityMessage = "Unable to verify compatibility"
            }
        } catch (e: Exception) {
            validationStatus = ValidationStatus.INVALID
            validationMessage = "Error validating APK: ${e.localizedMessage}"
            compatibilityStatus = CompatibilityStatus.UNKNOWN
            compatibilityMessage = "Unable to verify compatibility"
        } finally {
            tempFile?.delete()
        }

        return BackupModel(
            id = item.name,
            appName = appName,
            packageName = packageName.ifEmpty { item.name },
            versionName = versionName,
            versionCode = versionCode,
            filePath = item.path,
            fileType = BackupFileType.APK,
            fileSize = item.size,
            createdAt = item.lastModified,
            validationStatus = validationStatus,
            compatibilityStatus = compatibilityStatus,
            validationMessage = validationMessage,
            compatibilityMessage = compatibilityMessage
        )
    }

    private fun validateApks(item: BackupItem): BackupModel {
        var validationStatus = ValidationStatus.VALID
        var validationMessage = "Backup is valid"
        var appName = item.name.substringBefore("_v")
        var packageName = ""
        var versionName = ""
        var versionCode = 0L
        var compatibilityStatus = CompatibilityStatus.COMPATIBLE
        var compatibilityMessage = "Compatible with this device"

        var tempZipFile: File? = null
        try {
            val zipFile = if (item.path.startsWith("content://")) {
                val temp = File(context.cacheDir, "validate_${System.currentTimeMillis()}.apks")
                storageManager.openInputStream(item.path).use { input ->
                    temp.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                tempZipFile = temp
                ZipFile(temp)
            } else {
                ZipFile(File(item.path))
            }

            zipFile.use { zip ->
                val manifestEntry = zip.getEntry("manifest.json")
                val baseEntry = zip.getEntry("base.apk")

                if (baseEntry == null) {
                    validationStatus = ValidationStatus.INVALID
                    validationMessage = "Missing base.apk inside APKS bundle."
                    compatibilityStatus = CompatibilityStatus.UNKNOWN
                    compatibilityMessage = "Cannot verify compatibility without base.apk"
                    return@use
                }

                if (manifestEntry == null) {
                    validationStatus = ValidationStatus.WARNING
                    validationMessage = "Missing manifest.json inside APKS. Basic install might work but metadata is missing."
                    // Attempt basic parsing of base.apk inside ZIP by extracting it to temp
                    val tempBase = File(context.cacheDir, "temp_base_${System.currentTimeMillis()}.apk")
                    zip.getInputStream(baseEntry).use { input ->
                        tempBase.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    try {
                        val packageInfo = context.packageManager.getPackageArchiveInfo(tempBase.absolutePath, 0)
                        if (packageInfo != null) {
                            packageName = packageInfo.packageName
                            versionName = packageInfo.versionName ?: "1.0"
                            versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) packageInfo.longVersionCode else packageInfo.versionCode.toLong()
                        }
                    } finally {
                        tempBase.delete()
                    }
                } else {
                    // Read manifest
                    val manifestStr = zip.getInputStream(manifestEntry).bufferedReader().use { it.readText() }
                    val manifest = ApksManifest.fromJsonString(manifestStr)
                    appName = manifest.appName
                    packageName = manifest.packageName
                    versionName = manifest.versionName
                    versionCode = manifest.versionCode

                    // Perform detailed compatibility checks
                    val currentSdk = Build.VERSION.SDK_INT
                    val manifestSdk = manifest.device.sdk
                    
                    // Validate splits exist
                    manifest.files.forEach { splitFileName ->
                        if (zip.getEntry(splitFileName) == null) {
                            validationStatus = ValidationStatus.INVALID
                            validationMessage = "Manifest references missing split file: $splitFileName"
                            return@use
                        }
                    }

                    // Check device ABI compatibility
                    val deviceAbis = Build.SUPPORTED_ABIS.toList()
                    val backupAbis = manifest.device.abis
                    val hasAbiSplit = manifest.files.any { it.contains("arm") || it.contains("x86") || it.contains("mips") }
                    
                    if (hasAbiSplit) {
                        // Find if there is a match in ABI
                        val isAbiCompatible = backupAbis.any { backupAbi -> deviceAbis.contains(backupAbi) }
                        if (!isAbiCompatible) {
                            compatibilityStatus = CompatibilityStatus.INCOMPATIBLE
                            compatibilityMessage = "Backup ABI (${backupAbis.joinToString()}) is not supported by this device (${deviceAbis.joinToString()})"
                        }
                    }

                    // Signature check with currently installed app (requires extracting base.apk temporarily)
                    if (compatibilityStatus != CompatibilityStatus.INCOMPATIBLE) {
                        val tempBase = File(context.cacheDir, "temp_base_${System.currentTimeMillis()}.apk")
                        zip.getInputStream(baseEntry).use { input ->
                            tempBase.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        try {
                            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                PackageManager.GET_SIGNING_CERTIFICATES
                            } else {
                                @Suppress("DEPRECATION")
                                PackageManager.GET_SIGNATURES
                            }
                            val packageInfo = context.packageManager.getPackageArchiveInfo(tempBase.absolutePath, flags)
                            if (packageInfo != null) {
                                val minSdk = packageInfo.applicationInfo?.minSdkVersion ?: 1
                                if (currentSdk < minSdk) {
                                    compatibilityStatus = CompatibilityStatus.INCOMPATIBLE
                                    compatibilityMessage = "Requires newer Android version (Min SDK: $minSdk, Device: $currentSdk)"
                                } else {
                                    val sigStatus = checkSignatureMatch(packageName, packageInfo)
                                    if (!sigStatus.first) {
                                        compatibilityStatus = CompatibilityStatus.WARNING
                                        compatibilityMessage = sigStatus.second
                                    }
                                }
                            }
                        } finally {
                            tempBase.delete()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            validationStatus = ValidationStatus.INVALID
            validationMessage = "Error opening zip/apks: ${e.localizedMessage}"
            compatibilityStatus = CompatibilityStatus.UNKNOWN
            compatibilityMessage = "Unable to verify compatibility"
        } finally {
            tempZipFile?.delete()
        }

        return BackupModel(
            id = item.name,
            appName = appName,
            packageName = packageName.ifEmpty { item.name },
            versionName = versionName,
            versionCode = versionCode,
            filePath = item.path,
            fileType = BackupFileType.APKS,
            fileSize = item.size,
            createdAt = item.lastModified,
            validationStatus = validationStatus,
            compatibilityStatus = compatibilityStatus,
            validationMessage = validationMessage,
            compatibilityMessage = compatibilityMessage
        )
    }

    /**
     * Checks if the package matches the signature of the currently installed app on the device.
     * Returns true if matches (or if app is not installed), false + error message if mismatch.
     */
    private fun checkSignatureMatch(packageName: String, archiveInfo: PackageInfo): Pair<Boolean, String> {
        try {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
            
            val installedInfo = context.packageManager.getPackageInfo(packageName, flags)
            
            val archiveSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                archiveInfo.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                archiveInfo.signatures
            }

            val installedSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                installedInfo.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                installedInfo.signatures
            }

            if (archiveSignatures == null || installedSignatures == null) {
                return Pair(true, "Unable to extract signatures for verification")
            }

            val match = archiveSignatures.any { archiveSig ->
                installedSignatures.any { installedSig ->
                    archiveSig.equals(installedSig)
                }
            }

            return if (match) {
                Pair(true, "Signatures match")
            } else {
                Pair(false, "Signature mismatch with the currently installed version. Sideload install will fail unless you uninstall the existing app first.")
            }

        } catch (e: PackageManager.NameNotFoundException) {
            // App not installed, so no signature conflict can occur
            return Pair(true, "App not installed")
        } catch (e: Exception) {
            return Pair(true, "Signature verification bypassed: ${e.localizedMessage}")
        }
    }
}
