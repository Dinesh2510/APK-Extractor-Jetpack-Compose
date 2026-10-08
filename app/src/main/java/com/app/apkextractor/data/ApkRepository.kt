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
import android.os.Build
import android.os.StatFs
import androidx.documentfile.provider.DocumentFile
import com.app.apkextractor.data.local.AppDatabase
import com.app.apkextractor.data.local.AppPreferences
import com.app.apkextractor.data.local.ExtractionHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Single source of truth for everything app-list / extraction related.
 */
class ApkRepository(
    private val context: Context,
    private val preferences: AppPreferences,
    private val database: AppDatabase
) {

    // ── Installed apps ──────────────────────────────────────────────
    fun getInstalledApps(includeSystemApps: Boolean, favoritePackages: Set<String>): List<InstalledAppUi> {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_META_DATA
        }
        val apps = pm.getInstalledApplications(flags as? Int ?: PackageManager.GET_META_DATA)

        return apps
            .filter { includeSystemApps || (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .mapNotNull { appInfo -> toUiModel(pm, appInfo, favoritePackages) }
            .sortedBy { it.appName.lowercase() }
    }
    private val apkInstaller = ApkInstaller(context)

    suspend fun installApk(fileUri: Uri, fileName: String): Result<Unit> {
        if (!apkInstaller.ensureInstallPermission()) {
            return Result.failure(Exception("Allow \"Install unknown apps\" for this app, then try again"))
        }
        return apkInstaller.install(fileUri, fileName)
    }
    private fun toUiModel(
        pm: PackageManager,
        appInfo: ApplicationInfo,
        favoritePackages: Set<String>
    ): InstalledAppUi? = try {
        val file = File(appInfo.sourceDir)
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(appInfo.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(appInfo.packageName, 0)
        }
        val versionName = packageInfo.versionName ?: "1.0"
        val badgeColors = badgeColorFor(appInfo.packageName)
        val totalSize = file.length() + (appInfo.splitSourceDirs?.sumOf { File(it).length() } ?: 0L)

        InstalledAppUi(
            packageName = appInfo.packageName,
            appName = pm.getApplicationLabel(appInfo).toString(),
            versionName = "v$versionName",
            sizeLabel = formatSize(totalSize),
            sizeBytes = totalSize,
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

    fun extractionFolderDisplayName(uriString: String?): String {
        if (uriString == null) return "Not set — tap to choose"
        val uri = Uri.parse(uriString)
        return DocumentFile.fromTreeUri(context, uri)?.name?.let { "/$it" } ?: uriString
    }

    // ── Extraction (SAF — handles Base & Split APKs) ─────────────────
    suspend fun extractApk(
        app: InstalledAppUi,
        sourceApkPath: String,
        destinationTreeUri: Uri,
        onProgress: (Int) -> Unit = {}
    ): Result<ExtractedFileUi> = withContext(Dispatchers.IO) {
        try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(app.packageName, 0)
            val splitDirs = appInfo.splitSourceDirs

            val destTree = DocumentFile.fromTreeUri(context, destinationTreeUri)
                ?: return@withContext Result.failure(Exception("Could not access destination folder"))

            val safeName = app.appName.replace(Regex("[^a-zA-Z0-9]"), "_")
            val versionStr = app.versionName.removePrefix("v")

            val isSplit = !splitDirs.isNullOrEmpty()
            val extension = if (isSplit) "apks" else "apk"
            val mimeType = if (isSplit) "application/octet-stream" else "application/vnd.android.package-archive"
            val fileName = "${safeName}_$versionStr.$extension"

            destTree.findFile(fileName)?.delete()
            destTree.findFile(fileName)?.delete()
// also clean up leftovers from the old buggy version
            destTree.findFile("$fileName.zip")?.delete()

            val newFile = destTree.createFile(mimeType, fileName)
                ?: return@withContext Result.failure(Exception("Could not create target file"))

// If the provider changed the name, force it back
            if (newFile.name != fileName) {
                newFile.renameTo(fileName)
            }
            var totalBytesCopied = 0L

            if (isSplit) {
                val allFiles = mutableListOf(File(sourceApkPath))
                splitDirs?.forEach { allFiles.add(File(it)) }
                val totalBytes = allFiles.sumOf { it.length() }.coerceAtLeast(1L)

                context.contentResolver.openOutputStream(newFile.uri, "wt")?.use { rawOut ->
                    ZipOutputStream(BufferedOutputStream(rawOut)).use { zipOut ->
                        val buffer = ByteArray(64 * 1024)
                        for (file in allFiles) {
                            val entry = ZipEntry(file.name)
                            zipOut.putNextEntry(entry)
                            BufferedInputStream(FileInputStream(file)).use { inStream ->
                                var count: Int
                                while (inStream.read(buffer).also { count = it } != -1) {
                                    zipOut.write(buffer, 0, count)
                                    totalBytesCopied += count
                                    val percent = ((totalBytesCopied * 100) / totalBytes).toInt()
                                    onProgress(percent.coerceIn(0, 100))
                                }
                            }
                            zipOut.closeEntry()
                        }
                        zipOut.flush()
                    }
                } ?: return@withContext Result.failure(Exception("Cannot open destination stream"))
            } else {
                val sourceFile = File(sourceApkPath)
                val totalBytes = sourceFile.length().coerceAtLeast(1L)

                context.contentResolver.openOutputStream(newFile.uri, "wt")?.use { rawOut ->
                    BufferedOutputStream(rawOut).use { outStream ->
                        BufferedInputStream(FileInputStream(sourceFile)).use { inStream ->
                            val buffer = ByteArray(64 * 1024)
                            var count: Int
                            while (inStream.read(buffer).also { count = it } != -1) {
                                outStream.write(buffer, 0, count)
                                totalBytesCopied += count
                                val percent = ((totalBytesCopied * 100) / totalBytes).toInt()
                                onProgress(percent.coerceIn(0, 100))
                            }
                            outStream.flush()
                        }
                    }
                } ?: return@withContext Result.failure(Exception("Cannot open destination stream"))
            }

            val extracted = ExtractedFileUi(
                fileName = fileName,
                appName = app.appName,
                sizeLabel = formatSize(totalBytesCopied),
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

    // ── Extracted files listing (Thread-safe IO execution) ───────────
    suspend fun listExtractedFiles(destinationTreeUri: Uri?): List<Pair<ExtractedFileUi, Uri>> =
        withContext(Dispatchers.IO) {
            if (destinationTreeUri == null) return@withContext emptyList()
            val tree = DocumentFile.fromTreeUri(context, destinationTreeUri) ?: return@withContext emptyList()

            tree.listFiles()
                .filter { doc ->
                    val name = doc.name ?: ""
                    name.endsWith(".apk", true) ||
                            name.endsWith(".apks", true) ||
                            name.endsWith(".apks.zip", true)   // legacy files from the old bug
                }
                .mapNotNull { doc ->
                    val name = doc.name ?: return@mapNotNull null
                    val cleanName = name.removeSuffix(".zip")          // "X_1.0.apks.zip" -> "X_1.0.apks"
                    val appName = cleanName.substringBeforeLast(".").substringBeforeLast("_").replace("_", " ")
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

    suspend fun deleteExtractedFile(fileUri: Uri): Boolean = withContext(Dispatchers.IO) {
        DocumentFile.fromSingleUri(context, fileUri)?.delete() ?: false
    }

    // ── History (Room) ────────────────────────────────────────────
    val extractionHistory = database.extractionHistoryDao().getHistory()
    suspend fun clearHistory() = withContext(Dispatchers.IO) { database.extractionHistoryDao().clearAll() }

    // ── Share / Install ───────────────────────────────────────────
    fun shareApk(fileUri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = context.contentResolver.getType(fileUri) ?: "application/vnd.android.package-archive"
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

   /* fun installApk(fileUri: Uri) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(fileUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val resInfoList = context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            for (resolveInfo in resInfoList) {
                val packageName = resolveInfo.activityInfo.packageName
                context.grantUriPermission(packageName, fileUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }*/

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