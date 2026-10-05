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
    val iconBg1: Color,
    val iconBg2: Color? = null, // for gradient badges like Instagram
    val iconLetter: String      // fallback letter shown in the colored badge
)

enum class AppFilterTab { ALL, USER, SYSTEM }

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
    val iconLetter: String
)

sealed class ExtractionUiState {
    data object Idle : ExtractionUiState()
    data class InProgress(
        val currentAppName: String,
        val currentVersion: String,
        val progressPercent: Int,
        val iconBg1: Color
    ) : ExtractionUiState()
    data class Success(
        val extractedApp: ExtractedFileUi,
        val savedPath: String
    ) : ExtractionUiState()
    data class Failed(
        val appName: String,
        val reason: String
    ) : ExtractionUiState()
}

// Sample data generator — replace with real PackageManager-backed repository.
object SampleData {
    val apps = listOf(
        InstalledAppUi("com.whatsapp", "WhatsApp", "v2.24.10.77", "85 MB", 85_000_000, false, true, Color(0xFF25D366), iconLetter = "W"),
        InstalledAppUi("com.instagram.android", "Instagram", "v356.0.0.45.89", "72 MB", 72_000_000, false, true, Color(0xFFE1306C), Color(0xFFF77737), "I"),
        InstalledAppUi("com.google.android.youtube", "YouTube", "v19.34.42", "145 MB", 145_000_000, false, false, Color(0xFFFF0000), iconLetter = "Y"),
        InstalledAppUi("com.android.chrome", "Chrome", "v129.0.6668.58", "110 MB", 110_000_000, false, false, Color(0xFF4285F4), iconLetter = "C"),
        InstalledAppUi("com.google.android.gm", "Gmail", "v2024.08.18.72", "95 MB", 95_000_000, false, false, Color(0xFFEA4335), iconLetter = "G"),
        InstalledAppUi("com.google.android.apps.maps", "Google Maps", "v11.136.0101", "84 MB", 84_000_000, false, false, Color(0xFF34A853), iconLetter = "M"),
        InstalledAppUi("org.telegram.messenger", "Telegram", "v10.12.3", "68 MB", 68_000_000, false, false, Color(0xFF29A9EB), iconLetter = "T"),
    )

    val extractedFiles = listOf(
        ExtractedFileUi("WhatsApp_2.24.10.77.apk", "WhatsApp", "85 MB", "11 Sept 2026", Color(0xFF25D366), iconLetter = "W"),
        ExtractedFileUi("Instagram_356.0.0.45.89.apk", "Instagram", "72 MB", "11 Sept 2026", Color(0xFFE1306C), Color(0xFFF77737), "I"),
        ExtractedFileUi("YouTube_19.34.42.apk", "YouTube", "145 MB", "10 Sept 2026", Color(0xFFFF0000), iconLetter = "Y"),
        ExtractedFileUi("Chrome_129.0.6668.58.apk", "Chrome", "110 MB", "10 Sept 2026", Color(0xFF4285F4), iconLetter = "C"),
        ExtractedFileUi("Gmail_2024.08.18.apk", "Gmail", "95 MB", "9 Sept 2026", Color(0xFFEA4335), iconLetter = "G"),
        ExtractedFileUi("Maps_11.136.0101.apk", "Google Maps", "84 MB", "8 Sept 2026", Color(0xFF34A853), iconLetter = "M"),
    )
}
