/*
 * Project     : APK Extractor
 * File        : ApkExtractorApp.kt
 * Module      : com.app.apkextractor
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor

import android.app.Application
import com.app.apkextractor.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class ApkExtractorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@ApkExtractorApp)
            modules(appModule)
        }
    }
}
