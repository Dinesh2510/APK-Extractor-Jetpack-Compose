/*
 * Project     : APK Extractor
 * File        : Entities.kt
 * Module      : com.app.apkextractor.data.local
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_apps")
data class FavoriteAppEntity(
    @PrimaryKey val packageName: String,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "extraction_history")
data class ExtractionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val appName: String,
    val sizeLabel: String,
    val dateLabel: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    // Add these fields to persist the data in Room
    val packageName: String = "",
    val versionName: String = "1.0",
    val versionCode: String = "1",
    val targetSdk: String = "34",
    val minSdk: String = "26",
    val isSplit: Boolean = false,
    val isPlayStore: Boolean = false
)