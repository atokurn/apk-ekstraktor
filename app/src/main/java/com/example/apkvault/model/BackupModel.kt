package com.example.apkvault.model

data class BackupModel(
    val id: String,
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val filePath: String, // Path or Uri string of the backup file
    val fileType: BackupFileType,
    val fileSize: Long,
    val createdAt: Long,
    val validationStatus: ValidationStatus,
    val compatibilityStatus: CompatibilityStatus,
    val validationMessage: String? = null,
    val compatibilityMessage: String? = null
)

enum class BackupFileType {
    APK,
    APKS
}

enum class ValidationStatus {
    VALID,
    WARNING,
    INVALID,
    UNKNOWN
}

enum class CompatibilityStatus {
    COMPATIBLE,
    WARNING,
    INCOMPATIBLE,
    UNKNOWN
}
