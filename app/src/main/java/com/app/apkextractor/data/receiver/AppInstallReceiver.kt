package com.app.apkextractor.data.receiver

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.app.apkextractor.data.local.AppPreferences
import com.app.apkextractor.service.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return

        val action = intent.action ?: return
        val packageName = intent.data?.schemeSpecificPart ?: return

        // Skip self
        if (packageName == context.packageName) return

        Log.d("AppInstallReceiver", "Broadcast matched: $action for $packageName")

        val isReplacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
        val isUpdate = action == Intent.ACTION_PACKAGE_REPLACED || (action == Intent.ACTION_PACKAGE_ADDED && isReplacing)

        if (!isUpdate) return

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Check Android 13+ runtime permission
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!hasPermission) {
                        Log.w("AppInstallReceiver", "POST_NOTIFICATIONS permission not granted.")
                        return@launch
                    }
                }

                val preferences = AppPreferences(context)
                val notificationsEnabled = preferences.notificationsEnabled.first()
                val updatesEnabled = preferences.notifyAppUpdates.first()
                val vibrationEnabled = preferences.notifyVibration.first()

                if (notificationsEnabled && updatesEnabled) {
                    val pm = context.packageManager
                    val appName = try {
                        val appInfo = pm.getApplicationInfo(packageName, 0)
                        pm.getApplicationLabel(appInfo).toString()
                    } catch (_: PackageManager.NameNotFoundException) {
                        packageName
                    }

                    NotificationHelper.showAppUpdateNotification(
                        context = context,
                        appName = appName,
                        packageName = packageName,
                        isUpdate = true,
                        enableVibration = vibrationEnabled
                    )
                }
            } catch (e: Exception) {
                Log.e("AppInstallReceiver", "Failed to post notification", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}