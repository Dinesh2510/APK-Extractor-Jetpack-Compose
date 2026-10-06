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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.apkextractor.data.InstalledAppUi
import com.app.apkextractor.ui.components.ApkAlertDialog
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.theme.ApkColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailsScreen(
    app: InstalledAppUi,
    onBack: () -> Unit,
    onExtract: () -> Unit,
    onShare: () -> Unit,
    onOpenApp: () -> Unit,
    onToggleFavorite: () -> Unit,
    onUninstall: () -> Unit
) {
    val context = LocalContext.current
    val pm = context.packageManager

    var isFavorite by remember(app.packageName) { mutableStateOf(app.isFavorite) }
    var showUninstallDialog by remember { mutableStateOf(false) }

    val packageInfo = remember(app.packageName) {
        try {
            pm.getPackageInfo(app.packageName, 0)
        } catch (e: Exception) { null }
    }
    val appInfo = packageInfo?.applicationInfo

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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BottomActionButton(
                    icon = Icons.Filled.Save,
                    label = "Extract",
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
                }

                // FIX: Heart Favorite Icon visible in both Light and Dark mode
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

            Spacer(Modifier.height(24.dp))

            // ── Details Box ──
            val df = SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.getDefault())

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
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
                    // FIX: Use standard intent which guarantees the system prompt appears
                    triggerSystemUninstall(context, app.packageName)
                    onUninstall() // Trigger local callback to pop backstack
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to uninstall: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showUninstallDialog = false }
        )
    }
}

// FIX: Universal system uninstall intent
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
            // FIX: Increased border opacity to ensure visibility in Light Mode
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
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}