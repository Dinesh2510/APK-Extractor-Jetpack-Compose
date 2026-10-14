/*
 * Project     : APK Extractor
 * File        : AppDetailsScreen.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.apkextractor.data.ExtractedFileUi
import com.app.apkextractor.data.InstalledAppUi
import com.app.apkextractor.ui.components.ApkAlertDialog
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.theme.ApkColors
import com.app.apkextractor.ui.theme.ApkExtractorTheme
import com.app.apkextractor.ui.theme.scaledDp
import com.app.apkextractor.ui.theme.scaledSp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SplitBadgeColor = Color(0xFF8E24AA)

data class SplitApkInfo(
    val name: String,
    val sizeLabel: String,
    val fullPath: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailsScreen(
    app: InstalledAppUi,
    extractedFiles: List<Pair<ExtractedFileUi, Uri>> = emptyList(), // Reactive list from ViewModel
    onBack: () -> Unit,
    onExtract: () -> Unit,
    onOpenApp: () -> Unit,
    onToggleFavorite: () -> Unit,
    onUninstall: () -> Unit
) {
    val context = LocalContext.current
    val pm = context.packageManager

    var isFavorite by remember(app.packageName) { mutableStateOf(app.isFavorite) }
    var showUninstallDialog by remember { mutableStateOf(false) }
    var isSplitCardExpanded by remember { mutableStateOf(false) }

    val packageInfo = remember(app.packageName) {
        try {
            pm.getPackageInfo(app.packageName, 0)
        } catch (e: Exception) {
            null
        }
    }
    val appInfo = packageInfo?.applicationInfo

    // ── 1. Parse Split APK items ──────────────────────────────────────────────
    val splitApks = remember(appInfo) {
        val list = mutableListOf<SplitApkInfo>()
        appInfo?.let { info ->
            val baseFile = File(info.sourceDir)
            if (baseFile.exists()) {
                list.add(
                    SplitApkInfo(
                        name = "base.apk",
                        sizeLabel = formatFileSize(baseFile.length()),
                        fullPath = info.sourceDir
                    )
                )
            }
            val splitDirs = info.splitPublicSourceDirs ?: info.splitSourceDirs
            splitDirs?.forEach { path ->
                val splitFile = File(path)
                if (splitFile.exists()) {
                    list.add(
                        SplitApkInfo(
                            name = splitFile.name,
                            sizeLabel = formatFileSize(splitFile.length()),
                            fullPath = path
                        )
                    )
                }
            }
        }
        list
    }

    val isSplitApp = splitApks.size > 1 || app.isSplit

    // ── 2. Reactive Extracted Check (Checks ViewModel list immediately) ──────
    val alreadyExtracted = remember(extractedFiles, app.packageName) {
        extractedFiles.any { (file, _) ->
            file.packageName.equals(app.packageName, ignoreCase = true) ||
                    file.fileName.contains(app.packageName, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("App Details", fontWeight = FontWeight.Bold, fontSize = 18.scaledSp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.scaledDp),
                horizontalArrangement = Arrangement.spacedBy(10.scaledDp)
            ) {
                BottomActionButton(
                    icon = Icons.Filled.Save,
                    label = if (alreadyExtracted) "Re-Extract" else "Extract",
                    modifier = Modifier.weight(1f),
                    onClick = onExtract
                )
                BottomActionButton(
                    icon = Icons.Filled.PlayArrow,
                    label = "Open",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenApp
                )
                BottomActionButton(
                    icon = Icons.Filled.Settings,
                    label = "App Info",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        try {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${app.packageName}")
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Could not open settings", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.scaledDp)
        ) {
            // ── Header Section ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconImage(app.packageName, app.iconLetter, app.iconBg1, size = 64.scaledDp)
                Spacer(Modifier.width(16.scaledDp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.scaledSp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.scaledDp))
                    Text(
                        text = app.packageName,
                        fontSize = 13.scaledSp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.scaledDp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.scaledDp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSplitApp) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.scaledDp))
                                    .background(SplitBadgeColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 7.scaledDp, vertical = 2.scaledDp)
                            ) {
                                Text(
                                    text = "SPLIT APK (${splitApks.size})",
                                    fontSize = 10.scaledSp,
                                    fontWeight = FontWeight.Bold,
                                    color = SplitBadgeColor
                                )
                            }
                        }

                        if (alreadyExtracted) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.scaledDp))
                                    .background(ApkColors.Success.copy(alpha = 0.15f))
                                    .padding(horizontal = 7.scaledDp, vertical = 2.scaledDp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = ApkColors.Success,
                                        modifier = Modifier.size(12.scaledDp)
                                    )
                                    Spacer(Modifier.width(3.scaledDp))
                                    Text(
                                        text = "EXTRACTED",
                                        fontSize = 10.scaledSp,
                                        fontWeight = FontWeight.Bold,
                                        color = ApkColors.Success
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    onClick = {
                        isFavorite = !isFavorite
                        onToggleFavorite()
                    }
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) ApkColors.FavoriteRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.scaledDp)
                    )
                }
            }

            Spacer(Modifier.height(20.scaledDp))

            // ── Split APKs Expandable Accordion Card ──
            if (isSplitApp && splitApks.isNotEmpty()) {
                val arrowRotation by animateFloatAsState(
                    targetValue = if (isSplitCardExpanded) 180f else 0f,
                    label = "arrowRotation"
                )

                Card(
                    shape = RoundedCornerShape(16.scaledDp),
                    colors = CardDefaults.cardColors(
                        containerColor = SplitBadgeColor.copy(alpha = 0.08f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.scaledDp))
                        .clickable { isSplitCardExpanded = !isSplitCardExpanded }
                ) {
                    Column(modifier = Modifier.padding(16.scaledDp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.scaledDp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = null,
                                    tint = SplitBadgeColor,
                                    modifier = Modifier.size(20.scaledDp)
                                )
                                Text(
                                    text = "Split APK Components (${splitApks.size})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.scaledSp,
                                    color = SplitBadgeColor
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = SplitBadgeColor,
                                modifier = Modifier.rotate(arrowRotation)
                            )
                        }

                        AnimatedVisibility(
                            visible = isSplitCardExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 12.scaledDp),
                                verticalArrangement = Arrangement.spacedBy(8.scaledDp)
                            ) {
                                Text(
                                    text = "This app consists of multiple modular split files. All are required to install together:",
                                    fontSize = 12.scaledSp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider(color = SplitBadgeColor.copy(alpha = 0.2f))
                                splitApks.forEachIndexed { index, split ->
                                    SplitApkItemRow(index = index + 1, split = split)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.scaledDp))
            }

            // ── Details Box ──
            val df = SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.getDefault())

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.scaledDp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(16.scaledDp),
                verticalArrangement = Arrangement.spacedBy(10.scaledDp)
            ) {
                DetailRow("APK size", app.sizeLabel)
                DetailRow("Version name", app.versionName.removePrefix("v"))

                packageInfo?.let {
                    val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode else it.versionCode.toLong()
                    DetailRow("Version number", versionCode.toString())
                }

                appInfo?.let {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        DetailRow("Min SDK", it.minSdkVersion.toString())
                    }
                    DetailRow("Target SDK", it.targetSdkVersion.toString())

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val cat = when (it.category) {
                            ApplicationInfo.CATEGORY_GAME -> "Game"
                            ApplicationInfo.CATEGORY_AUDIO -> "Audio"
                            ApplicationInfo.CATEGORY_VIDEO -> "Video"
                            ApplicationInfo.CATEGORY_IMAGE -> "Image"
                            ApplicationInfo.CATEGORY_SOCIAL -> "Social"
                            ApplicationInfo.CATEGORY_NEWS -> "News"
                            ApplicationInfo.CATEGORY_MAPS -> "Maps"
                            ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
                            else -> "Undefined"
                        }
                        DetailRow("Category", cat)
                    }
                }

                packageInfo?.let {
                    DetailRow("Installed", df.format(Date(it.firstInstallTime)))
                    DetailRow("Last updated", df.format(Date(it.lastUpdateTime)))
                }

                val installer = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        pm.getInstallSourceInfo(app.packageName).installingPackageName
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getInstallerPackageName(app.packageName)
                    }
                } catch (e: Exception) { null }

                val sourceName = when (installer) {
                    "com.android.vending" -> "Google Play Store"
                    "com.sec.android.app.samsungapps" -> "Galaxy Store"
                    "com.amazon.venezia" -> "Amazon Appstore"
                    null -> "Package Installer (Sideloaded)"
                    else -> installer
                }
                DetailRow("Installation source", sourceName)
                DetailRow("Extraction Status", if (alreadyExtracted) "Already Extracted" else "Not Extracted Yet")
            }

            Spacer(Modifier.height(24.scaledDp))

            // ── Uninstall Button ──
            Button(
                onClick = {
                    if (app.isSystemApp) {
                        Toast.makeText(context, "System apps cannot be uninstalled.", Toast.LENGTH_SHORT).show()
                    } else {
                        showUninstallDialog = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.scaledDp),
                shape = RoundedCornerShape(12.scaledDp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ApkColors.Danger.copy(alpha = 0.1f),
                    contentColor = ApkColors.Danger
                ),
                elevation = null
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Uninstall", modifier = Modifier.size(18.scaledDp))
                Spacer(Modifier.width(8.scaledDp))
                Text("Uninstall App", fontWeight = FontWeight.SemiBold, fontSize = 15.scaledSp)
            }

            Spacer(Modifier.height(32.scaledDp))
        }
    }

    // ── Uninstall Dialog ──
    if (showUninstallDialog) {
        ApkAlertDialog(
            icon = Icons.Filled.Delete,
            iconTint = ApkColors.Danger,
            title = "Uninstall ${app.appName}?",
            message = "This will remove the app from your device. This action cannot be undone.",
            confirmLabel = "Uninstall",
            onConfirm = {
                showUninstallDialog = false
                try {
                    triggerSystemUninstall(context, app.packageName)
                    onUninstall()
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to uninstall: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showUninstallDialog = false }
        )
    }
}

@Composable
private fun SplitApkItemRow(index: Int, split: SplitApkInfo) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.scaledDp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.scaledDp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.scaledDp)
                .clip(CircleShape)
                .background(SplitBadgeColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = index.toString(),
                fontSize = 11.scaledSp,
                fontWeight = FontWeight.Bold,
                color = SplitBadgeColor
            )
        }
        Spacer(Modifier.width(10.scaledDp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = split.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.scaledSp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = split.sizeLabel,
                fontSize = 11.scaledSp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatFileSize(sizeBytes: Long): String {
    if (sizeBytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    val digitGroups = (Math.log10(sizeBytes.toDouble()) / Math.log10(1024.0)).toInt()
    return String.format(Locale.US, "%.1f %s", sizeBytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
}

private fun triggerSystemUninstall(context: Context, packageName: String) {
    val intent = Intent(Intent.ACTION_DELETE).apply {
        data = Uri.parse("package:$packageName")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

@Composable
private fun DetailRow(label: String, value: String) {
    Text(
        text = buildAnnotatedString {
            withStyle(style = SpanStyle(color = Color(0xFF3B82F6), fontWeight = FontWeight.SemiBold)) {
                append("$label: ")
            }
            withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.onBackground)) {
                append(value)
            }
        },
        fontSize = 14.scaledSp
    )
}

@Composable
private fun BottomActionButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.scaledDp))
            .border(
                width = 1.scaledDp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.scaledDp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.scaledDp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.scaledDp)
        )
        Spacer(Modifier.width(8.scaledDp))
        Text(
            text = label,
            fontSize = 12.scaledSp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
// ============================================================================
// DUMMY DATA & PREVIEWS (EASY TO REMOVE IN THE FUTURE)
// Everything below this line can be deleted without breaking the screen.
// ============================================================================

private fun getPreviewSplitApks(): List<SplitApkInfo> = listOf(
    SplitApkInfo(name = "base.apk", sizeLabel = "38.4 MB", fullPath = "/data/app/base.apk"),
    SplitApkInfo(name = "split_config.arm64_v8a.apk", sizeLabel = "12.8 MB", fullPath = "/data/app/split_config.arm64_v8a.apk"),
    SplitApkInfo(name = "split_config.xxhdpi.apk", sizeLabel = "6.1 MB", fullPath = "/data/app/split_config.xxhdpi.apk"),
    SplitApkInfo(name = "split_config.en.apk", sizeLabel = "1.2 MB", fullPath = "/data/app/split_config.en.apk")
)

private val PreviewDummySplitApp = InstalledAppUi(
    packageName = "com.spotify.music",
    appName = "Spotify: Music and Podcasts",
    versionName = "v8.9.74",
    sizeLabel = "58.5 MB",
    sizeBytes = 61341696L,
    isSystemApp = false,
    isFavorite = true,
    isSplit = true,
    iconBg1 = Color(0xFF1DB954),
    iconLetter = "S"
)

private val PreviewDummyRegularApp = InstalledAppUi(
    packageName = "org.telegram.messenger",
    appName = "Telegram",
    versionName = "v10.14.5",
    sizeLabel = "72.1 MB",
    sizeBytes = 75602944L,
    isSystemApp = false,
    isFavorite = false,
    isSplit = false,
    iconBg1 = Color(0xFF29A9EB),
    iconLetter = "T"
)

// ── 1. Phone Previews ─────────────────────────────────────────
@Preview(name = "Phone - Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewAppDetailsPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        AppDetailsScreen(
            app = PreviewDummySplitApp,
            onBack = {},
            onExtract = {},
            onOpenApp = {},
            onToggleFavorite = {},
            onUninstall = {}
        )
    }
}

@Preview(name = "Phone - Light", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewAppDetailsPhoneLight() {
    ApkExtractorTheme(darkTheme = false) {
        AppDetailsScreen(
            app = PreviewDummyRegularApp,
            onBack = {},
            onExtract = {},
            onOpenApp = {},
            onToggleFavorite = {},
            onUninstall = {}
        )
    }
}

// ── 2. Tablet Previews ────────────────────────────────────────
@Preview(name = "Tablet 10-inch - Dark", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewAppDetailsTabletDark() {
    ApkExtractorTheme(darkTheme = true) {
        AppDetailsScreen(
            app = PreviewDummySplitApp,
            onBack = {},
            onExtract = {},
            onOpenApp = {},
            onToggleFavorite = {},
            onUninstall = {}
        )
    }
}

// ── 3. Android TV Preview ─────────────────────────────────────
@Preview(name = "Android TV 1080p - Dark", device = Devices.TV_1080p, showBackground = true)
@Composable
private fun PreviewAppDetailsTvDark() {
    ApkExtractorTheme(darkTheme = true) {
        AppDetailsScreen(
            app = PreviewDummySplitApp,
            onBack = {},
            onExtract = {},
            onOpenApp = {},
            onToggleFavorite = {},
            onUninstall = {}
        )
    }
}

// ── 4. Foldable Preview ───────────────────────────────────────
@Preview(name = "Foldable Screen - Dark", device = Devices.FOLDABLE, showBackground = true)
@Composable
private fun PreviewAppDetailsFoldableDark() {
    ApkExtractorTheme(darkTheme = true) {
        AppDetailsScreen(
            app = PreviewDummyRegularApp,
            onBack = {},
            onExtract = {},
            onOpenApp = {},
            onToggleFavorite = {},
            onUninstall = {}
        )
    }
}