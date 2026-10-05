/*
 * Project     : APK Extractor
 * File        : ApkRepository.kt
 * Module      : com.app.apkextractor.data
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.StatFs
import androidx.documentfile.provider.DocumentFile
import com.app.apkextractor.data.local.AppDatabase
import com.app.apkextractor.data.local.AppPreferences
import com.app.apkextractor.data.local.ExtractionHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Single source of truth for everything app-list / extraction related.
 * All persistence goes through AppPreferences (DataStore — settings/flags)
 * or AppDatabase (Room — favorites/history). No SharedPreferences anywhere.
 */
class ApkRepository(
    private val context: Context,
    private val preferences: AppPreferences,
    private val database: AppDatabase
) {

    // ── Installed apps ──────────────────────────────────────────────
    fun getInstalledApps(includeSystemApps: Boolean, favoritePackages: Set<String>): List<InstalledAppUi> {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        return apps
            .filter { includeSystemApps || (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .mapNotNull { appInfo -> toUiModel(pm, appInfo, favoritePackages) }
            .sortedBy { it.appName.lowercase() }
    }

    private fun toUiModel(
        pm: PackageManager,
        appInfo: ApplicationInfo,
        favoritePackages: Set<String>
    ): InstalledAppUi? = try {
        val file = File(appInfo.sourceDir)
        val versionName = pm.getPackageInfo(appInfo.packageName, 0).versionName ?: "—"
        val badgeColors = badgeColorFor(appInfo.packageName)

        InstalledAppUi(
            packageName = appInfo.packageName,
            appName = pm.getApplicationLabel(appInfo).toString(),
            versionName = "v$versionName",
            sizeLabel = formatSize(file.length()),
            sizeBytes = file.length(),
            isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            isFavorite = appInfo.packageName in favoritePackages,
            iconBg1 = badgeColors.first,
            iconBg2 = badgeColors.second,
            iconLetter = pm.getApplicationLabel(appInfo).toString().take(1).uppercase()
        )
    } catch (e: Exception) {
        null
    }

    // ── Favorites (Room) ─────────────────────────────────────────
    val favoritePackageNames = database.favoriteDao().getAllFavoritePackageNames()

    suspend fun toggleFavorite(packageName: String) = withContext(Dispatchers.IO) {
        database.favoriteDao().toggle(packageName)
    }

    // ── Settings (DataStore) ──────────────────────────────────────
    val themeMode = preferences.themeMode
    suspend fun setThemeMode(mode: com.app.apkextractor.data.local.ThemeMode) = preferences.setThemeMode(mode)

    val showSystemApps = preferences.showSystemApps
    suspend fun setShowSystemApps(show: Boolean) = preferences.setShowSystemApps(show)

    val sortOption = preferences.sortOption
    suspend fun setSortOption(option: SortOption) = preferences.setSortOption(option)

    val onboardingSeen = preferences.onboardingSeen
    suspend fun setOnboardingSeen() = preferences.setOnboardingSeen()

    val permissionHandled = preferences.permissionHandled
    suspend fun setPermissionHandled() = preferences.setPermissionHandled()

    val extractionFolderUriFlow = preferences.extractionFolderUri
    suspend fun setExtractionFolder(uri: Uri) = preferences.setExtractionFolderUri(uri.toString())

    /** Resolves a stored folder URI string into a human-readable display name via SAF. */
    fun extractionFolderDisplayName(uriString: String?): String {
        if (uriString == null) return "Not set — tap to choose"
        val uri = Uri.parse(uriString)
        return DocumentFile.fromTreeUri(context, uri)?.name?.let { "/$it" } ?: uriString
    }

    // ── Extraction (SAF — scoped storage safe) ──────────────────────
    suspend fun extractApk(
        app: InstalledAppUi,
        sourceApkPath: String,
        destinationTreeUri: Uri,
        onProgress: (Int) -> Unit = {}
    ): Result<ExtractedFileUi> = withContext(Dispatchers.IO) {
        try {
            val destTree = DocumentFile.fromTreeUri(context, destinationTreeUri)
                ?: return@withContext Result.failure(Exception("Could not access destination folder"))

            val safeName = app.appName.replace(Regex("[^a-zA-Z0-9]"), "_")
            val fileName = "${safeName}_${app.versionName.removePrefix("v")}.apk"

            destTree.findFile(fileName)?.delete()
            val newFile = destTree.createFile("application/vnd.android.package-archive", fileName)
                ?: return@withContext Result.failure(Exception("Could not create file"))

            val sourceFile = File(sourceApkPath)
            val totalBytes = sourceFile.length()
            var copiedBytes = 0L

            context.contentResolver.openOutputStream(newFile.uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        out.write(buffer, 0, read)
                        copiedBytes += read
                        val percent = ((copiedBytes * 100) / totalBytes.coerceAtLeast(1)).toInt()
                        onProgress(percent.coerceIn(0, 100))
                    }
                }
            } ?: return@withContext Result.failure(Exception("Could not open output stream"))

            val extracted = ExtractedFileUi(
                fileName = fileName,
                appName = app.appName,
                sizeLabel = formatSize(totalBytes),
                dateLabel = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date()),
                iconBg1 = app.iconBg1,
                iconBg2 = app.iconBg2,
                iconLetter = app.iconLetter
            )

            database.extractionHistoryDao().insert(
                ExtractionHistoryEntity(
                    fileName = extracted.fileName,
                    appName = extracted.appName,
                    sizeLabel = extracted.sizeLabel,
                    dateLabel = extracted.dateLabel
                )
            )
            database.extractionHistoryDao().trimToLimit()

            Result.success(extracted)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Extracted files listing (reads back from the chosen SAF folder) ──
    fun listExtractedFiles(destinationTreeUri: Uri?): List<Pair<ExtractedFileUi, Uri>> {
        if (destinationTreeUri == null) return emptyList()
        val tree = DocumentFile.fromTreeUri(context, destinationTreeUri) ?: return emptyList()
        return tree.listFiles()
            .filter { it.name?.endsWith(".apk") == true }
            .mapNotNull { doc ->
                val name = doc.name ?: return@mapNotNull null
                val appName = name.substringBeforeLast("_").replace("_", " ")
                val colors = badgeColorFor(appName)
                ExtractedFileUi(
                    fileName = name,
                    appName = appName,
                    sizeLabel = formatSize(doc.length()),
                    dateLabel = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(doc.lastModified())),
                    iconBg1 = colors.first,
                    iconBg2 = colors.second,
                    iconLetter = appName.take(1).uppercase()
                ) to doc.uri
            }
            .sortedByDescending { (_, uri) -> DocumentFile.fromSingleUri(context, uri)?.lastModified() ?: 0 }
    }

    fun deleteExtractedFile(fileUri: Uri): Boolean {
        return DocumentFile.fromSingleUri(context, fileUri)?.delete() ?: false
    }

    // ── History (Room) ────────────────────────────────────────────
    val extractionHistory = database.extractionHistoryDao().getHistory()
    suspend fun clearHistory() = withContext(Dispatchers.IO) { database.extractionHistoryDao().clearAll() }

    // ── Share / Install ───────────────────────────────────────────
    fun shareApk(fileUri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, fileUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share APK").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun shareApksMultiple(fileUris: List<Uri>) {
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "application/vnd.android.package-archive"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(fileUris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share APKs").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun installApk(fileUri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(fileUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openApp(packageName: String) {
        context.packageManager.getLaunchIntentForPackage(packageName)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(it)
        }
    }

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    // ── Storage space check ──────────────────────────────────────
    fun getFreeStorageLabel(): String {
        val stat = StatFs(context.getExternalFilesDir(null)?.path ?: "/storage/emulated/0")
        return formatSize(stat.availableBytes)
    }

    fun isStorageLow(thresholdBytes: Long = 500L * 1024 * 1024): Boolean {
        val stat = StatFs(context.getExternalFilesDir(null)?.path ?: "/storage/emulated/0")
        return stat.availableBytes < thresholdBytes
    }

    // ── Helpers ─────────────────────────────────────────────────
    private fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        return String.format(Locale.getDefault(), "%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups.coerceIn(0, units.size - 1)])
    }

    private fun badgeColorFor(seed: String): Pair<androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color?> {
        val palette = listOf(
            androidx.compose.ui.graphics.Color(0xFF25D366),
            androidx.compose.ui.graphics.Color(0xFF4285F4),
            androidx.compose.ui.graphics.Color(0xFFEA4335),
            androidx.compose.ui.graphics.Color(0xFF34A853),
            androidx.compose.ui.graphics.Color(0xFF29A9EB),
            androidx.compose.ui.graphics.Color(0xFFFF0000),
            androidx.compose.ui.graphics.Color(0xFF9C27B0),
            androidx.compose.ui.graphics.Color(0xFFF5A623),
        )
        val index = Math.abs(seed.hashCode()) % palette.size
        return palette[index] to null
    }
}
