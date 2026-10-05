/*
 * Project     : APK Extractor
 * File        : ExtraScreens.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.apkextractor.data.InstalledAppUi
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.components.ApkAlertDialog
import com.app.apkextractor.ui.components.EmptyState
import com.app.apkextractor.ui.theme.ApkColors
import com.app.apkextractor.utils.AppHaptic
import com.app.apkextractor.utils.rememberHapticController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ────────────────────────────────────────────────────────────────
// FAVORITES
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    favorites: List<InstalledAppUi>,
    onBack: () -> Unit,
    onAppClick: (InstalledAppUi) -> Unit,
    onUnfavorite: (InstalledAppUi) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                    title = { Text("Favorites (${favorites.size})", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
                if (favorites.isNotEmpty()) {
                    Text(
                        "Swipe to remove from Favorites",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (favorites.isEmpty()) {
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                EmptyState(
                    icon = Icons.Filled.FavoriteBorder,
                    title = "No favorites yet",
                    subtitle = "Swipe an app in Installed Apps to add it here."
                )
            }
        } else {
            LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
                items(favorites, key = { it.packageName }) { app ->
                    SwipeToRemoveFavoriteRow(
                        app = app,
                        onClick = { onAppClick(app) },
                        onRemove = {
                            onUnfavorite(app)
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Removed ${app.appName} from Favorites",
                                    actionLabel = "Undo",
                                    withDismissAction = true,
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    onUnfavorite(app) // toggling again re-adds it
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToRemoveFavoriteRow(
    app: InstalledAppUi,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val haptics = rememberHapticController()
    var removed by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled && !removed) {
                haptics.trigger(AppHaptic.GestureEnd)
                removed = true
                onRemove()
            }
            true
        }
    )

    // Row visually collapses once swiped — it's actually leaving the list
    // (unlike the toggle-and-spring-back behavior on the Installed Apps screen).
    AnimatedVisibility(visible = !removed) {
        SwipeToDismissBox(
            state = dismissState,
            backgroundContent = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ApkColors.Danger.copy(alpha = 0.15f))
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = ApkColors.Danger)
                }
            },
            content = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .clickable(onClick = onClick)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconImage(app.packageName, app.iconLetter, app.iconBg1)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.appName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("${app.versionName}   ${app.sizeLabel}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        haptics.trigger(AppHaptic.ToggleOff)
                        removed = true
                        onRemove()
                    }) {
                        Icon(Icons.Filled.Favorite, contentDescription = "Remove from favorites", tint = ApkColors.FavoriteRed)
                    }
                }
            }
        )
    }
}

// ────────────────────────────────────────────────────────────────
// EXTRACTION HISTORY
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtractionHistoryScreen(
    historyEntries: List<String>, // "fileName|appName|sizeLabel|dateLabel"
    onBack: () -> Unit,
    onClearHistory: () -> Unit
) {
    var showClearDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                title = { Text("Extraction History", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                actions = {
                    if (historyEntries.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) { Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear history") }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (historyEntries.isEmpty()) {
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                EmptyState(
                    icon = Icons.Filled.History,
                    title = "No extraction history",
                    subtitle = "Your past extractions will be listed here."
                )
            }
        } else {
            LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
                items(historyEntries) { entry ->
                    val parts = entry.split("|")
                    val appName = parts.getOrElse(1) { "Unknown" }
                    val size = parts.getOrElse(2) { "" }
                    val date = parts.getOrElse(3) { "" }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(ApkColors.AccentBlue.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Filled.Archive, contentDescription = null, tint = ApkColors.AccentBlue, modifier = Modifier.size(16.dp)) }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(appName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("$size • $date", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        ApkAlertDialog(
            icon = Icons.Filled.DeleteSweep,
            iconTint = ApkColors.Danger,
            title = "Clear History?",
            message = "This will remove all extraction history entries. Extracted files themselves won't be deleted.",
            confirmLabel = "Clear",
            onConfirm = { showClearDialog = false; onClearHistory() },
            onDismiss = { showClearDialog = false }
        )
    }
}

// ────────────────────────────────────────────────────────────────
// NOTIFICATIONS / UPDATES
// ────────────────────────────────────────────────────────────────
data class NotificationItem(val title: String, val message: String, val timeLabel: String, val isUnread: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                title = { Text("Notifications", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (notifications.isEmpty()) {
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                EmptyState(
                    icon = Icons.Filled.NotificationsNone,
                    title = "No notifications",
                    subtitle = "App updates and alerts will appear here."
                )
            }
        } else {
            LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
                items(notifications) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier.size(8.dp).clip(CircleShape)
                                .background(if (item.isUnread) ApkColors.AccentBlue else androidx.compose.ui.graphics.Color.Transparent)
                                .align(Alignment.CenterVertically)
                        )
                        Spacer(Modifier.width(item.let { if (it.isUnread) 10.dp else 18.dp }))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(item.message, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(item.timeLabel, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────
// PRIVACY POLICY / ABOUT APP
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                title = { Text("Privacy Policy", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(20.dp)) {
            Text(
                "APK Extractor does not collect, store, or transmit any personal data. " +
                "All app scanning and APK extraction happens entirely on your device. " +
                "No installed app information ever leaves your phone.\n\n" +
                "Storage permission is used solely to save extracted APK files to a folder you choose.",
                fontSize = 13.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutAppScreen(versionName: String, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                title = { Text("About App", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier.size(80.dp).clip(RoundedCornerShape(22.dp)).background(ApkColors.AccentBlue),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Android, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(36.dp)) }
            Spacer(Modifier.height(16.dp))
            Text("APK Extractor", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
            Text("Version $versionName", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            Text(
                "Extract, backup, and share your installed apps with ease.",
                fontSize = 13.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(32.dp))
            Text("Copyright © 2026 Dinesh. All Rights Reserved.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Licensed under the Apache License, Version 2.0", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
        }
    }
}

// ────────────────────────────────────────────────────────────────
// CHOOSE EXTRACTION FOLDER (informational screen before SAF launch)
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseFolderScreen(
    currentFolderLabel: String,
    onBack: () -> Unit,
    onChooseFolder: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                title = { Text("Extraction Folder", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(32.dp))
            Box(
                modifier = Modifier.size(84.dp).clip(CircleShape).background(ApkColors.AccentBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Folder, contentDescription = null, tint = ApkColors.AccentBlue, modifier = Modifier.size(38.dp)) }
            Spacer(Modifier.height(20.dp))
            Text("Current Folder", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(currentFolderLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onChooseFolder,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
            ) { Text("Choose New Folder", fontWeight = FontWeight.SemiBold) }
        }
    }
}
