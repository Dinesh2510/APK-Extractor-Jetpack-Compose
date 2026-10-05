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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ApkExtractorViewModel(app: Application) : AndroidViewModel(app) {

    private val preferences = AppPreferences(app)
    private val database = AppDatabase.getInstance(app)
    private val repo = ApkRepository(app, preferences, database)

    // ── Settings — all real, persisted, reactive ───────────────────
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

    // ── Favorites — reactive Room query ───────────────────────────
    private val favoritePackageNames: StateFlow<List<String>> = repo.favoritePackageNames
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ── Installed apps — emits ImmutableList for Compose stability ─
    private val _rawApps = MutableStateFlow<List<InstalledAppUi>>(emptyList())

    val allApps: StateFlow<ImmutableList<InstalledAppUi>> = combine(
        _rawApps, favoritePackageNames
    ) { apps, favorites ->
        val favSet = favorites.toSet()
        apps.map { it.copy(isFavorite = it.packageName in favSet) }.toImmutableList()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, persistentListOf())

    // ── Extraction state ─────────────────────────────────────────
    private val _extractionState = MutableStateFlow<ExtractionUiState>(ExtractionUiState.Idle)
    val extractionState: StateFlow<ExtractionUiState> = _extractionState.asStateFlow()

    // ── Extracted files ──────────────────────────────────────────
    private val _extractedFiles = MutableStateFlow<List<Pair<ExtractedFileUi, Uri>>>(emptyList())
    val extractedFiles: StateFlow<List<Pair<ExtractedFileUi, Uri>>> = _extractedFiles.asStateFlow()

    // ── Selected app for details screen ──────────────────────────
    private val _selectedApp = MutableStateFlow<InstalledAppUi?>(null)
    val selectedApp: StateFlow<InstalledAppUi?> = _selectedApp.asStateFlow()

    // ── Extraction history — reactive Room query ──────────────────
    val extractionHistory: StateFlow<List<com.app.apkextractor.data.local.ExtractionHistoryEntity>> =
        repo.extractionHistory.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            showSystemApps.collect { include ->
                _rawApps.value = repo.getInstalledApps(include, favoritePackageNames.value.toSet())
            }
        }
    }

    fun loadApps() {
        viewModelScope.launch {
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

    val favoriteApps: StateFlow<ImmutableList<InstalledAppUi>> = allApps
        .map { list -> list.filter { it.isFavorite }.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, persistentListOf())

    // ── Extraction flow ──────────────────────────────────────────
    fun extractApps(apps: List<InstalledAppUi>, destinationTreeUri: Uri) {
        viewModelScope.launch {
            for (app in apps) {
                _extractionState.value = ExtractionUiState.InProgress(
                    currentAppName = app.appName,
                    currentVersion = app.versionName,
                    progressPercent = 0,
                    iconBg1 = app.iconBg1
                )

                val sourcePath = getApplication<Application>().packageManager
                    .getApplicationInfo(app.packageName, 0).sourceDir

                val result = repo.extractApk(app, sourcePath, destinationTreeUri) { percent ->
                    _extractionState.value = ExtractionUiState.InProgress(
                        currentAppName = app.appName,
                        currentVersion = app.versionName,
                        progressPercent = percent,
                        iconBg1 = app.iconBg1
                    )
                }

                result.onSuccess { extracted ->
                    _extractionState.value = ExtractionUiState.Success(
                        extractedApp = extracted,
                        savedPath = extractionFolderLabel.value
                    )
                }.onFailure { error ->
                    _extractionState.value = ExtractionUiState.Failed(
                        appName = app.appName,
                        reason = error.message ?: "Unknown error occurred"
                    )
                    return@launch
                }
            }
            refreshExtractedFiles()
        }
    }

    fun resetExtractionState() {
        _extractionState.value = ExtractionUiState.Idle
    }

    fun refreshExtractedFiles() {
        viewModelScope.launch {
            val uriString = extractionFolderUri.value
            val uri = uriString?.let { Uri.parse(it) }
            _extractedFiles.value = repo.listExtractedFiles(uri)
        }
    }

    fun deleteExtractedFile(fileUri: Uri) {
        viewModelScope.launch {
            repo.deleteExtractedFile(fileUri)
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

    // ── Actions ───────────────────────────────────────────────────
    fun shareApk(fileUri: Uri) = repo.shareApk(fileUri)
    fun shareMultiple(fileUris: List<Uri>) = repo.shareApksMultiple(fileUris)
    fun installApk(fileUri: Uri) = repo.installApk(fileUri)
    fun openApp(packageName: String) = repo.openApp(packageName)
    fun uninstallApp(packageName: String) = repo.uninstallApp(packageName)

    fun clearHistory() {
        viewModelScope.launch { repo.clearHistory() }
    }
}