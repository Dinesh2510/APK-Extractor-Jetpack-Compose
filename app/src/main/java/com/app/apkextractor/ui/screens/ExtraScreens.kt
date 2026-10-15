/*
 * Project     : APK Extractor
 * File        : ExtraScreens.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.viewinterop.AndroidView
import com.app.apkextractor.R
import com.app.apkextractor.data.InstalledAppUi
import com.app.apkextractor.ui.components.ApkAlertDialog
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.components.EmptyState
import com.app.apkextractor.ui.theme.ApkColors
import com.app.apkextractor.ui.theme.ApkExtractorTheme
import com.app.apkextractor.ui.theme.scaledDp
import com.app.apkextractor.ui.theme.scaledSp
import com.app.apkextractor.utils.AppHaptic
import com.app.apkextractor.utils.rememberHapticController
import kotlinx.coroutines.launch

private val RemoveRed = Color(0xFFE53935)

// ────────────────────────────────────────────────────────────────
// FAVORITES SCREEN
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    favorites: List<InstalledAppUi>,
    onBack: () -> Unit = {},
    onAppClick: (InstalledAppUi) -> Unit = {},
    onUnfavorite: (InstalledAppUi) -> Unit = {},
    onUndo: (InstalledAppUi) -> Unit = onUnfavorite
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Text(
                            text = "Favorites (${favorites.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.scaledSp
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
                if (favorites.isNotEmpty()) {
                    Text(
                        text = "Swipe left or tap heart to remove from Favorites",
                        fontSize = 11.scaledSp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.scaledDp, vertical = 2.scaledDp)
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
                items(items = favorites, key = { it.packageName }) { app ->
                    SwipeToRemoveFavoriteRow(
                        app = app,
                        modifier = Modifier.animateItem(),
                        onClick = { onAppClick(app) },
                        onRemove = {
                            onUnfavorite(app)
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val result = snackbarHostState.showSnackbar(
                                    message = "Removed ${app.appName} from Favorites",
                                    actionLabel = "Undo",
                                    withDismissAction = true,
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    onUndo(app)
                                }
                            }
                        }
                    )
                }
                item(key = "fav_spacer") { Spacer(Modifier.height(40.scaledDp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToRemoveFavoriteRow(
    app: InstalledAppUi,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberHapticController()
    val currentOnRemove by rememberUpdatedState(onRemove)

    var removed by remember { mutableStateOf(false) }
    val removeOnce = {
        if (!removed) {
            removed = true
            currentOnRemove()
        }
    }

    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { totalDistance -> totalDistance * 0.38f }
    )

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            haptics.trigger(AppHaptic.GestureEnd)
            removeOnce()
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.scaledDp, vertical = 3.scaledDp)
            .clip(RoundedCornerShape(16.scaledDp)),
        backgroundContent = {
            val swiping = dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (swiping) RemoveRed else Color.Transparent)
                    .padding(horizontal = 24.scaledDp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (swiping) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.scaledDp)
                    ) {
                        Text(
                            text = "Remove",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.scaledSp
                        )
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Remove",
                            tint = Color.White,
                            modifier = Modifier.size(22.scaledDp)
                        )
                    }
                }
            }
        },
        content = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 14.scaledDp, vertical = 12.scaledDp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconImage(
                    packageName = app.packageName,
                    fallbackLetter = app.iconLetter,
                    fallbackColor = app.iconBg1,
                    size = 48.scaledDp
                )
                Spacer(Modifier.width(14.scaledDp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.scaledSp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.scaledDp))
                    Text(
                        text = "${app.versionName} • ${app.sizeLabel}",
                        fontSize = 12.scaledSp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        haptics.trigger(AppHaptic.ToggleOff)
                        removeOnce()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Remove from favorites",
                        tint = ApkColors.FavoriteRed,
                        modifier = Modifier.size(20.scaledDp)
                    )
                }
            }
        }
    )
}

// ────────────────────────────────────────────────────────────────
// EXTRACTION HISTORY
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtractionHistoryScreen(
    historyEntries: List<String>,
    onBack: () -> Unit = {},
    onClearHistory: () -> Unit = {}
) {
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Extraction History", fontWeight = FontWeight.Bold, fontSize = 16.scaledSp) },
                actions = {
                    if (historyEntries.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear history")
                        }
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.scaledDp, vertical = 10.scaledDp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.scaledDp)
                                .clip(CircleShape)
                                .background(ApkColors.AccentBlue.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Archive,
                                contentDescription = null,
                                tint = ApkColors.AccentBlue,
                                modifier = Modifier.size(16.scaledDp)
                            )
                        }
                        Spacer(Modifier.width(14.scaledDp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                appName,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.scaledSp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "$size • $date",
                                fontSize = 11.scaledSp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
            onConfirm = {
                showClearDialog = false
                onClearHistory()
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

// ────────────────────────────────────────────────────────────────
// NOTIFICATIONS / UPDATES
// ────────────────────────────────────────────────────────────────
data class NotificationItem(
    val title: String,
    val message: String,
    val timeLabel: String,
    val isUnread: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    onBack: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Notifications", fontWeight = FontWeight.Bold, fontSize = 18.scaledSp) },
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.scaledDp, vertical = 12.scaledDp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.scaledDp)
                                .clip(CircleShape)
                                .background(if (item.isUnread) ApkColors.AccentBlue else Color.Transparent)
                                .align(Alignment.CenterVertically)
                        )
                        Spacer(Modifier.width(if (item.isUnread) 10.scaledDp else 18.scaledDp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.title,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.scaledSp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                item.message,
                                fontSize = 12.scaledSp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                item.timeLabel,
                                fontSize = 10.scaledSp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────
// GENERIC HTML VIEWER SCAFFOLD (About App & Privacy Policy)
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HtmlViewerScaffold(
    title: String,
    rawResId: Int,
    placeholderReplacements: Map<String, String> = emptyMap(),
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val bgColor = MaterialTheme.colorScheme.background

    val htmlContent = remember(rawResId, placeholderReplacements) {
        var html = loadRawHtml(context, rawResId)
        placeholderReplacements.forEach { (placeholder, value) ->
            html = html.replace(placeholder, value)
        }
        html
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.scaledSp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(bgColor)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        @SuppressLint("SetJavaScriptEnabled")
                        settings.javaScriptEnabled = false
                        settings.defaultTextEncodingName = "utf-8"
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = false
                        isVerticalScrollBarEnabled = false
                        setBackgroundColor(bgColor.toArgb())

                        // Open external links in external system browser
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val url = request?.url ?: return false
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, url).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    ctx.startActivity(intent)
                                    return true
                                } catch (_: Exception) {
                                    return false
                                }
                            }
                        }

                        loadDataWithBaseURL("file:///android_res/raw/", htmlContent, "text/html", "UTF-8", null)
                    }
                },
                update = { webView ->
                    webView.setBackgroundColor(bgColor.toArgb())
                }
            )
        }
    }
}

// ────────────────────────────────────────────────────────────────
// PRIVACY POLICY SCREEN
// ────────────────────────────────────────────────────────────────
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit = {}) {
    HtmlViewerScaffold(
        title = "Privacy Policy",
        rawResId = R.raw.privacy_policy,
        onBack = onBack
    )
}

// ────────────────────────────────────────────────────────────────
// ABOUT APP SCREEN
// ────────────────────────────────────────────────────────────────
@Composable
fun AboutAppScreen(
    versionName: String = "1.0.0",
    onBack: () -> Unit = {}
) {
    HtmlViewerScaffold(
        title = "About App",
        rawResId = R.raw.about_app,
        placeholderReplacements = mapOf("{{VERSION_NAME}}" to versionName),
        onBack = onBack
    )
}

private fun loadRawHtml(context: Context, rawResId: Int): String {
    return try {
        context.resources.openRawResource(rawResId).use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        }
    } catch (_: Exception) {
        "<html><body><h3>Unable to load page content.</h3></body></html>"
    }
}

// ────────────────────────────────────────────────────────────────
// CHOOSE EXTRACTION FOLDER
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseFolderScreen(
    currentFolderLabel: String,
    onBack: () -> Unit = {},
    onChooseFolder: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Extraction Folder", fontWeight = FontWeight.Bold, fontSize = 18.scaledSp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(24.scaledDp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(32.scaledDp))
            Box(
                modifier = Modifier
                    .size(84.scaledDp)
                    .clip(CircleShape)
                    .background(ApkColors.AccentBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Folder,
                    contentDescription = null,
                    tint = ApkColors.AccentBlue,
                    modifier = Modifier.size(38.scaledDp)
                )
            }
            Spacer(Modifier.height(20.scaledDp))
            Text(
                "Current Folder",
                fontSize = 12.scaledSp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                currentFolderLabel,
                fontSize = 15.scaledSp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(32.scaledDp))
            Button(
                onClick = onChooseFolder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.scaledDp),
                shape = RoundedCornerShape(16.scaledDp),
                colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
            ) {
                Text("Choose New Folder", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ============================================================================
// DUMMY DATA & PREVIEWS (EASY TO REMOVE IN THE FUTURE)
// Everything below this line can be deleted without breaking the screens.
// ============================================================================

private val PreviewDummyFavorites = listOf(
    InstalledAppUi(
        packageName = "com.whatsapp",
        appName = "WhatsApp Messenger",
        versionName = "v2.24.12.7",
        sizeLabel = "42.8 MB",
        sizeBytes = 44879052L,
        isSystemApp = false,
        isFavorite = true,
        isSplit = false,
        iconBg1 = Color(0xFF25D366),
        iconLetter = "W"
    ),
    InstalledAppUi(
        packageName = "com.spotify.music",
        appName = "Spotify",
        versionName = "v8.9.74",
        sizeLabel = "58.5 MB",
        sizeBytes = 61341696L,
        isSystemApp = false,
        isFavorite = true,
        isSplit = true,
        iconBg1 = Color(0xFF1DB954),
        iconLetter = "S"
    )
)

private val PreviewDummyHistory = listOf(
    "pkg1|WhatsApp Messenger|42.8 MB|14 Oct 2026",
    "pkg2|Spotify: Music and Podcasts|58.5 MB|13 Oct 2026",
    "pkg3|Telegram|72.1 MB|10 Oct 2026"
)

private val PreviewDummyNotifications = listOf(
    NotificationItem("Backup Completed", "Successfully extracted WhatsApp v2.24.12.7", "10m ago", true),
    NotificationItem("Storage Warning", "Your internal storage is running low (12% left)", "1h ago", false),
    NotificationItem("Update Available", "A newer version of APK Extractor is available", "2d ago", false)
)

// ── 1. Favorites Screen Previews ──────────────────────────────
@Preview(name = "1. Favorites - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewFavoritesPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        FavoritesScreen(favorites = PreviewDummyFavorites)
    }
}

@Preview(name = "2. Favorites - Tablet", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewFavoritesTablet() {
    ApkExtractorTheme(darkTheme = true) {
        FavoritesScreen(favorites = PreviewDummyFavorites)
    }
}

// ── 2. History Screen Previews ────────────────────────────────
@Preview(name = "3. History - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewHistoryPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractionHistoryScreen(historyEntries = PreviewDummyHistory)
    }
}

@Preview(name = "4. History - Android TV", device = Devices.TV_1080p, showBackground = true)
@Composable
private fun PreviewHistoryTv() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractionHistoryScreen(historyEntries = PreviewDummyHistory)
    }
}

// ── 3. Notifications Screen Previews ──────────────────────────
@Preview(name = "5. Notifications - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewNotificationsPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        NotificationsScreen(notifications = PreviewDummyNotifications)
    }
}

@Preview(name = "6. Notifications - Tablet", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewNotificationsTablet() {
    ApkExtractorTheme(darkTheme = true) {
        NotificationsScreen(notifications = PreviewDummyNotifications)
    }
}

// ── 4. About App Screen Previews ──────────────────────────────
@Preview(name = "7. About App - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewAboutAppPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        AboutAppScreen(versionName = "2.4.0")
    }
}

@Preview(name = "8. About App - Tablet", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewAboutAppTablet() {
    ApkExtractorTheme(darkTheme = true) {
        AboutAppScreen(versionName = "2.4.0")
    }
}

// ── 5. Privacy Policy Previews ────────────────────────────────
@Preview(name = "9. Privacy Policy - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewPrivacyPolicyPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        PrivacyPolicyScreen()
    }
}

@Preview(name = "10. Privacy Policy - Tablet", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewPrivacyPolicyTablet() {
    ApkExtractorTheme(darkTheme = true) {
        PrivacyPolicyScreen()
    }
}

// ── 6. Choose Folder Previews ─────────────────────────────────
@Preview(name = "11. Choose Folder - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewChooseFolderPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        ChooseFolderScreen(currentFolderLabel = "/Download/ApkExtractor")
    }
}

@Preview(name = "12. Choose Folder - Foldable", device = Devices.FOLDABLE, showBackground = true)
@Composable
private fun PreviewChooseFolderFoldable() {
    ApkExtractorTheme(darkTheme = true) {
        ChooseFolderScreen(currentFolderLabel = "/Download/ApkExtractor")
    }
}