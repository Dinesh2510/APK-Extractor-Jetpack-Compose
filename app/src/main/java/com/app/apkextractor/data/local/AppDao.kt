/*
 * Project     : APK Extractor
 * File        : AppDao.kt
 * Module      : com.app.apkextractor.data.local
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT packageName FROM favorite_apps")
    fun getAllFavoritePackageNames(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_apps WHERE packageName = :packageName)")
    suspend fun isFavorite(packageName: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(entity: FavoriteAppEntity)

    @Query("DELETE FROM favorite_apps WHERE packageName = :packageName")
    suspend fun remove(packageName: String)

    /** Atomic toggle — avoids a race between a separate isFavorite() check and add/remove. */
    @Transaction
    suspend fun toggle(packageName: String) {
        if (isFavorite(packageName)) remove(packageName) else add(FavoriteAppEntity(packageName))
    }
}

@Dao
interface ExtractionHistoryDao {
    @Query("SELECT * FROM extraction_history ORDER BY timestampMillis DESC LIMIT 50")
    fun getHistory(): Flow<List<ExtractionHistoryEntity>>

    @Insert
    suspend fun insert(entity: ExtractionHistoryEntity)

    @Query("DELETE FROM extraction_history")
    suspend fun clearAll()

    /** Keeps the table capped at 50 rows — called right after insert(). */
    @Query("""
        DELETE FROM extraction_history
        WHERE id NOT IN (
            SELECT id FROM extraction_history ORDER BY timestampMillis DESC LIMIT 50
        )
    """)
    suspend fun trimToLimit()
}
