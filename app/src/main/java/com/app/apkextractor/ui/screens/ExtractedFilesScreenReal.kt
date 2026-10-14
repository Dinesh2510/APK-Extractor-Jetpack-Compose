
// ────────────────────────────────────────────────────────────────
// 9b. EXTRACTED FILES — Real Data Variant with Dynamic Real-Time Calculations
// ────────────────────────────────────────────────────────────────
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.apkextractor.data.ExtractedFileUi
import com.app.apkextractor.ui.components.ApkAlertDialog
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.components.EmptyState
import com.app.apkextractor.ui.theme.ApkColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtractedFilesScreenReal(
    files: List<Pair<ExtractedFileUi, Uri>>,
    isLoading: Boolean = false,
    onBack: () -> Unit,
    onShare: (Uri) -> Unit,
    onInstall: (Uri, String) -> Unit,
    onDelete: (Uri) -> Unit,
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
                        fontSize = 18.sp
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
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Reading storage directory...",
                            fontSize = 14.sp,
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
                            item { Spacer(Modifier.height(80.dp)) }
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
                    .padding(horizontal = 24.dp),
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }

                // App Icon (Loads genuine APK icon directly)
                AppIconImage(
                    packageName = file.packageName,
                    fallbackLetter = file.iconLetter,
                    fallbackColor = file.iconBg1,
                    size = 48.dp,
                    fileUri = fileUri,
                    isSplit = file.isSplit
                )

                Spacer(Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.fileName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${file.sizeLabel} • ${file.dateLabel}",
                        fontSize = 12.sp,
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
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("Space taken by Backups:", color = Color(0xFF3B82F6), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.DarkGray.copy(alpha = 0.3f))
        ) {
            Box(modifier = Modifier.fillMaxWidth(usedRatio).fillMaxHeight().background(Color(0xFF283593)))
            Box(modifier = Modifier.fillMaxWidth(backupRatio).fillMaxHeight().background(Color(0xFF3B82F6)))
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(percentStr, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$backupSpaceStr / $totalSpaceStr", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = "Toggle Legend",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (expanded) {
            Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconImage(
                packageName = file.packageName,
                fallbackLetter = file.iconLetter,
                fallbackColor = file.iconBg1,
                size = 56.dp,
                fileUri = uri,
                isSplit = file.isSplit
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(file.appName, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(file.packageName, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
        Spacer(Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun SheetActionButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = Color(0xFF3B82F6), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}