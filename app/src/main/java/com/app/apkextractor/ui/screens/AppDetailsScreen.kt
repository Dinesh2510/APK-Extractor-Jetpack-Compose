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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.apkextractor.data.ExtractedFileUi
import com.app.apkextractor.data.InstalledAppUi
import com.app.apkextractor.ui.components.ApkAlertDialog
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.theme.ApkColors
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
                title = { Text("App Details", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                .padding(horizontal = 20.dp)
        ) {
            // ── Header Section ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconImage(app.packageName, app.iconLetter, app.iconBg1, size = 64.dp)
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = app.packageName,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSplitApp) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(SplitBadgeColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "SPLIT APK (${splitApks.size})",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SplitBadgeColor
                                )
                            }
                        }

                        if (alreadyExtracted) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ApkColors.Success.copy(alpha = 0.15f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = ApkColors.Success,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "EXTRACTED",
                                        fontSize = 10.sp,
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
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Split APKs Expandable Accordion Card ──
            if (isSplitApp && splitApks.isNotEmpty()) {
                val arrowRotation by animateFloatAsState(
                    targetValue = if (isSplitCardExpanded) 180f else 0f,
                    label = "arrowRotation"
                )

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = SplitBadgeColor.copy(alpha = 0.08f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { isSplitCardExpanded = !isSplitCardExpanded }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = null,
                                    tint = SplitBadgeColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Split APK Components (${splitApks.size})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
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
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "This app consists of multiple modular split files. All are required to install together:",
                                    fontSize = 12.sp,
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

                Spacer(Modifier.height(16.dp))
            }

            // ── Details Box ──
            val df = SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.getDefault())

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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

            Spacer(Modifier.height(24.dp))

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
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ApkColors.Danger.copy(alpha = 0.1f),
                    contentColor = ApkColors.Danger
                ),
                elevation = null
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Uninstall", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Uninstall App", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }

            Spacer(Modifier.height(32.dp))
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
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(SplitBadgeColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = index.toString(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SplitBadgeColor
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = split.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = split.sizeLabel,
                fontSize = 11.sp,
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
        fontSize = 14.sp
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
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}