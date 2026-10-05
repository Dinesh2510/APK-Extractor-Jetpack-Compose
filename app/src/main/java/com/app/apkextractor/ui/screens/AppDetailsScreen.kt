/*
 * Project     : APK Extractor
 * File        : AppDetailsScreen.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.apkextractor.data.InstalledAppUi
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.components.ApkAlertDialog
import com.app.apkextractor.ui.theme.ApkColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailsScreen(
    app: InstalledAppUi,
    onBack: () -> Unit,
    onExtract: () -> Unit,
    onShare: () -> Unit,
    onOpenApp: () -> Unit,
    onToggleFavorite: () -> Unit,
    onUninstall: () -> Unit
) {
    var showUninstallDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                title = { Text("App Details", fontWeight = FontWeight.Bold) },
                actions = { IconButton(onClick = {}) { Icon(Icons.Filled.MoreVert, contentDescription = "More") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(20.dp)) {

            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconImage(app.packageName, app.iconLetter, app.iconBg1, size = 56.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(app.appName, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(app.packageName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${app.versionName} • ${app.sizeLabel}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(28.dp))

            DetailActionRow(Icons.Filled.Archive, "Extract APK", "Save APK file to storage", ApkColors.AccentBlue, onExtract)
            DetailActionRow(Icons.Filled.Share, "Share APK", "Share with friends", ApkColors.AccentBlue, onShare)
            DetailActionRow(Icons.Filled.Info, "App Info", "View detailed information", ApkColors.AccentBlue, {})
            DetailActionRow(Icons.Filled.PlayArrow, "Open App", "Launch the app", ApkColors.AccentBlue, onOpenApp)
            DetailActionRow(
                icon = if (app.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                title = if (app.isFavorite) "Remove from Favorites" else "Add to Favorites",
                subtitle = if (app.isFavorite) "Currently saved to favorites" else "Save to favorites",
                tint = ApkColors.FavoriteRed,
                onClick = onToggleFavorite
            )
            DetailActionRow(
                Icons.Filled.Delete, "Uninstall App", "Remove from device",
                ApkColors.Danger, { showUninstallDialog = true }
            )
        }
    }

    if (showUninstallDialog) {
        ApkAlertDialog(
            icon = Icons.Filled.Delete,
            iconTint = ApkColors.Danger,
            title = "Uninstall ${app.appName}?",
            message = "This will remove the app from your device. This action cannot be undone.",
            confirmLabel = "Uninstall",
            onConfirm = { showUninstallDialog = false; onUninstall() },
            onDismiss = { showUninstallDialog = false }
        )
    }
}

@Composable
private fun DetailActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
