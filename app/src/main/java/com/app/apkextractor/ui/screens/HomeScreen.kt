/*
 * Project     : APK Extractor
 * File        : HomeScreen.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.apkextractor.ui.components.QuickActionItem
import com.app.apkextractor.ui.components.StatTile
import com.app.apkextractor.ui.theme.ApkColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    installedCount: Int = 64,
    systemCount: Int = 120,
    extractedCount: Int = 10,
    favoritesCount: Int = 5,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenInstalled: () -> Unit,
    onOpenSystem: () -> Unit,
    onOpenExtracted: () -> Unit,
    onOpenFavorites: () -> Unit,
    onBackupClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) { Icon(Icons.Filled.Menu, contentDescription = "Menu") }
                },
                title = { Text("APK Extractor", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenSearch) { Icon(Icons.Filled.Search, contentDescription = "Search") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // Backup banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(ApkColors.AccentBlue, ApkColors.AccentBlueDark)))
                    .clickable(onClick = onBackupClick)
                    .padding(20.dp)
            ) {
                Column {
                    Text("Backup Your Apps", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Keep a safe copy of\nyour installed apps.", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Installed Apps", "$installedCount", Icons.Filled.Apps, ApkColors.Success, Modifier.weight(1f), onOpenInstalled)
                StatTile("System Apps", "$systemCount", Icons.Filled.Settings, ApkColors.AccentBlue, Modifier.weight(1f), onOpenSystem)
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Extracted Files", "$extractedCount", Icons.Filled.FolderZip, ApkColors.Warning, Modifier.weight(1f), onOpenExtracted)
                StatTile("Favorites", "$favoritesCount", Icons.Filled.Favorite, ApkColors.FavoriteRed, Modifier.weight(1f), onOpenFavorites)
            }

            Spacer(Modifier.height(24.dp))
            Text("Quick Actions", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                QuickActionItem("Sort", Icons.AutoMirrored.Filled.Sort, Modifier.weight(1f))
                QuickActionItem("Filter", Icons.Filled.FilterList, Modifier.weight(1f))
                QuickActionItem("Multi Select", Icons.Filled.CheckBox, Modifier.weight(1f))
                QuickActionItem("Settings", Icons.Filled.Settings, Modifier.weight(1f))
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
