/*
 * Project     : APK Extractor
 * File        : MainActivity.kt
 * Module      : com.app.apkextractor
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.app.apkextractor.data.InstallStateHolder
import com.app.apkextractor.data.local.ThemeMode
import com.app.apkextractor.nav.AppNavGraph
import com.app.apkextractor.service.NotificationHelper
import com.app.apkextractor.ui.screens.InstallProgressDialog
import com.app.apkextractor.ui.theme.ApkExtractorTheme
import com.app.apkextractor.viewmodel.ApkExtractorViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    // Inject viewModel at class level so lifecycle intents can access it
    private val apkViewModel: ApkExtractorViewModel by viewModel()

    // FIX: Registered as class-level property before onCreate executes
    private val notificationPermissionLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* isGranted callback */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize notification channels on app startup
        NotificationHelper.createNotificationChannels(this)

        // 2. Request Android 13+ Notification Permission if not yet granted
        checkAndRequestNotificationPermission()

        // 3. Check if app was opened via file manager ("Open with")
        handleIncomingFileIntent(intent)

        setContent {
            MainApp(activity = this, viewModel = apkViewModel)
        }
    }

    private fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(permission)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingFileIntent(intent)
    }

    private fun handleIncomingFileIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val fileUri: Uri? = intent.data
            if (fileUri != null) {
                val fileName = queryFileName(fileUri) ?: "package.apks"
                apkViewModel.installApk(fileUri, fileName)
            }
        }
    }

    private fun queryFileName(uri: Uri): String? {
        if (uri.scheme == "content") {
            try {
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        return cursor.getString(nameIndex)
                    }
                }
            } catch (_: Exception) {}
        }
        return uri.lastPathSegment
    }
}

@Composable
private fun MainApp(
    activity: ComponentActivity,
    viewModel: ApkExtractorViewModel
) {
    val context = LocalContext.current
    val installState by InstallStateHolder.state.collectAsState()

    val themeMode by viewModel.themeMode.collectAsState()
    val systemIsDark = isSystemInDarkTheme()
    val isDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemIsDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let {
            context.contentResolver.takePersistableUriPermission(
                it,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            viewModel.setExtractionFolder(it)
        }
    }

    ApkExtractorTheme(darkTheme = isDarkTheme) {
        val rootBgColor = MaterialTheme.colorScheme.background

        DisposableEffect(isDarkTheme, rootBgColor) {
            val statusBarStyle = if (isDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            }

            val navigationBarStyle = if (isDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            }

            activity.enableEdgeToEdge(
                statusBarStyle = statusBarStyle,
                navigationBarStyle = navigationBarStyle
            )

            activity.window.decorView.setBackgroundColor(rootBgColor.toArgb())

            onDispose { }
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            AppNavGraph(
                viewModel = viewModel,
                onPickFolder = { folderPickerLauncher.launch(null) }
            )
        }
    }

    InstallProgressDialog(
        state = installState,
        onDismiss = { InstallStateHolder.reset() }
    )
}