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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
            MainApp()
        }
    }
}

@Composable
private fun MainApp() {
    val viewModel: ApkExtractorViewModel = koinViewModel()
    val context = LocalContext.current
    val installState by InstallStateHolder.state.collectAsState()
    // Real, persisted theme mode — this is what was missing before: the
    // Settings toggle wrote nowhere meaningful, so it visually "did nothing".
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
        AppNavGraph(
            viewModel = viewModel,
            onPickFolder = { folderPickerLauncher.launch(null) }
        )
    }
    InstallProgressDialog(
        state = installState,
        onDismiss = { InstallStateHolder.reset() }
    )
}
