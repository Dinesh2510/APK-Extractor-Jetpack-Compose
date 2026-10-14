/*
 * Project     : APK Extractor
 * File        : AppIconImage.kt
 * Module      : com.app.apkextractor.ui.components
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

private object IconMemoryCache {
    val cache = LruCache<String, Bitmap>(150)
}

@Composable
fun AppIconImage(
    packageName: String,
    fallbackLetter: String,
    fallbackColor: Color,
    size: Dp = 48.dp,
    fileUri: Uri? = null,
    isSplit: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizePx = remember(size, density) {
        with(density) { size.roundToPx() }.coerceAtLeast(48)
    }

    val cacheKey = remember(packageName, fileUri) {
        fileUri?.toString() ?: packageName
    }

    var iconBitmap by remember(cacheKey) {
        mutableStateOf<Bitmap?>(if (cacheKey.isNotBlank()) IconMemoryCache.cache.get(cacheKey) else null)
    }

    LaunchedEffect(cacheKey) {
        if (iconBitmap != null || cacheKey.isBlank()) return@LaunchedEffect

        withContext(Dispatchers.IO) {
            val pm = context.packageManager

            // 1. Try reading installed app icon
            var drawable: Drawable? = try {
                if (packageName.isNotBlank()) pm.getApplicationIcon(packageName) else null
            } catch (_: Exception) {
                null
            }

            // 2. If app is not installed, inspect physical APK Uri directly
            if (drawable == null && fileUri != null) {
                drawable = loadIconFromApkUri(context, fileUri, isSplit)
            }

            // 3. Safe bitmap rasterization
            drawable?.let { d ->
                val bmp = drawableToBitmapSafe(d, sizePx)
                if (bmp != null) {
                    IconMemoryCache.cache.put(cacheKey, bmp)
                    iconBitmap = bmp
                }
            }
        }
    }

    val shape = RoundedCornerShape(12.dp)

    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap!!.asImageBitmap(),
            contentDescription = null,
            modifier = modifier
                .size(size)
                .clip(shape)
        )
    } else {
        // Fallback letter box (paints instantly while icon is loading)
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(fallbackColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fallbackLetter.ifBlank { "A" },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.45f).sp
            )
        }
    }
}

private fun drawableToBitmapSafe(drawable: Drawable, targetSize: Int): Bitmap? {
    return try {
        val size = targetSize.coerceAtLeast(48)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bitmap
    } catch (_: Exception) {
        null
    }
}

private fun loadIconFromApkUri(context: Context, uri: Uri, isSplit: Boolean): Drawable? {
    val tempFile = File(context.cacheDir, "icon_temp_${System.currentTimeMillis()}.apk")
    return try {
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
        val pkgInfo = pm.getPackageArchiveInfo(tempFile.absolutePath, 0) ?: return null
        val appInfo = pkgInfo.applicationInfo ?: return null
        appInfo.sourceDir = tempFile.absolutePath
        appInfo.publicSourceDir = tempFile.absolutePath
        appInfo.loadIcon(pm)
    } catch (_: Exception) {
        null
    } finally {
        if (tempFile.exists()) tempFile.delete()
    }
}