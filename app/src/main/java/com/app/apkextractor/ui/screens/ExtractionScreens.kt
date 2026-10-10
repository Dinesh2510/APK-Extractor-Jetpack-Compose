/*
 * Project     : APK Extractor
 * File        : ExtractionScreens.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.app.apkextractor.ui.components.AppIconBadge
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.components.EmptyState
import com.app.apkextractor.ui.components.StorageWarningBanner
import com.app.apkextractor.ui.theme.ApkColors
import androidx.activity.compose.BackHandler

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
    var showCancelDialog by remember { mutableStateOf(false) }

    // Intercept physical hardware back button
    BackHandler {
        showCancelDialog = true
    }

    // Show warning dialog if user tries to go back or cancel
    if (showCancelDialog) {
        ApkAlertDialog(
            icon = Icons.Filled.Warning,
            iconTint = ApkColors.Warning,
            title = "Cancel Extraction?",
            message = "Are you sure you want to stop? The extraction process will be cancelled and the incomplete file will be discarded.",
            confirmLabel = "Stop",
            onConfirm = {
                showCancelDialog = false
                onCancel() // Actually cancel it now
            },
            onDismiss = { showCancelDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Hook top back arrow to the dialog
            IconButton(onClick = { showCancelDialog = true }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Extracting APK", fontWeight = FontWeight.Bold, fontSize = 17.sp,color = MaterialTheme.colorScheme.onSurface)
        }

        Spacer(Modifier.weight(1f))

        // Show the real app icon during progress
        if (packageName != null) {
            AppIconImage(
                packageName = packageName,
                fallbackLetter = appName.take(1),
                fallbackColor = iconBg,
                size = 72.dp
            )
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

        // Hook bottom cancel button to the dialog
        OutlinedButton(
            onClick = { showCancelDialog = true },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("Cancel") }
        Spacer(Modifier.height(16.dp))
    }
}

// ────────────────────────────────────────────────────────────────
// 8. SUCCESS SCREEN
// ────────────────────────────────────────────────────────────────
// In ExtractionScreens.kt

/**
 * Universal Share Helper for newly extracted files
 */
