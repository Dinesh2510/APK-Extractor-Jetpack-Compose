package com.app.apkextractor

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.core.content.ContextCompat
import com.app.apkextractor.data.receiver.AppInstallReceiver
import com.app.apkextractor.di.appModule
import com.app.apkextractor.service.NotificationHelper
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class ApkExtractorApp : Application() {

    private val appInstallReceiver = AppInstallReceiver()

    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidLogger()
            androidContext(this@ApkExtractorApp)
            modules(appModule)
        }

        // Initialize channels early
        NotificationHelper.createNotificationChannels(this)

        // Register runtime receiver for package changes while process is active
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.RECEIVER_EXPORTED
        } else {
            0
        }

        ContextCompat.registerReceiver(
            this,
            appInstallReceiver,
            filter,
            flags
        )
    }
}