/*
 * Project     : APK Extractor
 * File        : AppPreferences.kt
 * Module      : com.app.apkextractor.data.local
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.app.apkextractor.data.SortOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "apk_extractor_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Single source of truth for every small persisted setting in the app.
 * Replaces SharedPreferences entirely — all reads are Flow-based (no
 * blocking main-thread disk I/O) and all writes are suspend functions.
 */
class AppPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        val PERMISSION_HANDLED = booleanPreferencesKey("permission_handled")
        val EXTRACTION_FOLDER_URI = stringPreferencesKey("extraction_folder_uri")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val SHOW_SYSTEM_APPS = booleanPreferencesKey("show_system_apps")

        // ── Notification Keys ─────────────────────────────────────────
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_APP_UPDATES = booleanPreferencesKey("notify_app_updates")
        val NOTIFY_VIBRATION = booleanPreferencesKey("notify_vibration")
    }

    // ── Onboarding / permission (read once at startup via Splash) ──────
    val onboardingSeen: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.ONBOARDING_SEEN] ?: false }

    suspend fun setOnboardingSeen() {
        context.dataStore.edit { it[Keys.ONBOARDING_SEEN] = true }
    }

    val permissionHandled: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.PERMISSION_HANDLED] ?: false }

    suspend fun setPermissionHandled() {
        context.dataStore.edit { it[Keys.PERMISSION_HANDLED] = true }
    }

    // ── Extraction folder ────────────────────────────────────────
    val extractionFolderUri: Flow<String?> =
        context.dataStore.data.map { it[Keys.EXTRACTION_FOLDER_URI] }

    suspend fun setExtractionFolderUri(uri: String) {
        context.dataStore.edit { it[Keys.EXTRACTION_FOLDER_URI] = uri }
    }

    // ── Theme ────────────────────────────────────────────────────
    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    // ── Sort preference ───────────────────────────────────────────
    val sortOption: Flow<SortOption> = context.dataStore.data.map { prefs ->
        SortOption.entries.find { it.name == prefs[Keys.SORT_OPTION] } ?: SortOption.NAME_ASC
    }

    suspend fun setSortOption(option: SortOption) {
        context.dataStore.edit { it[Keys.SORT_OPTION] = option.name }
    }

    // ── Show system apps toggle ──────────────────────────────────
    val showSystemApps: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.SHOW_SYSTEM_APPS] ?: true }

    suspend fun setShowSystemApps(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_SYSTEM_APPS] = show }
    }

    // ── Notification preferences ─────────────────────────────────
    val notificationsEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.NOTIFICATIONS_ENABLED] ?: true }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    val notifyAppUpdates: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.NOTIFY_APP_UPDATES] ?: true }

    suspend fun setNotifyAppUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_APP_UPDATES] = enabled }
    }

    val notifyVibration: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.NOTIFY_VIBRATION] ?: true }

    suspend fun setNotifyVibration(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_VIBRATION] = enabled }
    }
}