package com.example.apkvault.viewmodel

import android.app.Application
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.apkvault.data.BackupStorageManager
import com.example.apkvault.engine.BackupValidation
import com.example.apkvault.engine.ExtractorEngine
import com.example.apkvault.engine.InstallerEngine
import com.example.apkvault.model.AppInfoModel
import com.example.apkvault.model.BackupModel
import com.example.apkvault.model.ValidationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val context = getApplication<Application>()
    val storageManager = BackupStorageManager(context)
    private val extractorEngine = ExtractorEngine(context, storageManager)
    private val validator = BackupValidation(context, storageManager)
    private val installerEngine = InstallerEngine(context, storageManager)

    // Scanning & Filter States
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning

    private val _installedApps = MutableStateFlow<List<AppInfoModel>>(emptyList())
    
    val searchQuery = MutableStateFlow("")
    val filterUserApps = MutableStateFlow(true)
    val filterSystemApps = MutableStateFlow(false)
    val filterSingleApk = MutableStateFlow(true)
    val filterSplitApk = MutableStateFlow(true)

    // Combined filtered app list
    val filteredApps: StateFlow<List<AppInfoModel>> = combine(
        _installedApps,
        searchQuery,
        filterUserApps,
        filterSystemApps,
        filterSingleApk,
        filterSplitApk
    ) { flows ->
        @Suppress("UNCHECKED_CAST")
        val apps = flows[0] as List<AppInfoModel>
        val query = flows[1] as String
        val user = flows[2] as Boolean
        val system = flows[3] as Boolean
        val single = flows[4] as Boolean
        val split = flows[5] as Boolean

        apps.filter { app ->
            // Search Query Filter
            val matchesQuery = app.appName.contains(query, ignoreCase = true) || 
                               app.packageName.contains(query, ignoreCase = true)
            
            // System vs User app filter
            val matchesType = (user && !app.isSystemApp) || (system && app.isSystemApp)
            
            // Single vs Split APK filter
            val matchesApkType = (single && !app.isSplitApk) || (split && app.isSplitApk)

            matchesQuery && matchesType && matchesApkType
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Extraction States
    private val _extractionProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val extractionProgress: StateFlow<Map<String, Float>> = _extractionProgress

    private val _extractionStatus = MutableStateFlow<Map<String, String>>(emptyMap())
    val extractionStatus: StateFlow<Map<String, String>> = _extractionStatus

    // Batch Extraction
    val selectedApps = MutableStateFlow<Set<String>>(emptySet())
    private val _isBatchExtracting = MutableStateFlow(false)
    val isBatchExtracting: StateFlow<Boolean> = _isBatchExtracting
    
    private val _batchStatusMessage = MutableStateFlow("")
    val batchStatusMessage: StateFlow<String> = _batchStatusMessage

    // Backups History Library
    private val _backups = MutableStateFlow<List<BackupModel>>(emptyList())
    val backups: StateFlow<List<BackupModel>> = _backups
    
    private val _isScanningBackups = MutableStateFlow(false)
    val isScanningBackups: StateFlow<Boolean> = _isScanningBackups

    // Installation Status
    private val _installState = MutableStateFlow<InstallState>(InstallState.Idle)
    val installState: StateFlow<InstallState> = _installState

    init {
        scanInstalledApps()
        loadBackups()
    }

    /**
     * Scans all installed packages on the device.
     */
    fun scanInstalledApps() {
        viewModelScope.launch {
            _isScanning.value = true
            val appList = mutableListOf<AppInfoModel>()
            
            withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val packages = pm.getInstalledPackages(PackageManager.GET_META_DATA)
                
                packages.forEach { packageInfo ->
                    val appInfo = packageInfo.applicationInfo ?: return@forEach
                    
                    // Skip our own app to avoid self-extraction
                    if (packageInfo.packageName == context.packageName) return@forEach

                    val appName = appInfo.loadLabel(pm).toString()
                    val packageName = packageInfo.packageName
                    val versionName = packageInfo.versionName ?: "1.0"
                    
                    val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        packageInfo.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        packageInfo.versionCode.toLong()
                    }

                    val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    
                    val splitDirs = appInfo.splitSourceDirs?.toList() ?: emptyList()
                    val isSplitApk = splitDirs.isNotEmpty()

                    // Calculate Size
                    var totalSize = File(appInfo.sourceDir).length()
                    splitDirs.forEach { splitPath ->
                        totalSize += File(splitPath).length()
                    }

                    val installTime = packageInfo.firstInstallTime
                    val updateTime = packageInfo.lastUpdateTime

                    appList.add(
                        AppInfoModel(
                            appName = appName,
                            packageName = packageName,
                            versionName = versionName,
                            versionCode = versionCode,
                            isSystemApp = isSystemApp,
                            isSplitApk = isSplitApk,
                            sourceDir = appInfo.sourceDir,
                            splitSourceDirs = splitDirs,
                            apkSize = totalSize,
                            installTime = installTime,
                            updateTime = updateTime
                        )
                    )
                }
            }

            _installedApps.value = appList.sortedBy { it.appName.lowercase() }
            _isScanning.value = false
        }
    }

    /**
     * Scans and validates files in the backup directory.
     */
    fun loadBackups() {
        viewModelScope.launch {
            _isScanningBackups.value = true
            val backupModels = mutableListOf<BackupModel>()

            withContext(Dispatchers.IO) {
                val backupItems = storageManager.listBackups()
                backupItems.forEach { item ->
                    try {
                        val validatedModel = validator.validateBackup(item)
                        backupModels.add(validatedModel)
                    } catch (e: Exception) {
                        // Create a default error/invalid backup item representation
                        backupModels.add(
                            BackupModel(
                                id = item.name,
                                appName = item.name,
                                packageName = item.name,
                                versionName = "",
                                versionCode = 0,
                                filePath = item.path,
                                fileType = if (item.name.endsWith(".apks")) com.example.apkvault.model.BackupFileType.APKS else com.example.apkvault.model.BackupFileType.APK,
                                fileSize = item.size,
                                createdAt = item.lastModified,
                                validationStatus = ValidationStatus.INVALID,
                                compatibilityStatus = com.example.apkvault.model.CompatibilityStatus.UNKNOWN,
                                validationMessage = "Error parsing file: ${e.localizedMessage}"
                            )
                        )
                    }
                }
            }

            _backups.value = backupModels
            _isScanningBackups.value = false
        }
    }

    /**
     * Extracts a single application.
     */
    fun extractApp(app: AppInfoModel) {
        viewModelScope.launch {
            _extractionProgress.value = _extractionProgress.value.toMutableMap().apply { put(app.packageName, 0.0f) }
            _extractionStatus.value = _extractionStatus.value.toMutableMap().apply { put(app.packageName, "Extracting...") }

            try {
                extractorEngine.extractApp(app) { progress ->
                    _extractionProgress.value = _extractionProgress.value.toMutableMap().apply { put(app.packageName, progress) }
                }
                _extractionStatus.value = _extractionStatus.value.toMutableMap().apply { put(app.packageName, "Success") }
                loadBackups() // Refresh backup list
            } catch (e: Exception) {
                _extractionStatus.value = _extractionStatus.value.toMutableMap().apply { put(app.packageName, "Failed: ${e.localizedMessage}") }
            }
        }
    }

    /**
     * Extracts all selected apps in batch.
     */
    fun extractBatch() {
        val toExtract = selectedApps.value.toList()
        if (toExtract.isEmpty()) return

        viewModelScope.launch {
            _isBatchExtracting.value = true
            var successCount = 0
            var failCount = 0

            toExtract.forEachIndexed { index, pkgName ->
                val app = _installedApps.value.find { it.packageName == pkgName }
                if (app != null) {
                    _batchStatusMessage.value = "Extracting (${index + 1}/${toExtract.size}): ${app.appName}..."
                    
                    _extractionProgress.value = _extractionProgress.value.toMutableMap().apply { put(pkgName, 0.0f) }
                    _extractionStatus.value = _extractionStatus.value.toMutableMap().apply { put(pkgName, "Extracting...") }

                    try {
                        extractorEngine.extractApp(app) { progress ->
                            _extractionProgress.value = _extractionProgress.value.toMutableMap().apply { put(pkgName, progress) }
                        }
                        _extractionStatus.value = _extractionStatus.value.toMutableMap().apply { put(pkgName, "Success") }
                        successCount++
                    } catch (e: Exception) {
                        _extractionStatus.value = _extractionStatus.value.toMutableMap().apply { put(pkgName, "Failed") }
                        failCount++
                    }
                }
            }

            _batchStatusMessage.value = "Batch completed. Success: $successCount, Failed: $failCount"
            selectedApps.value = emptySet()
            _isBatchExtracting.value = false
            loadBackups() // Refresh backup library
        }
    }

    /**
     * Toggle app selection for batch actions.
     */
    fun toggleSelection(packageName: String) {
        val current = selectedApps.value.toMutableSet()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            current.add(packageName)
        }
        selectedApps.value = current
    }

    fun clearSelection() {
        selectedApps.value = emptySet()
    }

    /**
     * Deletes a backup record and its file.
     */
    fun deleteBackup(backup: BackupModel) {
        viewModelScope.launch(Dispatchers.IO) {
            val deleted = storageManager.deleteBackup(backup.filePath)
            if (deleted) {
                loadBackups()
            }
        }
    }

    /**
     * Installs an app backup from library history.
     */
    fun installBackup(backup: BackupModel) {
        viewModelScope.launch {
            installerEngine.installBackup(backup.filePath, createInstallListener())
        }
    }

    /**
     * Installs an APK or APKS picked from external storage/SD Card.
     */
    fun installExternalBackup(uri: Uri) {
        viewModelScope.launch {
            installerEngine.installBackup(uri.toString(), createInstallListener())
        }
    }

    private fun createInstallListener() = object : InstallerEngine.InstallListener {
        override fun onInstallStarted() {
            _installState.value = InstallState.Installing
        }

        override fun onInstallSuccess(packageName: String?) {
            _installState.value = InstallState.Success(packageName)
            scanInstalledApps() // Refresh installed list
        }

        override fun onInstallFailed(errorMessage: String?) {
            _installState.value = InstallState.Failed(errorMessage ?: "Installation failed")
        }

        override fun onUserConfirmationRequired(intent: Intent) {
            _installState.value = InstallState.UserActionRequired(intent)
        }
    }

    fun clearInstallState() {
        _installState.value = InstallState.Idle
    }

    /**
     * Update public backup directory Tree URI.
     */
    fun updateBackupFolder(uri: Uri) {
        storageManager.setBackupDirectoryUri(uri)
        loadBackups()
    }

    override fun onCleared() {
        super.onCleared()
        installerEngine.cleanupReceiver()
    }
}

sealed interface InstallState {
    object Idle : InstallState
    object Installing : InstallState
    data class Success(val packageName: String?) : InstallState
    data class Failed(val error: String) : InstallState
    data class UserActionRequired(val confirmIntent: Intent) : InstallState
}
