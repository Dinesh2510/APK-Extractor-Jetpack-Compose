/*
 * Project     : APK Extractor
 * File        : Models.kt
 * Module      : com.app.apkextractor.data
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.data

import androidx.compose.ui.graphics.Color

data class InstalledAppUi(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val sizeLabel: String,
    val sizeBytes: Long,
    val isSystemApp: Boolean,
    val isFavorite: Boolean = false,
    val isSplit: Boolean = false, // <-- Add this property
    val iconBg1: Color,
    val iconBg2: Color? = null, // for gradient badges like Instagram
    val iconLetter: String      // fallback letter shown in the colored badge
)

enum class AppFilterTab { ALL, USER, SYSTEM,SPLIT }

enum class SortOption(val label: String) {
    NAME_ASC("Name (A-Z)"),
    NAME_DESC("Name (Z-A)"),
    SIZE_LARGEST("Size (Largest)"),
    SIZE_SMALLEST("Size (Smallest)"),
    RECENTLY_INSTALLED("Recently Installed")
}

data class ExtractedFileUi(
    val fileName: String,
    val appName: String,
    val sizeLabel: String,
    val dateLabel: String,
    val iconBg1: Color,
    val iconBg2: Color? = null,
    val iconLetter: String,
    // Add these fields to hold the real data
    val packageName: String = "",
    val versionName: String = "",
    val versionCode: String = "",
    val targetSdk: String = "",
    val minSdk: String = "",
    val isSplit: Boolean = false,
    val isPlayStore: Boolean = false,
    val filePath: String = "" // <-- Added this field
)
sealed class ExtractionUiState {
    data object Idle : ExtractionUiState()

    // ── Single App Flow ──
    data class InProgress(
        val currentAppName: String,
        val currentVersion: String,
        val progressPercent: Int,
        val iconBg1: Color,
        val packageName: String? = null
    ) : ExtractionUiState()

    data class Success(
        val extractedApp: ExtractedFileUi,
        val savedPath: String
    ) : ExtractionUiState()

    data class Failed(
        val appName: String,
        val reason: String
    ) : ExtractionUiState()

    // ── Batch Flow ──
    data class BatchInProgress(
        val apps: List<InstalledAppUi>,
        val currentAppIndex: Int,          // 0-based index
        val totalCount: Int,
        val currentAppName: String,
        val currentPackageName: String,
        val currentAppProgress: Int,       // 0 - 100
        val completedCount: Int,
        val failedApps: List<String> = emptyList()
    ) : ExtractionUiState()

    data class BatchComplete(
        val totalCount: Int,
        val successCount: Int,
        val failedCount: Int,
        val failedApps: List<String> = emptyList(),
        val savedPath: String
    ) : ExtractionUiState()
}
// Sample data generator — replace with real PackageManager-backed repository.
