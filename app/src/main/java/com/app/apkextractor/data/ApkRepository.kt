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
import androidx.compose.ui.graphics.Color
import androidx.documentfile.provider.DocumentFile
import com.app.apkextractor.data.local.AppDatabase
import com.app.apkextractor.data.local.AppPreferences
import com.app.apkextractor.data.local.ExtractionHistoryEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ApkRepository(
    private val context: Context,
    private val preferences: AppPreferences,
    private val database: AppDatabase
) {

    // ── Installed Apps (Batch Fetch) ────────────────────────────────
    fun getInstalledApps(includeSystemApps: Boolean, favoritePackages: Set<String>): List<InstalledAppUi> {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PackageManager.PackageInfoFlags.of(PackageManager.GET_META_DATA.toLong())
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_META_DATA
        }

        val installedPackages = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(flags as PackageManager.PackageInfoFlags)
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(flags as Int)
            }
        } catch (_: Exception) {
            emptyList()
        }

        return installedPackages
            .filter { pkg ->
                val appInfo = pkg.applicationInfo ?: return@filter false
                includeSystemApps || (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0
            }
            .mapNotNull { pkg ->
                val appInfo = pkg.applicationInfo ?: return@mapNotNull null
                val label = pm.getApplicationLabel(appInfo).toString()
                val versionName = pkg.versionName ?: "1.0"
                val badgeColors = badgeColorFor(pkg.packageName)

                val file = File(appInfo.sourceDir)
                val splitDirs = appInfo.splitSourceDirs
                val totalSize = file.length() + (splitDirs?.sumOf { File(it).length() } ?: 0L)
                val isSplitApk = !splitDirs.isNullOrEmpty() || !pkg.splitNames.isNullOrEmpty()

                InstalledAppUi(
                    packageName = pkg.packageName,
                    appName = label,
                    versionName = "v$versionName",
                    sizeLabel = formatSize(totalSize),
                    sizeBytes = totalSize,
                    isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    isFavorite = pkg.packageName in favoritePackages,
                    iconBg1 = badgeColors.first,
                    iconBg2 = badgeColors.second,
                    isSplit = isSplitApk,
                    iconLetter = label.take(1).uppercase()
                )
            }
            .sortedBy { it.appName.lowercase() }
    }

    private val apkInstaller = ApkInstaller(context)

    suspend fun installApk(fileUri: Uri, fileName: String): Result<Unit> {
        if (!apkInstaller.ensureInstallPermission()) {
            return Result.failure(Exception("Allow \"Install unknown apps\" for this app, then try again"))
        }
        return apkInstaller.install(fileUri, fileName)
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
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_META_DATA
            }
            val appInfo = pm.getApplicationInfo(app.packageName, flags as? Int ?: PackageManager.GET_META_DATA)
            val livePkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(app.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(app.packageName, PackageManager.GET_META_DATA)
            }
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
            destTree.findFile("$fileName.zip")?.delete()

            val newFile = destTree.createFile(mimeType, fileName)
                ?: return@withContext Result.failure(Exception("Could not create target file"))

            if (newFile.name != fileName) {
                newFile.renameTo(fileName)
            }
            var totalBytesCopied = 0L

            try {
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
                                        ensureActive()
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
                    } ?: throw Exception("Cannot open destination stream")
                } else {
                    val sourceFile = File(sourceApkPath)
                    val totalBytes = sourceFile.length().coerceAtLeast(1L)

                    context.contentResolver.openOutputStream(newFile.uri, "wt")?.use { rawOut ->
                        BufferedOutputStream(rawOut).use { outStream ->
                            BufferedInputStream(FileInputStream(sourceFile)).use { inStream ->
                                val buffer = ByteArray(64 * 1024)
                                var count: Int
                                while (inStream.read(buffer).also { count = it } != -1) {
                                    ensureActive()
                                    outStream.write(buffer, 0, count)
                                    totalBytesCopied += count
                                    val percent = ((totalBytesCopied * 100) / totalBytes).toInt()
                                    onProgress(percent.coerceIn(0, 100))
                                }
                                outStream.flush()
                            }
                        }
                    } ?: throw Exception("Cannot open destination stream")
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    newFile.delete()
                    throw e
                }
                throw e
            }

            // 100% Real dynamic metadata from live installed application
            val derivedPackageName = app.packageName
            val derivedVersionName = livePkgInfo.versionName ?: app.versionName.removePrefix("v")
            val derivedVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                livePkgInfo.longVersionCode.toString()
            } else {
                @Suppress("DEPRECATION")
                livePkgInfo.versionCode.toString()
            }
            val derivedMinSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                appInfo.minSdkVersion.toString()
            } else {
                "21"
            }
            val derivedTargetSdk = appInfo.targetSdkVersion.toString()

            val installer = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    pm.getInstallSourceInfo(app.packageName).installingPackageName
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstallerPackageName(app.packageName)
                }
            } catch (_: Exception) { null }
            val isFromPlayStore = installer == "com.android.vending"

            val extracted = ExtractedFileUi(
                fileName = fileName,
                appName = app.appName,
                sizeLabel = formatSize(totalBytesCopied),
                dateLabel = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date()),
                iconBg1 = app.iconBg1,
                iconBg2 = app.iconBg2,
                iconLetter = app.iconLetter,
                packageName = derivedPackageName,
                versionName = derivedVersionName,
                versionCode = derivedVersionCode,
                minSdk = derivedMinSdk,
                targetSdk = derivedTargetSdk,
                isSplit = isSplit,
                isPlayStore = isFromPlayStore
            )

            database.extractionHistoryDao().insert(
                ExtractionHistoryEntity(
                    fileName = extracted.fileName,
                    appName = extracted.appName,
                    sizeLabel = extracted.sizeLabel,
                    dateLabel = extracted.dateLabel,
                    packageName = extracted.packageName,
                    versionName = extracted.versionName,
                    versionCode = extracted.versionCode,
                    minSdk = extracted.minSdk,
                    targetSdk = extracted.targetSdk,
                    isSplit = extracted.isSplit,
                    isPlayStore = extracted.isPlayStore
                )
            )
            database.extractionHistoryDao().trimToLimit()

            Result.success(extracted)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    // ── Extracted Files Listing (Direct, Safe & Fast) ─────────────────
