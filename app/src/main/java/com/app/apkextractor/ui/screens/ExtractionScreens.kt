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
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import com.app.apkextractor.data.ExtractedFileUi
import com.app.apkextractor.data.ExtractionUiState
import com.app.apkextractor.data.InstalledAppUi
import com.app.apkextractor.ui.components.ApkAlertDialog
import com.app.apkextractor.ui.components.AppIconBadge
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.theme.ApkColors
import com.app.apkextractor.ui.theme.ApkExtractorTheme
import com.app.apkextractor.ui.theme.scaledDp
import com.app.apkextractor.ui.theme.scaledSp
// ────────────────────────────────────────────────────────────────
// BATCH EXTRACTION PROGRESS SCREEN (Matches Screenshot)
// ────────────────────────────────────────────────────────────────

@Composable
fun BatchExtractionProgressScreen(
    state: ExtractionUiState.BatchInProgress,
    onCancel: () -> Unit
) {
    var showCancelDialog by remember { mutableStateOf(false) }

    BackHandler {
        showCancelDialog = true
    }

    if (showCancelDialog) {
        ApkAlertDialog(
            icon = Icons.Filled.Warning,
            iconTint = ApkColors.Warning,
            title = "Stop Batch Extraction?",
            message = "Remaining apps in queue will not be extracted. Already extracted APKs will be saved.",
            confirmLabel = "Stop",
            onConfirm = {
                showCancelDialog = false
                onCancel()
            },
            onDismiss = { showCancelDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 24.scaledDp, vertical = 16.scaledDp)
    ) {
        // ── Top Header ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { showCancelDialog = true }) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cancel",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.width(12.scaledDp))
            Text(
                text = "Batch Extracting",
                fontWeight = FontWeight.Bold,
                fontSize = 19.scaledSp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(Modifier.height(56.scaledDp))

        // ── Overlapping App Icons Deck ──
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            OverlappingAppIconsDeck(
                apps = state.apps,
                currentActiveIndex = state.currentAppIndex
            )
        }

        Spacer(Modifier.height(36.scaledDp))

        // ── Titles ──
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Batch Extracting...",
                fontWeight = FontWeight.Bold,
                fontSize = 20.scaledSp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.scaledDp))
            Text(
                text = state.currentAppName,
                fontSize = 14.scaledSp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(48.scaledDp))

        // ── Progress Bar 1: Current App ──
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { state.currentAppProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.scaledDp)
                    .clip(RoundedCornerShape(4.scaledDp)),
                color = Color(0xFF2F6BFF),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(8.scaledDp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${state.currentAppProgress}%",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.scaledSp,
                    color = Color(0xFF2F6BFF)
                )
                Text(
                    text = "App ${state.currentAppIndex + 1} of ${state.totalCount}",
                    fontSize = 12.scaledSp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(28.scaledDp))

        // ── Progress Bar 2: Overall Progress ──
        Column(modifier = Modifier.fillMaxWidth()) {
            val overallFraction = (state.completedCount.toFloat() / state.totalCount.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { overallFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.scaledDp)
                    .clip(RoundedCornerShape(3.scaledDp)),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(8.scaledDp))
            Text(
                text = "Overall: ${state.completedCount} of ${state.totalCount} complete",
                fontSize = 12.scaledSp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.End)
            )
        }

        Spacer(Modifier.weight(1f))
    }
}

/**
 * Renders an overlapping squircle row of app icons matching the screenshot.
 */
