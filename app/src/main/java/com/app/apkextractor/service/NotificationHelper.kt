package com.app.apkextractor.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.app.apkextractor.MainActivity
import com.app.apkextractor.R

object NotificationHelper {

    const val CHANNEL_UPDATES_ID = "channel_app_updates"
    const val CHANNEL_TASKS_ID = "channel_extraction_tasks"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val updateChannel = NotificationChannel(
                CHANNEL_UPDATES_ID,
                "App Updates & Installs",
                NotificationManager.IMPORTANCE_HIGH // HIGH ensures heads-up banner shows
            ).apply {
                description = "Reminders to back up freshly updated or installed apps."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 250, 250)
            }

            val tasksChannel = NotificationChannel(
                CHANNEL_TASKS_ID,
                "Extraction Tasks",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows real-time progress while extracting APKs."
            }

            manager.createNotificationChannel(updateChannel)
            manager.createNotificationChannel(tasksChannel)
        }
    }

    fun showAppUpdateNotification(
        context: Context,
        appName: String,
        packageName: String,
        isUpdate: Boolean,
        enableVibration: Boolean = true
    ) {
        // Ensure channels exist even if MainActivity hasn't opened yet
        createNotificationChannels(context)

        val title = if (isUpdate) "App Updated: $appName" else "New App Installed: $appName"
        val message = if (isUpdate) {
            "An update was detected for $appName. Tap to back up the latest APK."
        } else {
            "$appName was installed. Tap to create an offline APK backup."
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("target_package", packageName)
        }

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)

        val pendingTapIntent = PendingIntent.getActivity(context, packageName.hashCode(), tapIntent, flags)

        val builder = NotificationCompat.Builder(context, CHANNEL_UPDATES_ID)
            .setSmallIcon(R.drawable.app_ic)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingTapIntent)

        if (enableVibration) {
            builder.setVibrate(longArrayOf(0, 250, 250, 250))
        }

        try {
            NotificationManagerCompat.from(context).notify(packageName.hashCode(), builder.build())
        } catch (e: SecurityException) {
            android.util.Log.e("NotificationHelper", "POST_NOTIFICATIONS permission not granted", e)
        }
    }
}