// ── Extracted Files Listing (Direct, Safe & Fast) ─────────────────
    suspend fun listExtractedFiles(destinationTreeUri: Uri?): List<Pair<ExtractedFileUi, Uri>> =
        withContext(Dispatchers.IO) {
            if (destinationTreeUri == null) return@withContext emptyList()
            val tree = DocumentFile.fromTreeUri(context, destinationTreeUri) ?: return@withContext emptyList()

            val pm = context.packageManager
            val historyList = database.extractionHistoryDao().getHistory().firstOrNull() ?: emptyList()
            val historyMap = historyList.associateBy { it.fileName }

            // Pre-fetch all installed packages in one single fast IPC call
            val installedPackages = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstalledPackages(0)
                }
            } catch (_: Exception) {
                emptyList()
            }

            // Map by app label (lowercase) AND by packageName for instant zero-lag lookup
            val installedByLabel = installedPackages.associateBy { pkg ->
                pkg.applicationInfo?.let { pm.getApplicationLabel(it).toString().lowercase(Locale.getDefault()) } ?: ""
            }
            val installedByPackage = installedPackages.associateBy { it.packageName }

            tree.listFiles()
                .filter { doc ->
                    val name = doc.name ?: ""
                    name.endsWith(".apk", true) ||
                            name.endsWith(".apks", true) ||
                            name.endsWith(".apks.zip", true)
                }
                .mapNotNull { doc ->
                    val name = doc.name ?: return@mapNotNull null
                    val cleanName = name.removeSuffix(".zip")
                    val isSplit = cleanName.endsWith(".apks", true)

                    val baseName = cleanName.substringBeforeLast(".")
                    val appNamePart = if (baseName.contains("_")) {
                        baseName.substringBeforeLast("_").replace("_", " ")
                    } else {
                        baseName
                    }
                    val versionPart = if (baseName.contains("_")) {
                        baseName.substringAfterLast("_").replace("_", ".")
                    } else {
                        "1.0"
                    }

                    // 1. Check exact match in Room Database
                    val historyMeta = historyMap[name]

                    // 2. Find real installed package info if DB is missing this file
                    val matchedPkg = if (historyMeta != null) {
                        installedByPackage[historyMeta.packageName]
                    } else {
                        installedByLabel[appNamePart.lowercase(Locale.getDefault())]
                    }

                    val appName = historyMeta?.appName
                        ?: matchedPkg?.applicationInfo?.let { pm.getApplicationLabel(it).toString() }
                        ?: appNamePart.ifEmpty { "APK File" }

                    val colors = badgeColorFor(appName)

                    // REAL package name (crucial for AppIconImage to find and display the icon!)
                    val resolvedPackageName = historyMeta?.packageName
                        ?: matchedPkg?.packageName
                        ?: appName.lowercase(Locale.getDefault()).replace(" ", ".")

                    // REAL versions and SDK targets
                    val resolvedVersionName = historyMeta?.versionName
                        ?: matchedPkg?.versionName
                        ?: versionPart

                    val resolvedVersionCode = historyMeta?.versionCode
                        ?: matchedPkg?.let {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode.toString() else @Suppress("DEPRECATION") it.versionCode.toString()
                        } ?: "1"

                    val resolvedMinSdk = historyMeta?.minSdk
                        ?: matchedPkg?.applicationInfo?.let {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) it.minSdkVersion.toString() else "21"
                        } ?: "21"

                    val resolvedTargetSdk = historyMeta?.targetSdk
                        ?: matchedPkg?.applicationInfo?.targetSdkVersion?.toString()
                        ?: "34"

                    val isPlayStore = historyMeta?.isPlayStore
                        ?: try {
                            val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                pm.getInstallSourceInfo(resolvedPackageName).installingPackageName
                            } else {
                                @Suppress("DEPRECATION")
                                pm.getInstallerPackageName(resolvedPackageName)
                            }
                            installer == "com.android.vending"
                        } catch (_: Exception) { false }

                    ExtractedFileUi(
                        fileName = name,
                        appName = appName,
                        sizeLabel = formatSize(doc.length()),
                        dateLabel = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(doc.lastModified())),
                        iconBg1 = colors.first,
                        iconBg2 = colors.second,
                        iconLetter = appName.take(1).uppercase(),
                        packageName = resolvedPackageName, // Real package name passed to AppIconImage
                        versionName = resolvedVersionName,
                        versionCode = resolvedVersionCode,
                        minSdk = resolvedMinSdk,
                        targetSdk = resolvedTargetSdk,
                        isSplit = historyMeta?.isSplit ?: isSplit,
                        isPlayStore = isPlayStore
                    ) to doc.uri
                }
                .sortedByDescending { (file, _) -> file.fileName }
        }

    /**
     * Inspects a single selected APK's metadata dynamically on demand
     * (used when opening the bottom sheet for an external file).
     */
    fun parseArchiveDirectly(uri: Uri, isSplit: Boolean): ArchiveMetadata? {
        val tempFile = File(context.cacheDir, "inspect_single.apk")
        try {
            if (isSplit) {
                context.contentResolver.openInputStream(uri)?.use { inStream ->
                    ZipInputStream(inStream).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null) {
                            if (entry.name.endsWith(".apk", true)) {
                                tempFile.outputStream().use { out -> zip.copyTo(out) }
                                break
                            }
                            entry = zip.nextEntry
                        }
                    }
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { inStream ->
                    tempFile.outputStream().use { out -> inStream.copyTo(out) }
                }
            }

            if (!tempFile.exists() || tempFile.length() == 0L) return null

            val pm = context.packageManager
            val flags = PackageManager.GET_META_DATA
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(tempFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(tempFile.absolutePath, flags)
            } ?: return null

            val appInfo = packageInfo.applicationInfo ?: return null
            appInfo.sourceDir = tempFile.absolutePath
            appInfo.publicSourceDir = tempFile.absolutePath

            val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo.minSdkVersion.toString() else "21"
            val targetSdk = appInfo.targetSdkVersion.toString()
            val versionName = packageInfo.versionName ?: "Unknown"
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode.toString()
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toString()
            }

            return ArchiveMetadata(
                packageName = packageInfo.packageName,
                versionName = versionName,
                versionCode = versionCode,
                minSdk = minSdk,
                targetSdk = targetSdk
            )
        } catch (_: Exception) {
            return null
        } finally {
            if (tempFile.exists()) tempFile.delete()
        }
    }

    data class ArchiveMetadata(
        val packageName: String,
        val versionName: String,
        val versionCode: String,
        val minSdk: String,
        val targetSdk: String
    )

    suspend fun deleteExtractedFile(fileUri: Uri): Boolean = withContext(Dispatchers.IO) {
        DocumentFile.fromSingleUri(context, fileUri)?.delete() ?: false
    }

    val extractionHistory = database.extractionHistoryDao().getHistory()
    suspend fun clearHistory() = withContext(Dispatchers.IO) { database.extractionHistoryDao().clearAll() }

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

    fun getFreeStorageLabel(): String {
        val stat = StatFs(context.getExternalFilesDir(null)?.path ?: "/storage/emulated/0")
        return formatSize(stat.availableBytes)
    }

    fun isStorageLow(thresholdBytes: Long = 500L * 1024 * 1024): Boolean {
        val stat = StatFs(context.getExternalFilesDir(null)?.path ?: "/storage/emulated/0")
        return stat.availableBytes < thresholdBytes
    }

    private fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        return String.format(Locale.getDefault(), "%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups.coerceIn(0, units.size - 1)])
    }

    private fun badgeColorFor(seed: String): Pair<Color, Color?> {
        val palette = listOf(
            Color(0xFF25D366),
            Color(0xFF4285F4),
            Color(0xFFEA4335),
            Color(0xFF34A853),
            Color(0xFF29A9EB),
            Color(0xFFFF0000),
            Color(0xFF9C27B0),
            Color(0xFFF5A623),
        )
        val index = Math.abs(seed.hashCode()) % palette.size
        return palette[index] to null
    }
}