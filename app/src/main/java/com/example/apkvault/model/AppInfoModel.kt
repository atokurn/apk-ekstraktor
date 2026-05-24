package com.example.apkvault.model

data class AppInfoModel(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val isSplitApk: Boolean,
    val sourceDir: String,
    val splitSourceDirs: List<String>,
    val apkSize: Long,
    val installTime: Long,
    val updateTime: Long
)
