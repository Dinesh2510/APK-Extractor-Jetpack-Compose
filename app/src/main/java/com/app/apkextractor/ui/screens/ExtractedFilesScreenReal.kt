/*
 * Project     : APK Extractor
 * File        : ExtractedFilesScreenReal.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import com.app.apkextractor.data.ExtractedFileUi
import com.app.apkextractor.ui.components.ApkAlertDialog
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.components.EmptyState
import com.app.apkextractor.ui.theme.ApkColors
import com.app.apkextractor.ui.theme.ApkExtractorTheme
import com.app.apkextractor.ui.theme.scaledDp
import com.app.apkextractor.ui.theme.scaledSp
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtractedFilesScreenReal(
    files: List<Pair<ExtractedFileUi, Uri>>,
    isLoading: Boolean = false,
    onBack: () -> Unit = {},
    onShare: (Uri) -> Unit = {},
    onInstall: (Uri, String) -> Unit = { _, _ -> },
    onDelete: (Uri) -> Unit = {},
    onDeleteMultiple: (List<Uri>) -> Unit = { uris -> uris.forEach(onDelete) }
) {
    var fileToDelete by remember { mutableStateOf<Pair<ExtractedFileUi, Uri>?>(null) }
    var selectedFileForSheet by remember { mutableStateOf<Pair<ExtractedFileUi, Uri>?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // ── Multi-Select Mode ──
    val selectedUris = remember { mutableStateListOf<Uri>() }
    val isSelectionMode = selectedUris.isNotEmpty()
    var showBatchDeleteDialog by remember { mutableStateOf(false) }

    // Intercept back button to clear selection first
    BackHandler(enabled = isSelectionMode) {
        selectedUris.clear()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (isSelectionMode) {
                        IconButton(onClick = { selectedUris.clear() }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Selection")
                        }
                    } else {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                title = {
                    Text(
                        text = when {
                            isSelectionMode -> "${selectedUris.size} selected"
                            isLoading -> "Loading Backups..."
                            else -> "Extracted Files (${files.size})"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.scaledSp
                    )
                },
                actions = {
                    if (isSelectionMode) {
                        val allSelected = files.isNotEmpty() && selectedUris.size == files.size
                        IconButton(onClick = {
                            if (allSelected) {
                                selectedUris.clear()
                            } else {
                                selectedUris.clear()
                                selectedUris.addAll(files.map { it.second })
                            }
                        }) {
                            Icon(
                                imageVector = if (allSelected) Icons.Filled.Deselect else Icons.Filled.SelectAll,
                                contentDescription = if (allSelected) "Deselect All" else "Select All",
                                tint = Color(0xFF3B82F6)
                            )
                        }

                        IconButton(
                            onClick = { showBatchDeleteDialog = true },
                            enabled = selectedUris.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete Selected",
                                tint = if (selectedUris.isNotEmpty()) ApkColors.Danger else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isSelectionMode) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF3B82F6),
                            strokeWidth = 3.scaledDp,
                            modifier = Modifier.size(48.scaledDp)
                        )
                        Spacer(Modifier.height(16.scaledDp))
                        Text(
                            text = "Reading storage directory...",
                            fontSize = 14.scaledSp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                files.isEmpty() -> {
                    EmptyState(
                        icon = Icons.Filled.FolderOff,
                        title = "No extracted files yet",
                        subtitle = "Files you extract will show up here.",
                        actionLabel = "Extract Apps",
                        onAction = onBack
                    )
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(
                            visible = !isSelectionMode,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                StorageHeaderSection(extractedFiles = files)
                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = WindowInsets.navigationBars.asPaddingValues()
                        ) {
                            items(files, key = { it.second.toString() }) { (file, uri) ->
                                val isSelected = uri in selectedUris

                                SwipeableSelectableFileRow(
                                    file = file,
                                    fileUri = uri,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = isSelected,
                                    onClick = {
                                        if (isSelectionMode) {
                                            if (isSelected) selectedUris.remove(uri) else selectedUris.add(uri)
                                        } else {
                                            selectedFileForSheet = file to uri
                                        }
                                    },
                                    onLongClick = {
                                        if (!isSelectionMode) {
                                            selectedUris.add(uri)
                                        }
                                    },
                                    onSwipeDelete = {
                                        fileToDelete = file to uri
                                    }
                                )
                            }
                            item { Spacer(Modifier.height(80.scaledDp)) }
                        }
                    }
                }
            }
        }
    }

    // ── Bottom Sheet Details (Single item) ──
    if (selectedFileForSheet != null && !isSelectionMode) {
        ModalBottomSheet(
            onDismissRequest = { selectedFileForSheet = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            val (file, uri) = selectedFileForSheet!!
            val context = LocalContext.current

            ExtractedFileDetailsSheet(
                file = file,
                uri = uri,
                onShare = {
                    onShare(uri)
                    selectedFileForSheet = null
                },
                onInstall = {
                    onInstall(uri, file.fileName)
                    selectedFileForSheet = null
                },
                onDelete = {
                    fileToDelete = file to uri
                    selectedFileForSheet = null
                },
                onOpenPlayStore = {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${file.packageName}")).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${file.packageName}")).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(webIntent)
                    }
                    selectedFileForSheet = null
                }
            )
        }
    }

    // ── Single File Delete Confirmation Dialog ──
    fileToDelete?.let { (file, uri) ->
        ApkAlertDialog(
            icon = Icons.Filled.Delete,
            iconTint = ApkColors.Danger,
            title = "Delete ${file.fileName}?",
            message = "This will permanently delete the extracted APK file. This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                onDelete(uri)
                selectedUris.remove(uri)
                fileToDelete = null
            },
            onDismiss = { fileToDelete = null }
        )
    }

    // ── Batch Delete Confirmation Dialog ──
    if (showBatchDeleteDialog) {
        ApkAlertDialog(
            icon = Icons.Filled.DeleteSweep,
            iconTint = ApkColors.Danger,
            title = "Delete ${selectedUris.size} backups?",
            message = "This will permanently delete the selected APK files from your device. This cannot be undone.",
            confirmLabel = "Delete All (${selectedUris.size})",
            onConfirm = {
                val targets = selectedUris.toList()
                onDeleteMultiple(targets)
                selectedUris.clear()
                showBatchDeleteDialog = false
            },
            onDismiss = { showBatchDeleteDialog = false }
        )
    }
}

// ────────────────────────────────────────────────────────────────
// Swipeable + Selectable Row Component with Full Animation
// ────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun SwipeableSelectableFileRow(
    file: ExtractedFileUi,
    fileUri: Uri,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (!isSelectionMode && value != SwipeToDismissBoxValue.Settled) {
                onSwipeDelete()
            }
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = !isSelectionMode,
        enableDismissFromEndToStart = !isSelectionMode,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val color by animateColorAsState(
                targetValue = if (direction != SwipeToDismissBoxValue.Settled) Color(0xFFE53935) else Color.Transparent,
                label = "delete_bg"
            )
            val iconScale by animateFloatAsState(
                targetValue = if (direction != SwipeToDismissBoxValue.Settled) 1.25f else 0.75f,
                animationSpec = spring(),
                label = "delete_scale"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color)
                    .padding(horizontal = 24.scaledDp),
                contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete",
                    tint = Color.White,
                    modifier = Modifier.scale(iconScale)
                )
            }
        },
        content = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        else MaterialTheme.colorScheme.background
                    )
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                    .padding(horizontal = 16.scaledDp, vertical = 12.scaledDp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Animated Checkbox when in Selection Mode
                AnimatedVisibility(
                    visible = isSelectionMode,
                    enter = expandHorizontally() + fadeIn(),
                    exit = shrinkHorizontally() + fadeOut()
                ) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onClick() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Color(0xFF3B82F6),
                            checkmarkColor = Color.White
                        ),
                        modifier = Modifier.padding(end = 12.scaledDp)
                    )
                }

                // App Icon (Loads genuine APK icon directly)
                AppIconImage(
                    packageName = file.packageName,
                    fallbackLetter = file.iconLetter,
                    fallbackColor = file.iconBg1,
                    size = 48.scaledDp,
                    fileUri = fileUri,
                    isSplit = file.isSplit
                )

                Spacer(Modifier.width(16.scaledDp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.fileName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.scaledSp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.scaledDp))
                    Text(
                        text = "${file.sizeLabel} • ${file.dateLabel}",
                        fontSize = 12.scaledSp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}

// ────────────────────────────────────────────────────────────────
// Storage Header Section
// ────────────────────────────────────────────────────────────────

@Composable
private fun StorageHeaderSection(extractedFiles: List<Pair<ExtractedFileUi, Uri>>) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }

    val storageStats = remember(extractedFiles) {
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes
            val available = stat.availableBytes
            val used = total - available
            val backupBytes = extractedFiles.sumOf { parseSizeLabelToBytes(it.first.sizeLabel) }
            Triple(total, used, backupBytes)
        } catch (_: Exception) {
            Triple(1L, 0L, 0L)
        }
    }

    val totalBytes = storageStats.first
    val usedBytes = storageStats.second
    val backupBytes = storageStats.third

    val totalSpaceStr = Formatter.formatFileSize(context, totalBytes)
    val backupSpaceStr = Formatter.formatFileSize(context, backupBytes)

    val usedRatio = (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
    val backupRatio = (backupBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0.001f, 1f)
    val percentStr = String.format(Locale.US, "%.2f %%", (backupBytes.toDouble() / totalBytes.toDouble()) * 100)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(horizontal = 16.scaledDp, vertical = 12.scaledDp)
    ) {
        Text("Space taken by Backups:", color = Color(0xFF3B82F6), fontWeight = FontWeight.SemiBold, fontSize = 14.scaledSp)
        Spacer(Modifier.height(10.scaledDp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.scaledDp)
                .clip(CircleShape)
                .background(Color.DarkGray.copy(alpha = 0.3f))
        ) {
            Box(modifier = Modifier.fillMaxWidth(usedRatio).fillMaxHeight().background(Color(0xFF283593)))
            Box(modifier = Modifier.fillMaxWidth(backupRatio).fillMaxHeight().background(Color(0xFF3B82F6)))
        }

        Spacer(Modifier.height(8.scaledDp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(percentStr, fontSize = 13.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$backupSpaceStr / $totalSpaceStr", fontSize = 13.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = "Toggle Legend",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (expanded) {
            Column(modifier = Modifier.padding(top = 8.scaledDp), verticalArrangement = Arrangement.spacedBy(6.scaledDp)) {
                StorageLegendRow(Color(0xFF3B82F6), "Extracted Backups ($backupSpaceStr)")
                StorageLegendRow(Color(0xFF283593), "Used Space on device (${Formatter.formatFileSize(context, usedBytes)})")
                StorageLegendRow(Color.DarkGray.copy(alpha = 0.8f), "Device Space total ($totalSpaceStr)")
            }
        }
    }
}

private fun parseSizeLabelToBytes(sizeLabel: String): Long {
    return try {
        val parts = sizeLabel.trim().split(" ")
        if (parts.size != 2) return 0L
        val value = parts[0].toDoubleOrNull() ?: return 0L
        when (parts[1].uppercase(Locale.US)) {
            "KB" -> (value * 1024L).toLong()
            "MB" -> (value * 1024L * 1024L).toLong()
            "GB" -> (value * 1024L * 1024L * 1024L).toLong()
            else -> value.toLong()
        }
    } catch (_: Exception) {
        0L
    }
}

@Composable
private fun StorageLegendRow(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.scaledDp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.scaledDp))
        Text(label, fontSize = 13.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ────────────────────────────────────────────────────────────────
// Bottom Sheet Details
// ────────────────────────────────────────────────────────────────

@Composable
private fun ExtractedFileDetailsSheet(
    file: ExtractedFileUi,
    uri: Uri,
    onShare: () -> Unit,
    onInstall: () -> Unit,
    onDelete: () -> Unit,
    onOpenPlayStore: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.scaledDp, vertical = 8.scaledDp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconImage(
                packageName = file.packageName,
                fallbackLetter = file.iconLetter,
                fallbackColor = file.iconBg1,
                size = 56.scaledDp,
                fileUri = uri,
                isSplit = file.isSplit
            )
            Spacer(Modifier.width(16.scaledDp))
            Column(modifier = Modifier.weight(1f)) {
                Text(file.appName, fontWeight = FontWeight.Bold, fontSize = 18.scaledSp, color = MaterialTheme.colorScheme.onSurface)
                Text(file.packageName, fontSize = 13.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(16.scaledDp))
        HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
        Spacer(Modifier.height(16.scaledDp))

        Column(verticalArrangement = Arrangement.spacedBy(10.scaledDp)) {
            SheetDetailRow("APK Source-Uri", uri.toString())
            SheetDetailRow("APK file name", file.fileName)
            SheetDetailRow("APK Type", if (file.isSplit) "Split APK (APKS)" else "Base APK")
            SheetDetailRow("APK size", file.sizeLabel)
            SheetDetailRow("Created on", file.dateLabel)
            SheetDetailRow("Min SDK", file.minSdk)
            SheetDetailRow("Target SDK", file.targetSdk)
            SheetDetailRow("Version name", file.versionName)
            SheetDetailRow("Version number", file.versionCode)
        }

        Spacer(Modifier.height(24.scaledDp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 16.scaledDp),
            horizontalArrangement = Arrangement.spacedBy(12.scaledDp)
        ) {
            SheetActionButton(Icons.Filled.Share, "Share", onShare)
            SheetActionButton(Icons.Filled.Android, "Install", onInstall)

            if (file.isPlayStore) {
                SheetActionButton(Icons.Filled.Shop, "Play Store", onOpenPlayStore)
            }

            SheetActionButton(Icons.Filled.Delete, "Delete", onDelete)
        }
    }
}

@Composable
private fun SheetDetailRow(label: String, value: String) {
    Text(
        text = buildAnnotatedString {
            withStyle(style = SpanStyle(color = Color(0xFF3B82F6), fontWeight = FontWeight.SemiBold)) {
                append("$label: ")
            }
            withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.onBackground)) {
                append(value)
            }
        },
        fontSize = 13.scaledSp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun SheetActionButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.scaledDp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(1.scaledDp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.scaledDp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.scaledDp, vertical = 10.scaledDp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = Color(0xFF3B82F6), modifier = Modifier.size(18.scaledDp))
        Spacer(Modifier.width(8.scaledDp))
        Text(label, fontSize = 13.scaledSp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

// ============================================================================
// DUMMY DATA & PREVIEWS (EASY TO REMOVE IN THE FUTURE)
// Everything below this line can be deleted without breaking the screen.
// ============================================================================

private val PreviewDummyExtractedFiles = listOf(
    ExtractedFileUi(
        fileName = "WhatsApp_v2.24.12.7.apk",
        appName = "WhatsApp Messenger",
        sizeLabel = "42.8 MB",
        dateLabel = "14 Oct 2026",
        iconBg1 = Color(0xFF25D366),
        iconBg2 = null,
        iconLetter = "W",
        packageName = "com.whatsapp",
        versionName = "2.24.12.7",
        versionCode = "2412070",
        minSdk = "21",
        targetSdk = "34",
        isSplit = false,
        isPlayStore = true
    ) to Uri.parse("content://dummy/whatsapp.apk"),
    ExtractedFileUi(
        fileName = "Spotify_v8.9.74.apks",
        appName = "Spotify",
        sizeLabel = "58.5 MB",
        dateLabel = "12 Oct 2026",
        iconBg1 = Color(0xFF1DB954),
        iconBg2 = null,
        iconLetter = "S",
        packageName = "com.spotify.music",
        versionName = "8.9.74",
        versionCode = "8974001",
        minSdk = "26",
        targetSdk = "35",
        isSplit = true,
        isPlayStore = true
    ) to Uri.parse("content://dummy/spotify.apks"),
    ExtractedFileUi(
        fileName = "Telegram_v10.14.5.apk",
        appName = "Telegram",
        sizeLabel = "72.1 MB",
        dateLabel = "10 Oct 2026",
        iconBg1 = Color(0xFF29A9EB),
        iconBg2 = null,
        iconLetter = "T",
        packageName = "org.telegram.messenger",
        versionName = "10.14.5",
        versionCode = "101450",
        minSdk = "23",
        targetSdk = "34",
        isSplit = false,
        isPlayStore = false
    ) to Uri.parse("content://dummy/telegram.apk")
)

// ── 1. Phone Previews ─────────────────────────────────────────
@Preview(name = "1. Phone - Dark Theme", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewExtractedFilesPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractedFilesScreenReal(files = PreviewDummyExtractedFiles)
    }
}

@Preview(name = "2. Phone - Light Theme", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewExtractedFilesPhoneLight() {
    ApkExtractorTheme(darkTheme = false) {
        ExtractedFilesScreenReal(files = PreviewDummyExtractedFiles)
    }
}

// ── 2. Tablet Preview ─────────────────────────────────────────
@Preview(name = "3. Tablet 10-inch - Dark", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewExtractedFilesTabletDark() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractedFilesScreenReal(files = PreviewDummyExtractedFiles)
    }
}

// ── 3. Android TV Preview ─────────────────────────────────────
@Preview(name = "4. Android TV 1080p - Dark", device = Devices.TV_1080p, showBackground = true)
@Composable
private fun PreviewExtractedFilesTvDark() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractedFilesScreenReal(files = PreviewDummyExtractedFiles)
    }
}

// ── 4. Foldable Preview ───────────────────────────────────────
@Preview(name = "5. Foldable Screen - Dark", device = Devices.FOLDABLE, showBackground = true)
@Composable
private fun PreviewExtractedFilesFoldableDark() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractedFilesScreenReal(files = PreviewDummyExtractedFiles)
    }
}