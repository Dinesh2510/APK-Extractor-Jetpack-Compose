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

// ────────────────────────────────────────────────────────────────
// 10. NAVIGATION DRAWER CONTENT
// ────────────────────────────────────────────────────────────────
@Composable
fun AppDrawerContent(
    selectedRoute: String,
    onNavigate: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(280.dp)
            .background(MaterialTheme.colorScheme.background)
            .padding(vertical = 20.dp)
            .systemBarsPadding() // <--- ADD THIS to pad the top and bottom
    ) {
        Row(modifier = Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(ApkColors.AccentBlue),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Android, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White) }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("APK Extractor", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground)
                Text("v1.0.0", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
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
            SettingsRow(Icons.Filled.SystemUpdate, "Check for Updates", null, onClick = onCheckUpdates)
            SettingsRow(Icons.Filled.PrivacyTip, "Privacy Policy", null, onClick = onPrivacyPolicy)
            SettingsRow(Icons.Filled.Info, "About App", "v1.0.0", onClick = onAboutApp)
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
