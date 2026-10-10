/*
 * Project     : APK Extractor
 * File        : MainActivity.kt
 * Module      : com.app.apkextractor
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.app.apkextractor.data.InstallStateHolder
import com.app.apkextractor.data.local.ThemeMode
import com.app.apkextractor.nav.AppNavGraph
import com.app.apkextractor.ui.screens.InstallProgressDialog
import com.app.apkextractor.ui.theme.ApkExtractorTheme
import com.app.apkextractor.viewmodel.ApkExtractorViewModel
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MainApp(activity = this)
        }
    }
}

@Composable
private fun MainApp(activity: ComponentActivity) {
    val viewModel: ApkExtractorViewModel = koinViewModel()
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

        // Fix 1: Ensure the native Window/DecorView uses the exact Compose background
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

            // Eliminates white flash during activity transitions & keyboard popups
            activity.window.decorView.setBackgroundColor(rootBgColor.toArgb())

            onDispose { }
        }

        // Fix 2: Root Surface ensures the base behind NavHost transitions matches the theme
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