/*
 * Project     : APK Extractor
 * File        : ExtractionScreens.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import com.app.apkextractor.data.ExtractedFileUi
import com.app.apkextractor.data.SampleData
import com.app.apkextractor.ui.components.AppIconBadge
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.components.ApkAlertDialog
import com.app.apkextractor.ui.components.EmptyState
import com.app.apkextractor.ui.components.StorageWarningBanner
import com.app.apkextractor.ui.theme.ApkColors

// ────────────────────────────────────────────────────────────────
// 7. EXTRACTION PROGRESS
// ────────────────────────────────────────────────────────────────
@Composable
fun ExtractionProgressScreen(
    appName: String,
    versionName: String,
    progressPercent: Int,
    iconBg: Color,
    onCancel: () -> Unit,
    packageName: String? = null
) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Extracting APK", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }

        Spacer(Modifier.weight(1f))

        if (packageName != null) {
            AppIconImage(packageName, appName.take(1), iconBg, size = 72.dp)
        } else {
            AppIconBadge(appName.take(1), iconBg, size = 72.dp)
        }
        Spacer(Modifier.height(16.dp))
        Text(appName, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(versionName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.height(36.dp))

        Box(modifier = Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { progressPercent / 100f },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 10.dp,
                color = ApkColors.AccentBlue,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Text("$progressPercent%", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }

        Spacer(Modifier.height(24.dp))
        Text("Extracting...", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
        Text("Please wait while we extract the APK file.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.weight(1f))

        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("Cancel") }
        Spacer(Modifier.height(16.dp))
    }
}

// ────────────────────────────────────────────────────────────────
// 8. SUCCESS SCREEN
// ────────────────────────────────────────────────────────────────
@Composable
fun ExtractionSuccessScreen(
    extractedFile: ExtractedFileUi,
    savedPath: String,
    onOpenFolder: () -> Unit,
    onShare: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        Box(
            modifier = Modifier.size(84.dp).clip(CircleShape).background(ApkColors.Success.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Check, contentDescription = null, tint = ApkColors.Success, modifier = Modifier.size(40.dp)) }

        Spacer(Modifier.height(24.dp))
        Text("APK Extracted\nSuccessfully!", fontWeight = FontWeight.Bold, fontSize = 20.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)

        Spacer(Modifier.height(28.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(extractedFile.iconLetter, extractedFile.iconBg1, extractedFile.iconBg2)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(extractedFile.appName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(extractedFile.sizeLabel, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Folder, contentDescription = null, tint = ApkColors.Warning, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Saved to:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(savedPath, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onOpenFolder,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
        ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open Folder", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = onShare,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Share APK")
        }

        Spacer(Modifier.height(14.dp))
        TextButton(onClick = onDone) { Text("Done", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Spacer(Modifier.height(10.dp))
    }
}

// ────────────────────────────────────────────────────────────────
// Bonus: EXTRACTION FAILED
// ────────────────────────────────────────────────────────────────
@Composable
fun ExtractionFailedScreen(
    appName: String,
    reason: String,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(84.dp).clip(CircleShape).background(ApkColors.Danger.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = ApkColors.Danger, modifier = Modifier.size(40.dp)) }

        Spacer(Modifier.height(24.dp))
        Text("Extraction Failed", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.dp))
        Text("Couldn't extract $appName.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(reason, fontSize = 12.sp, color = ApkColors.Danger, textAlign = androidx.compose.ui.text.style.TextAlign.Center)

        Spacer(Modifier.height(28.dp))

        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
        ) { Text("Try Again", fontWeight = FontWeight.SemiBold) }

        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onCancel) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

// ────────────────────────────────────────────────────────────────
// 9. EXTRACTED FILES
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtractedFilesScreen(
    onBack: () -> Unit,
    onShare: (ExtractedFileUi) -> Unit,
    onInstall: (ExtractedFileUi) -> Unit
) {
    var files by remember { mutableStateOf(SampleData.extractedFiles) }
    var fileToDelete by remember { mutableStateOf<ExtractedFileUi?>(null) }
    var showLowStorage by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                title = { Text("Extracted Files (${files.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Filled.Search, contentDescription = "Search") }
                    IconButton(onClick = {}) { Icon(Icons.Filled.MoreVert, contentDescription = "More") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (files.isEmpty()) {
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                EmptyState(
                    icon = Icons.Filled.FolderOff,
                    title = "No extracted files yet",
                    subtitle = "Files you extract will show up here.",
                    actionLabel = "Extract Apps",
                    onAction = onBack
                )
            }
        } else {
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                if (showLowStorage) {
                    StorageWarningBanner("320 MB", modifier = Modifier.padding(16.dp))
                }
                LazyColumn {
                    items(files, key = { it.fileName }) { file ->
                        ExtractedFileRow(
                            file = file,
                            onShare = { onShare(file) },
                            onInstall = { onInstall(file) },
                            onDelete = { fileToDelete = file }
                        )
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    fileToDelete?.let { file ->
        ApkAlertDialog(
            icon = Icons.Filled.Delete,
            iconTint = ApkColors.Danger,
            title = "Delete ${file.fileName}?",
            message = "This will permanently delete the extracted APK file. This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                files = files.filterNot { it.fileName == file.fileName }
                fileToDelete = null
            },
            onDismiss = { fileToDelete = null }
        )
    }
}

@Composable
private fun ExtractedFileRow(
    file: ExtractedFileUi,
    onShare: () -> Unit,
    onInstall: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconBadge(file.iconLetter, file.iconBg1, file.iconBg2)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(file.fileName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text("${file.sizeLabel} • ${file.dateLabel}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box {
            IconButton(onClick = { showMenu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Options") }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(text = { Text("Share") }, leadingIcon = { Icon(Icons.Filled.Share, null) }, onClick = { showMenu = false; onShare() })
                DropdownMenuItem(text = { Text("Install") }, leadingIcon = { Icon(Icons.Filled.InstallMobile, null) }, onClick = { showMenu = false; onInstall() })
                DropdownMenuItem(text = { Text("Delete") }, leadingIcon = { Icon(Icons.Filled.Delete, null, tint = ApkColors.Danger) }, onClick = { showMenu = false; onDelete() })
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────
// 9b. EXTRACTED FILES — real-data variant, backed by SAF Uris
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtractedFilesScreenReal(
    files: List<Pair<ExtractedFileUi, Uri>>,
    onBack: () -> Unit,
    onShare: (Uri) -> Unit,
    onInstall: (Uri) -> Unit,
    onDelete: (Uri) -> Unit
) {
    var fileToDelete by remember { mutableStateOf<Pair<ExtractedFileUi, Uri>?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                title = { Text("Extracted Files (${files.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (files.isEmpty()) {
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                EmptyState(
                    icon = Icons.Filled.FolderOff,
                    title = "No extracted files yet",
                    subtitle = "Files you extract will show up here.",
                    actionLabel = "Extract Apps",
                    onAction = onBack
                )
            }
        } else {
            LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
                items(files, key = { it.second.toString() }) { (file, uri) ->
                    var showMenu by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconBadge(file.iconLetter, file.iconBg1, file.iconBg2)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.fileName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            Text("${file.sizeLabel} • ${file.dateLabel}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Options") }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(text = { Text("Share") }, leadingIcon = { Icon(Icons.Filled.Share, null) }, onClick = { showMenu = false; onShare(uri) })
                                DropdownMenuItem(text = { Text("Install") }, leadingIcon = { Icon(Icons.Filled.InstallMobile, null) }, onClick = { showMenu = false; onInstall(uri) })
                                DropdownMenuItem(text = { Text("Delete") }, leadingIcon = { Icon(Icons.Filled.Delete, null, tint = ApkColors.Danger) }, onClick = { showMenu = false; fileToDelete = file to uri })
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    fileToDelete?.let { (file, uri) ->
        ApkAlertDialog(
            icon = Icons.Filled.Delete,
            iconTint = ApkColors.Danger,
            title = "Delete ${file.fileName}?",
            message = "This will permanently delete the extracted APK file. This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = { onDelete(uri); fileToDelete = null },
            onDismiss = { fileToDelete = null }
        )
    }
}

/** Bottom action bar variant matching screen 9's footer: Share / Install / Delete */
@Composable
fun ExtractedFilesBottomBar(onShare: () -> Unit, onInstall: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        BottomBarAction(Icons.Filled.Share, "Share", onShare)
        BottomBarAction(Icons.Filled.InstallMobile, "Install", onInstall)
        BottomBarAction(Icons.Filled.Delete, "Delete", onDelete, tint = ApkColors.Danger)
    }
}

@Composable
private fun BottomBarAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit, tint: Color = ApkColors.AccentBlue) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Icon(icon, contentDescription = label, tint = tint)
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = tint)
    }
}