@Composable
private fun OverlappingAppIconsDeck(
    apps: List<InstalledAppUi>,
    currentActiveIndex: Int
) {
    // Show up to 5 icons in the preview deck
    val displayApps = remember(apps) { apps.take(5) }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.scaledDp))
            .background(Color(0xFF1E1E1E))
            .padding(8.scaledDp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy((-8).scaledDp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            displayApps.forEachIndexed { index, app ->
                val isCurrent = index == currentActiveIndex
                val borderModifier = if (isCurrent) {
                    Modifier.border(2.scaledDp, Color(0xFF2F6BFF), RoundedCornerShape(14.scaledDp))
                } else Modifier

                Box(modifier = borderModifier) {
                    AppIconImage(
                        packageName = app.packageName,
                        fallbackLetter = app.iconLetter,
                        fallbackColor = app.iconBg1,
                        size = 54.scaledDp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.scaledDp))
                    )
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────
// BATCH EXTRACTION COMPLETE SCREEN
// ────────────────────────────────────────────────────────────────

@Composable
fun BatchExtractionCompleteScreen(
    state: ExtractionUiState.BatchComplete,
    onOpenFolder: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(24.scaledDp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.scaledDp))

        Box(
            modifier = Modifier
                .size(84.scaledDp)
                .clip(CircleShape)
                .background(ApkColors.Success.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = ApkColors.Success,
                modifier = Modifier.size(40.scaledDp)
            )
        }

        Spacer(Modifier.height(24.scaledDp))

        Text(
            text = "Batch Extraction\nCompleted!",
            fontWeight = FontWeight.Bold,
            fontSize = 22.scaledSp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(12.scaledDp))

        Text(
            text = "Successfully extracted ${state.successCount} of ${state.totalCount} apps.",
            fontSize = 14.scaledSp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (state.failedCount > 0) {
            Spacer(Modifier.height(8.scaledDp))
            Text(
                text = "${state.failedCount} app(s) failed: ${state.failedApps.joinToString(", ")}",
                fontSize = 12.scaledSp,
                color = ApkColors.Danger,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(32.scaledDp))

        // Saved Path preview
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.scaledDp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 14.scaledDp, vertical = 12.scaledDp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Folder,
                contentDescription = null,
                tint = ApkColors.Warning,
                modifier = Modifier.size(22.scaledDp)
            )
            Spacer(Modifier.width(10.scaledDp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Saved to directory:",
                    fontSize = 11.scaledSp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    state.savedPath,
                    fontSize = 12.scaledSp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onOpenFolder,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.scaledDp),
            shape = RoundedCornerShape(16.scaledDp),
            colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
        ) {
            Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(18.scaledDp))
            Spacer(Modifier.width(8.scaledDp))
            Text("View Extracted Files", fontWeight = FontWeight.SemiBold, fontSize = 15.scaledSp)
        }

        Spacer(Modifier.height(12.scaledDp))

        TextButton(onClick = onDone) {
            Text("Done", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.scaledSp)
        }
        Spacer(Modifier.height(10.scaledDp))
    }
}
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
                onCancel()
            },
            onDismiss = { showCancelDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(24.scaledDp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { showCancelDialog = true }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Extracting APK", fontWeight = FontWeight.Bold, fontSize = 17.scaledSp, color = MaterialTheme.colorScheme.onSurface)
        }

        Spacer(Modifier.weight(1f))

        // Show the real app icon during progress
        if (packageName != null) {
            AppIconImage(
                packageName = packageName,
                fallbackLetter = appName.take(1),
                fallbackColor = iconBg,
                size = 72.scaledDp
            )
        } else {
            AppIconBadge(appName.take(1), iconBg, size = 72.scaledDp)
        }

        Spacer(Modifier.height(16.scaledDp))
        Text(appName, fontWeight = FontWeight.Bold, fontSize = 18.scaledSp, color = MaterialTheme.colorScheme.onSurface)
        Text(versionName, fontSize = 12.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.height(36.scaledDp))

        Box(modifier = Modifier.size(150.scaledDp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { progressPercent / 100f },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 10.scaledDp,
                color = ApkColors.AccentBlue,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Text("$progressPercent%", fontSize = 28.scaledSp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }

        Spacer(Modifier.height(24.scaledDp))
        Text("Extracting...", fontWeight = FontWeight.SemiBold, fontSize = 14.scaledSp, color = MaterialTheme.colorScheme.onSurface)
        Text("Please wait while we extract the APK file.", fontSize = 12.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.weight(1f))

        OutlinedButton(
            onClick = { showCancelDialog = true },
            modifier = Modifier.fillMaxWidth().height(50.scaledDp),
            shape = RoundedCornerShape(16.scaledDp)
        ) { Text("Cancel") }
        Spacer(Modifier.height(16.scaledDp))
    }
}

// ────────────────────────────────────────────────────────────────
// 8. SUCCESS SCREEN
// ────────────────────────────────────────────────────────────────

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
    folderUri: String? = null,
    onOpenFolder: () -> Unit = {},
    onShare: () -> Unit = {},
    onDone: () -> Unit = {},
    packageName: String? = null
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(24.scaledDp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.scaledDp))
        Box(
            modifier = Modifier
                .size(84.scaledDp)
                .clip(CircleShape)
                .background(ApkColors.Success.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = ApkColors.Success,
                modifier = Modifier.size(40.scaledDp)
            )
        }

        Spacer(Modifier.height(24.scaledDp))
        Text(
            "APK Extracted\nSuccessfully!",
            fontWeight = FontWeight.Bold,
            fontSize = 20.scaledSp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(28.scaledDp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.scaledDp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.scaledDp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconImage(
                packageName = extractedFile.packageName,
                fallbackLetter = extractedFile.iconLetter,
                fallbackColor = extractedFile.iconBg1,
                size = 48.scaledDp
            )
            Spacer(Modifier.width(12.scaledDp))
            Column {
                Text(
                    extractedFile.appName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.scaledSp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    extractedFile.sizeLabel,
                    fontSize = 12.scaledSp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.scaledDp))

        // ── Saved to Row with View Icon Button ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.scaledDp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 14.scaledDp, vertical = 10.scaledDp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Folder,
                contentDescription = null,
                tint = ApkColors.Warning,
                modifier = Modifier.size(20.scaledDp)
            )
            Spacer(Modifier.width(10.scaledDp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Saved to:",
                    fontSize = 11.scaledSp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    savedPath,
                    fontSize = 12.scaledSp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { openFolderInFileManager(context, folderUri ?: savedPath) },
                modifier = Modifier.size(36.scaledDp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = "View in File Manager",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.scaledDp)
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onOpenFolder,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.scaledDp),
            shape = RoundedCornerShape(16.scaledDp),
            colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
        ) {
            Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(18.scaledDp))
            Spacer(Modifier.width(8.scaledDp))
            Text("Extracted Files", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(10.scaledDp))

        OutlinedButton(
            onClick = onShare,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.scaledDp),
            shape = RoundedCornerShape(16.scaledDp)
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.scaledDp))
            Spacer(Modifier.width(8.scaledDp))
            Text("Share APK")
        }

        Spacer(Modifier.height(14.scaledDp))
        TextButton(onClick = onDone) {
            Text("Done", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.scaledDp))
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

        val folderIntent = if (rawUri.scheme == "content") {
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
    onRetry: () -> Unit = {},
    onCancel: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(24.scaledDp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(84.scaledDp).clip(CircleShape).background(ApkColors.Danger.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = ApkColors.Danger, modifier = Modifier.size(40.scaledDp)) }

        Spacer(Modifier.height(24.scaledDp))
        Text("Extraction Failed", fontWeight = FontWeight.Bold, fontSize = 19.scaledSp, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.scaledDp))
        Text("Couldn't extract $appName.", fontSize = 13.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(reason, fontSize = 12.scaledSp, color = ApkColors.Danger, textAlign = androidx.compose.ui.text.style.TextAlign.Center)

        Spacer(Modifier.height(28.scaledDp))

        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth().height(52.scaledDp),
            shape = RoundedCornerShape(16.scaledDp),
            colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
        ) { Text("Try Again", fontWeight = FontWeight.SemiBold) }

        Spacer(Modifier.height(10.scaledDp))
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.scaledDp, vertical = 10.scaledDp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconBadge(file.iconLetter, file.iconBg1, file.iconBg2)
        Spacer(Modifier.width(14.scaledDp))
        Column(modifier = Modifier.weight(1f)) {
            Text(file.fileName, fontWeight = FontWeight.SemiBold, fontSize = 13.scaledSp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text("${file.sizeLabel} • ${file.dateLabel}", fontSize = 11.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

// ============================================================================
// DUMMY DATA & PREVIEWS (EASY TO REMOVE IN THE FUTURE)
// Everything below this line can be deleted without breaking the screens.
// ============================================================================

private val PreviewDummySuccessFile = ExtractedFileUi(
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
)

// ── 1. Progress Screen Previews ───────────────────────────────
@Preview(name = "1. Progress - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewExtractionProgressPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractionProgressScreen(
            appName = "Spotify",
            versionName = "v8.9.74",
            progressPercent = 64,
            iconBg = Color(0xFF1DB954),
            packageName = "com.spotify.music",
            onCancel = {}
        )
    }
}

@Preview(name = "2. Progress - Tablet", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewExtractionProgressTablet() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractionProgressScreen(
            appName = "Spotify",
            versionName = "v8.9.74",
            progressPercent = 64,
            iconBg = Color(0xFF1DB954),
            packageName = "com.spotify.music",
            onCancel = {}
        )
    }
}

