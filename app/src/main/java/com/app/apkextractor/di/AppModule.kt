/*
 * Project     : APK Extractor
 * File        : AppModule.kt
 * Module      : com.app.apkextractor.di
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.di

import com.app.apkextractor.viewmodel.ApkExtractorViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    viewModel { ApkExtractorViewModel(get()) }
}
