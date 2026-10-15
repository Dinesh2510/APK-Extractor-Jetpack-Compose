/*
 * Project     : APK Extractor
 * File        : ApkExtractorViewModel.kt
 * Module      : com.app.apkextractor.viewmodel
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.app.apkextractor.data.*
import com.app.apkextractor.data.local.AppDatabase
import com.app.apkextractor.data.local.AppPreferences
import com.app.apkextractor.data.local.ThemeMode
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ApkExtractorViewModel(app: Application) : AndroidViewModel(app) {

    private val preferences = AppPreferences(app)
    private val database = AppDatabase.getInstance(app)
    private val repo = ApkRepository(app, preferences, database)

    private var extractionJob: Job? = null

    // ── Settings ──────────────────────────────────────────────────
    val themeMode: StateFlow<ThemeMode> = repo.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val showSystemApps: StateFlow<Boolean> = repo.showSystemApps
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val sortOption: StateFlow<SortOption> = repo.sortOption
        .stateIn(viewModelScope, SharingStarted.Eagerly, SortOption.NAME_ASC)

    val onboardingSeen: StateFlow<Boolean> = repo.onboardingSeen
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val permissionHandled: StateFlow<Boolean> = repo.permissionHandled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val extractionFolderUri: StateFlow<String?> = repo.extractionFolderUriFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val extractionFolderLabel: StateFlow<String> = extractionFolderUri
        .map { repo.extractionFolderDisplayName(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "Not set — tap to choose")

    // ── Favorites (Room) ─────────────────────────────────────────
    private val favoritePackageNames: StateFlow<List<String>> = repo.favoritePackageNames
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ── Installed Apps ───────────────────────────────────────────
    private val _rawApps = MutableStateFlow<List<InstalledAppUi>>(emptyList())

    val allApps: StateFlow<ImmutableList<InstalledAppUi>> = combine(
        _rawApps, favoritePackageNames
    ) { apps, favorites ->
        val favSet = favorites.toSet()
        apps.map { it.copy(isFavorite = it.packageName in favSet) }.toImmutableList()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, persistentListOf())

    val installedCount: StateFlow<Int> = allApps
        .map { list -> list.count { !it.isSystemApp } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val systemCount: StateFlow<Int> = allApps
        .map { list -> list.count { it.isSystemApp } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val favoriteCount: StateFlow<Int> = allApps
        .map { list -> list.count { it.isFavorite } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val splitCount: StateFlow<Int> = allApps
        .map { list -> list.count { it.isSplit } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val favoriteApps: StateFlow<ImmutableList<InstalledAppUi>> = allApps
        .map { list -> list.filter { it.isFavorite }.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, persistentListOf())

    // ── Extraction State ─────────────────────────────────────────
    private val _extractionState = MutableStateFlow<ExtractionUiState>(ExtractionUiState.Idle)
    val extractionState: StateFlow<ExtractionUiState> = _extractionState.asStateFlow()

    // ── Extracted Files & Loading State ──────────────────────────
    private val _extractedFiles = MutableStateFlow<List<Pair<ExtractedFileUi, Uri>>>(emptyList())
    val extractedFiles: StateFlow<List<Pair<ExtractedFileUi, Uri>>> = _extractedFiles.asStateFlow()

    private val _isLoadingExtracted = MutableStateFlow(false)
    val isLoadingExtracted: StateFlow<Boolean> = _isLoadingExtracted.asStateFlow()

    val extractedCount: StateFlow<Int> = _extractedFiles
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _selectedApp = MutableStateFlow<InstalledAppUi?>(null)
    val selectedApp: StateFlow<InstalledAppUi?> = _selectedApp.asStateFlow()

    val extractionHistory = repo.extractionHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            showSystemApps.collect { include ->
                _rawApps.value = repo.getInstalledApps(include, favoritePackageNames.value.toSet())
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            extractionFolderUri.collect { uriStr ->
                loadExtractedFiles(uriStr?.let { Uri.parse(it) })
            }
        }
    }

    private suspend fun loadExtractedFiles(uri: Uri?) {
        _isLoadingExtracted.value = true
        try {
            _extractedFiles.value = repo.listExtractedFiles(uri)
        } finally {
            _isLoadingExtracted.value = false
        }
    }

    fun refreshExtractedFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val uri = extractionFolderUri.value?.let { Uri.parse(it) }
            loadExtractedFiles(uri)
        }
    }

    fun loadApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _rawApps.value = repo.getInstalledApps(showSystemApps.value, favoritePackageNames.value.toSet())
        }
    }

    fun setShowSystemApps(show: Boolean) {
        viewModelScope.launch { repo.setShowSystemApps(show) }
    }

    fun setSortOption(option: SortOption) {
        viewModelScope.launch { repo.setSortOption(option) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.setThemeMode(mode) }
    }

    fun setOnboardingSeen() {
        viewModelScope.launch { repo.setOnboardingSeen() }
    }

    fun setPermissionHandled() {
        viewModelScope.launch { repo.setPermissionHandled() }
    }

    fun selectApp(app: InstalledAppUi) {
        _selectedApp.value = app
    }

    fun toggleFavorite(packageName: String) {
        viewModelScope.launch { repo.toggleFavorite(packageName) }
    }

    fun extractApps(apps: List<InstalledAppUi>, destinationTreeUri: Uri) {
        if (apps.isEmpty()) return
        extractionJob?.cancel()

        extractionJob = viewModelScope.launch {
            if (apps.size == 1) {
                // ── SINGLE APP EXTRACTION ──
                val app = apps.first()
                _extractionState.value = ExtractionUiState.InProgress(
                    currentAppName = app.appName,
                    currentVersion = app.versionName,
                    progressPercent = 0,
                    iconBg1 = app.iconBg1,
                    packageName = app.packageName
                )

                val sourcePath = try {
                    getApplication<Application>().packageManager
                        .getApplicationInfo(app.packageName, 0).sourceDir
                } catch (e: Exception) {
                    _extractionState.value = ExtractionUiState.Failed(
                        appName = app.appName,
                        reason = "Cannot access APK path: ${e.localizedMessage}"
                    )
                    return@launch
                }

                val result = repo.extractApk(app, sourcePath, destinationTreeUri) { percent ->
                    _extractionState.value = ExtractionUiState.InProgress(
                        currentAppName = app.appName,
                        currentVersion = app.versionName,
                        progressPercent = percent,
                        iconBg1 = app.iconBg1,
                        packageName = app.packageName
                    )
                }

                result.onSuccess { extracted ->
                    _extractionState.value = ExtractionUiState.Success(
                        extractedApp = extracted,
                        savedPath = extractionFolderLabel.value
                    )
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    _extractionState.value = ExtractionUiState.Failed(
                        appName = app.appName,
                        reason = error.message ?: "Unknown error occurred"
                    )
                }
            } else {
                // ── BATCH EXTRACTION (Dual progress & icon stack) ──
                val total = apps.size
                var completed = 0
                var successCount = 0
                var failedCount = 0
                val failedNames = mutableListOf<String>()

                for ((index, app) in apps.withIndex()) {
                    _extractionState.value = ExtractionUiState.BatchInProgress(
                        apps = apps,
                        currentAppIndex = index,
                        totalCount = total,
                        currentAppName = app.appName,
                        currentPackageName = app.packageName,
                        currentAppProgress = 0,
                        completedCount = completed,
                        failedApps = failedNames
                    )

                    val sourcePath = try {
                        getApplication<Application>().packageManager
                            .getApplicationInfo(app.packageName, 0).sourceDir
                    } catch (e: Exception) {
                        failedNames.add(app.appName)
                        failedCount++
                        completed++
                        continue
                    }

                    val result = repo.extractApk(app, sourcePath, destinationTreeUri) { percent ->
                        _extractionState.value = ExtractionUiState.BatchInProgress(
                            apps = apps,
                            currentAppIndex = index,
                            totalCount = total,
                            currentAppName = app.appName,
                            currentPackageName = app.packageName,
                            currentAppProgress = percent,
                            completedCount = completed,
                            failedApps = failedNames
                        )
                    }

                    if (result.isSuccess) {
                        successCount++
                    } else {
                        failedNames.add(app.appName)
                        failedCount++
                    }
                    completed++
                }

                _extractionState.value = ExtractionUiState.BatchComplete(
                    totalCount = total,
                    successCount = successCount,
                    failedCount = failedCount,
                    failedApps = failedNames,
                    savedPath = extractionFolderLabel.value
                )
            }
            refreshExtractedFiles()
        }
    }

    fun resetExtractionState() {
        extractionJob?.cancel()
        extractionJob = null
        _extractionState.value = ExtractionUiState.Idle
    }

    fun deleteExtractedFile(fileUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteExtractedFile(fileUri)
            refreshExtractedFiles()
        }
    }
    fun deleteMultipleExtractedFiles(uris: List<Uri>) {
        viewModelScope.launch(Dispatchers.IO) {
            for (uri in uris) {
                repo.deleteExtractedFile(uri)
            }
            refreshExtractedFiles()
        }
    }
    fun setExtractionFolder(uri: Uri) {
        viewModelScope.launch {
            repo.setExtractionFolder(uri)
            refreshExtractedFiles()
        }
    }

    fun getFreeStorageLabel(): String = repo.getFreeStorageLabel()
    fun isStorageLow(): Boolean = repo.isStorageLow()

    fun shareApk(fileUri: Uri) = repo.shareApk(fileUri)
    fun shareMultiple(fileUris: List<Uri>) = repo.shareApksMultiple(fileUris)
    fun installApk(uri: Uri, fileName: String) = viewModelScope.launch {
        repo.installApk(uri, fileName).onFailure { }
    }
    fun openApp(packageName: String) = repo.openApp(packageName)
    fun uninstallApp(packageName: String) = repo.uninstallApp(packageName)
    fun clearHistory() { viewModelScope.launch { repo.clearHistory() } }

    val notificationsEnabled: StateFlow<Boolean> = preferences.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val notifyVibration: StateFlow<Boolean> = preferences.notifyVibration
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setNotificationsEnabled(enabled) }
    }

    fun setNotifyVibration(enabled: Boolean) {
        viewModelScope.launch { preferences.setNotifyVibration(enabled) }
    }
}