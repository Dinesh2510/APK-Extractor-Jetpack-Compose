/*
 * Project     : APK Extractor
 * File        : DrawerAndSettings.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.apkextractor.data.SortOption
import com.app.apkextractor.data.local.ThemeMode
import com.app.apkextractor.ui.theme.ApkColors

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.AppRegistration
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.apkextractor.R
// ────────────────────────────────────────────────────────────────
// 10. NAVIGATION DRAWER CONTENT
// ────────────────────────────────────────────────────────────────

@Composable
fun AppDrawerContent(
    selectedRoute: String,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current

    // Dynamically retrieve real app name and version from PackageManager
    val appName = stringResource(R.string.app_name)
   // val appVersion = "v${BuildConfig.VERSION_NAME}"
    val appVersion = "v1.0"

    val iconShape = RoundedCornerShape(12.dp)

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(280.dp)
            .background(MaterialTheme.colorScheme.background)
            .padding(vertical = 20.dp)
            .systemBarsPadding()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(iconShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_ic),
                    contentDescription = "$appName Logo",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(iconShape)
                )
            }

            Spacer(Modifier.width(10.dp))

            Column {
                Text(
                    text = appName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = appVersion,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(8.dp))

        DrawerItem("home", "Home", Icons.Filled.Home, selectedRoute, onNavigate)
        DrawerItem("installed", "Installed Apps", Icons.Filled.Apps, selectedRoute, onNavigate)
        DrawerItem("system", "System Apps", Icons.Filled.Settings, selectedRoute, onNavigate)
        DrawerItem("extracted", "Extracted Files", Icons.Filled.FolderZip, selectedRoute, onNavigate)
        DrawerItem("favorites", "Favorites", Icons.Filled.Favorite, selectedRoute, onNavigate)
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        DrawerItem("youtube", "Watch on YouTube",  Icons.Filled.PlayCircle, selectedRoute, { openUrl(context, "youtubeUrl") })
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        DrawerItem("settings", "Settings", Icons.Filled.Tune, selectedRoute, onNavigate)
        DrawerItem("rate", "Rate Us", Icons.Filled.StarRate, selectedRoute, onNavigate)
        DrawerItem("share_app", "Share App", Icons.Filled.Share, selectedRoute, onNavigate)
        DrawerItem("more_apps", "More Apps", Icons.Filled.AppRegistration, selectedRoute, onNavigate)
    }
}

@Composable
private fun DrawerItem(
    route: String,
    label: String,
    icon: ImageVector,
    selectedRoute: String,
    onNavigate: (String) -> Unit
) {
    val selected = route == selectedRoute
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) ApkColors.AccentBlue.copy(alpha = 0.12f) else androidx.compose.ui.graphics.Color.Transparent)
            .clickable { onNavigate(route) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) ApkColors.AccentBlue else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) ApkColors.AccentBlue else MaterialTheme.colorScheme.onSurface)
    }
}

// ────────────────────────────────────────────────────────────────
// 11. SETTINGS SCREEN
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    extractionFolder: String,
    sortOption: SortOption,
    onSortOptionChange: (SortOption) -> Unit,
    showSystemApps: Boolean,
    onToggleSystemApps: (Boolean) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    // Notification parameters
    notificationsEnabled: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    notificationVibration: Boolean,
    onToggleNotificationVibration: (Boolean) -> Unit,
    onBack: () -> Unit,
    onChooseFolder: () -> Unit,
    onCheckUpdates: () -> Unit,
    onPrivacyPolicy: () -> Unit,
    onAboutApp: () -> Unit
) {
    var showThemeSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            SettingsSectionHeader("General")
            SettingsRow(Icons.Filled.Folder, "Extraction Folder", extractionFolder, onClick = onChooseFolder)
            SettingsRow(Icons.Filled.Tune, "Sort Apps By", sortOption.label, onClick = { showSortSheet = true })
            SettingsToggleRow(Icons.Filled.Apps, "Show System Apps", null, showSystemApps, onToggleSystemApps)
            SettingsRow(
                Icons.Filled.DarkMode, "Dark Mode",
                subtitle = when (themeMode) {
                    ThemeMode.SYSTEM -> "Follow System"
                    ThemeMode.LIGHT -> "Light"
                    ThemeMode.DARK -> "Dark"
                },
                onClick = { showThemeSheet = true }
            )

            SettingsSectionHeader("Notifications")
            SettingsToggleRow(
                icon = Icons.Filled.Notifications,
                title = "App Update Alerts",
                subtitle = "Notify when installed apps are updated or added",
                checked = notificationsEnabled,
                onToggle = onToggleNotifications
            )

            if (notificationsEnabled) {
                SettingsToggleRow(
                    icon = Icons.Filled.Vibration,
                    title = "Vibrate on Notification",
                    subtitle = "Provide tactile feedback with alerts",
                    checked = notificationVibration,
                    onToggle = onToggleNotificationVibration
                )
            }

            SettingsSectionHeader("About & Support")
           // SettingsRow(Icons.Filled.SystemUpdate, "Check for Updates", null, onClick = onCheckUpdates)
            SettingsRow(Icons.Filled.PrivacyTip, "Privacy Policy", null, onClick = onPrivacyPolicy)
            SettingsRow(Icons.Filled.Info, "About App", "v1.0.0", onClick = onAboutApp)

            Spacer(Modifier.height(32.dp))
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(onDismissRequest = { showSortSheet = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Sort Apps By", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 12.dp))
                SortOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSortOptionChange(option); showSortSheet = false }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = sortOption == option, onClick = { onSortOptionChange(option); showSortSheet = false })
                        Spacer(Modifier.width(8.dp))
                        Text(option.label, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showThemeSheet) {
        ModalBottomSheet(onDismissRequest = { showThemeSheet = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Dark Mode", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 12.dp))
                listOf(
                    ThemeMode.SYSTEM to "Follow System",
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark"
                ).forEach { (mode, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onThemeModeChange(mode); showThemeSheet = false }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = themeMode == mode, onClick = { onThemeModeChange(mode); showThemeSheet = false })
                        Spacer(Modifier.width(8.dp))
                        Text(label, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsToggleRow(icon: ImageVector, title: String, subtitle: String?, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedTrackColor = ApkColors.AccentBlue)
        )
    }
}
