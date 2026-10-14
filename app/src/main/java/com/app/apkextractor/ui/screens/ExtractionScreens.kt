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
import java.util.Locale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