// ── 2. Success Screen Previews ────────────────────────────────
@Preview(name = "3. Success - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewExtractionSuccessPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractionSuccessScreen(
            extractedFile = PreviewDummySuccessFile,
            savedPath = "/storage/emulated/0/Download/ApkExtractor",
            onOpenFolder = {},
            onShare = {},
            onDone = {}
        )
    }
}

@Preview(name = "4. Success - Tablet", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewExtractionSuccessTablet() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractionSuccessScreen(
            extractedFile = PreviewDummySuccessFile,
            savedPath = "/storage/emulated/0/Download/ApkExtractor",
            onOpenFolder = {},
            onShare = {},
            onDone = {}
        )
    }
}

@Preview(name = "5. Success - Android TV", device = Devices.TV_1080p, showBackground = true)
@Composable
private fun PreviewExtractionSuccessTv() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractionSuccessScreen(
            extractedFile = PreviewDummySuccessFile,
            savedPath = "/storage/emulated/0/Download/ApkExtractor",
            onOpenFolder = {},
            onShare = {},
            onDone = {}
        )
    }
}

// ── 3. Failed Screen Preview ──────────────────────────────────
@Preview(name = "6. Failed - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewExtractionFailedPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        ExtractionFailedScreen(
            appName = "Telegram",
            reason = "Permission denied or insufficient storage space.",
            onRetry = {},
            onCancel = {}
        )
    }
}
// ── Batch Progress Screen Previews ─────────────────────────────
@Preview(name = "Batch Progress - Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewBatchExtractionProgressDark() {
    val sampleApps = listOf(
        InstalledAppUi("com.whatsapp", "WhatsApp", "v2.24", "40MB", 4000L, false, false, false, Color(0xFF25D366), null, "W"),
        InstalledAppUi("com.aadhaar", "Aadhaar", "v1.0", "12MB", 1200L, false, false, false, Color(0xFFF59E0B), null, "A"),
        InstalledAppUi("com.fit", "Google Fit", "v2.1", "25MB", 2500L, false, false, false, Color(0xFF10B981), null, "F"),
        InstalledAppUi("com.android", "Android System", "v14", "50MB", 5000L, true, false, false, Color(0xFF3B82F6), null, "A")
    )
    ApkExtractorTheme(darkTheme = true) {
        BatchExtractionProgressScreen(
            state = ExtractionUiState.BatchInProgress(
                apps = sampleApps,
                currentAppIndex = 1,
                totalCount = 5,
                currentAppName = "Aadhaar",
                currentPackageName = "com.aadhaar",
                currentAppProgress = 80,
                completedCount = 1
            ),
            onCancel = {}
        )
    }
}

@Preview(name = "Batch Complete - Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewBatchExtractionCompleteDark() {
    ApkExtractorTheme(darkTheme = true) {
        BatchExtractionCompleteScreen(
            state = ExtractionUiState.BatchComplete(
                totalCount = 5,
                successCount = 5,
                failedCount = 0,
                savedPath = "/storage/emulated/0/Download/ApkExtractor"
            ),
            onOpenFolder = {},
            onDone = {}
        )
    }
}