fun shareExtractedFile(context: Context, fileUi: ExtractedFileUi, fileUri: Uri? = null) {
    try {
        val uriToShare: Uri? = fileUri ?: if (fileUi.filePath.isNotEmpty()) {
            Uri.parse(fileUi.filePath)
        } else null

        if (uriToShare == null) {
            Toast.makeText(context, "File URI not found", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uriToShare)
            putExtra(Intent.EXTRA_SUBJECT, "${fileUi.appName} APK")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${fileUi.appName} APK"))
    } catch (e: Exception) {
        Toast.makeText(context, "Failed to share: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun ExtractionSuccessScreen(
    extractedFile: ExtractedFileUi,
    savedPath: String,
    folderUri: String? = null, // <--- Add the actual URI string here
    onOpenFolder: () -> Unit,
    onShare: () -> Unit,
    onDone: () -> Unit,
    packageName: String? = null
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(ApkColors.Success.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = ApkColors.Success,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "APK Extracted\nSuccessfully!",
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(28.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconImage(
                packageName = extractedFile.packageName,
                fallbackLetter = extractedFile.iconLetter,
                fallbackColor = extractedFile.iconBg1,
                size = 48.dp
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    extractedFile.appName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    extractedFile.sizeLabel,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // ── Saved to Row with View Icon Button ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Folder,
                contentDescription = null,
                tint = ApkColors.Warning,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Saved to:",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    savedPath,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { openFolderInFileManager(context, folderUri ?: savedPath) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = "View in File Manager",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.weight(1f))

        // Renamed button from "Open Folder" to "Extracted Files"
        Button(
            onClick = onOpenFolder,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
        ) {
            Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Extracted Files", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = onShare,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Share APK")
        }

        Spacer(Modifier.height(14.dp))
        TextButton(onClick = onDone) {
            Text("Done", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
    }
}

/**
 * Launches the device file manager directly at the target directory.
 */
fun openFolderInFileManager(context: Context, folderUriString: String?) {
    if (folderUriString.isNullOrEmpty()) {
        Toast.makeText(context, "Folder path not available", Toast.LENGTH_SHORT).show()
        return
    }

    try {
        val rawUri = Uri.parse(folderUriString)

        // 1. If it's a Storage Access Framework (SAF) Document Tree URI:
        val folderIntent = if (rawUri.scheme == "content") {
            // Build direct document URI from the tree URI so file manager opens directly inside it
            val docUri = if (DocumentsContract.isDocumentUri(context, rawUri)) {
                rawUri
            } else {
                try {
                    val treeDocId = DocumentsContract.getTreeDocumentId(rawUri)
                    DocumentsContract.buildDocumentUriUsingTree(rawUri, treeDocId)
                } catch (e: Exception) {
                    rawUri
                }
            }

            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            // 2. If it's a standard File Path (file:// or raw absolute path):
            val cleanPath = if (folderUriString.startsWith("file://")) folderUriString.removePrefix("file://") else folderUriString
            val file = java.io.File(cleanPath)

            val contentUri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "resource/folder")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        context.startActivity(Intent.createChooser(folderIntent, "Open Extracted Folder"))
    } catch (e: Exception) {
        // Fallback for file managers that only accept generic document/folder intents
        try {
            val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                val uri = Uri.parse(folderUriString)
                setDataAndType(uri, "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(fallbackIntent, "Open Extracted Folder"))
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to find an app to open this folder", Toast.LENGTH_SHORT).show()
        }
    }
}
@Composable
fun ExtractionFailedScreen(
    appName: String,
    reason: String,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(24.dp),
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
// 9b. EXTRACTED FILES — Real Data Variant with Dynamic Real-Time Calculations
// ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtractedFilesScreenReal(
    files: List<Pair<ExtractedFileUi, Uri>>,
    onBack: () -> Unit,
    onShare: (Uri) -> Unit,
    onInstall: (Uri, String) -> Unit,
    onDelete: (Uri) -> Unit
) {
    var fileToDelete by remember { mutableStateOf<Pair<ExtractedFileUi, Uri>?>(null) }
    var selectedFileForSheet by remember { mutableStateOf<Pair<ExtractedFileUi, Uri>?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                title = { Text("Extracted Files (${files.size})", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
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
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                // ── 100% Real Dynamic Storage Header ──
                StorageHeaderSection(extractedFiles = files)
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                // ── Swipeable List ──
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = WindowInsets.navigationBars.asPaddingValues()
                ) {
                    items(files, key = { it.second.toString() }) { (file, uri) ->
                        SwipeableExtractedFileRow(
                            file = file,
                            onClick = { selectedFileForSheet = file to uri },
                            onDelete = { fileToDelete = file to uri }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }

    // ── Bottom Sheet Details ──
    if (selectedFileForSheet != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedFileForSheet = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            val (file, uri) = selectedFileForSheet!!
            val context = LocalContext.current // Add this to launch the intent

            ExtractedFileDetailsSheet(
                file = file,
                uri = uri,
                onShare = { onShare(uri); selectedFileForSheet = null },
                onInstall = { onInstall(uri, file.fileName); selectedFileForSheet = null },
                onDelete = { fileToDelete = file to uri; selectedFileForSheet = null },
                onUninstall = { /* Trigger App Uninstall */ },
                // ADD THE PLAY STORE ACTION:
                onOpenPlayStore = {
                    try {
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse("market://details?id=${file.packageName}")).apply {
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        val webIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${file.packageName}")).apply {
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(webIntent)
                    }
                    selectedFileForSheet = null
                }
            )
        }
    }

    // ── Delete Confirmation Dialog ──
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

// ────────────────────────────────────────────────────────────────
// Sub-components for Extracted Files with Dynamic Real Data
// ────────────────────────────────────────────────────────────────

@Composable
private fun StorageHeaderSection(extractedFiles: List<Pair<ExtractedFileUi, Uri>>) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }

    // Real device storage calculations using StatFs
    val storageStats = remember(extractedFiles) {
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes
            val available = stat.availableBytes
            val used = total - available

            // FIX: Parse the sizeLabel string ("12.5 MB") back into raw bytes safely
            val backupBytes = extractedFiles.sumOf { parseSizeLabelToBytes(it.first.sizeLabel) }
            Triple(total, used, backupBytes)
        } catch (e: Exception) {
            Triple(1L, 0L, 0L)
        }
    }

    val totalBytes = storageStats.first
    val usedBytes = storageStats.second
    val backupBytes = storageStats.third

    // Formatter.formatFileSize uses base-1000 so 256GB displays cleanly as 256 GB
    val totalSpaceStr = Formatter.formatFileSize(context, totalBytes)
    val backupSpaceStr = Formatter.formatFileSize(context, backupBytes)

    val usedRatio = (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
    val backupRatio = (backupBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0.001f, 1f)
    val percentStr = String.format(java.util.Locale.US, "%.2f %%", (backupBytes.toDouble() / totalBytes.toDouble()) * 100)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("Space taken by Backups:", color = Color(0xFF3B82F6), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Spacer(Modifier.height(10.dp))

        // Dynamic multi-color progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.DarkGray.copy(alpha = 0.5f))
        ) {
            // Real device used space percentage
            Box(modifier = Modifier.fillMaxWidth(usedRatio).fillMaxHeight().background(Color(0xFF283593)))
            // Real backup space percentage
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

// FIX: Helper function to parse "18.5 MB" back into raw bytes for calculation
private fun parseSizeLabelToBytes(sizeLabel: String): Long {
    try {
        val parts = sizeLabel.trim().split(" ")
        if (parts.size != 2) return 0L
        val value = parts[0].toDoubleOrNull() ?: return 0L
        return when (parts[1].uppercase(java.util.Locale.US)) {
            "KB" -> (value * 1024L).toLong()
            "MB" -> (value * 1024L * 1024L).toLong()
            "GB" -> (value * 1024L * 1024L * 1024L).toLong()
            else -> value.toLong() // Bytes
        }
    } catch (e: Exception) {
        return 0L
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableExtractedFileRow(
    file: ExtractedFileUi,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) {
                onDelete()
            }
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val color by animateColorAsState(
                targetValue = if (direction != SwipeToDismissBoxValue.Settled) Color(0xFFE53935) else MaterialTheme.colorScheme.surfaceVariant,
                label = "delete_bg"
            )
            val iconScale by animateFloatAsState(
                targetValue = if (direction != SwipeToDismissBoxValue.Settled) 1.2f else 0.8f,
                label = "delete_scale"
            )

            Box(
                modifier = Modifier.fillMaxSize().background(color).padding(horizontal = 24.dp),
                contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color.White, modifier = Modifier.scale(iconScale))
            }
        },
        content = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconImage(
                    packageName = file.packageName,
                    fallbackLetter = file.iconLetter,
                    fallbackColor = file.iconBg1,
                    size = 48.dp
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(file.fileName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text("${file.sizeLabel} • ${file.dateLabel}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Filled.MoreVert, contentDescription = "Options", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun ExtractedFileDetailsSheet(
    file: ExtractedFileUi,
    uri: Uri,
    onShare: () -> Unit,
    onInstall: () -> Unit,
    onDelete: () -> Unit,
    onUninstall: () -> Unit,
    onOpenPlayStore: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        // Sheet Header (This restores the Icon and Title)
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconImage(
                packageName = file.packageName,
                fallbackLetter = file.iconLetter,
                fallbackColor = file.iconBg1,
                size = 56.dp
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

        // Real Details List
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

        // Scrollable Action Buttons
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

            // CONDITIONALLY SHOW PLAY STORE BUTTON
            if (file.isPlayStore) {
                SheetActionButton(Icons.Filled.Shop, "Play Store", onOpenPlayStore)
            }

            SheetActionButton(Icons.Filled.Delete, "Delete", onDelete)
           // SheetActionButton(Icons.Filled.Close, "Uninstall", onUninstall)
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