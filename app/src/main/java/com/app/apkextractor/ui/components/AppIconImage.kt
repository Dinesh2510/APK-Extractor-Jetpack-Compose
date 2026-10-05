/*
 * Project     : APK Extractor
 * File        : AppIconImage.kt
 * Module      : com.app.apkextractor.ui.components
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Process-wide in-memory cache so scrolling a long app list doesn't re-decode icons every frame. */
private object IconCache {
    val cache = LruCache<String, Bitmap>(120) // ~120 icons kept in memory, tune as needed
}

private fun Drawable.toBitmap(size: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap
}

/**
 * Shows the real installed-app icon for [packageName]. Falls back to the
 * colored letter badge ([fallbackLetter]/[fallbackColor]) while loading or
 * if the icon can't be resolved (e.g. app was uninstalled mid-session).
 */
@Composable
fun AppIconImage(
    packageName: String,
    fallbackLetter: String,
    fallbackColor: Color,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sizePx = with(androidx.compose.ui.platform.LocalDensity.current) { size.roundToPx() }

    val bitmap by produceState<Bitmap?>(initialValue = IconCache.cache.get(packageName), packageName) {
        if (value != null) return@produceState // already cached
        value = withContext(Dispatchers.IO) {
            try {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val bmp = drawable.toBitmap(sizePx)
                IconCache.cache.put(packageName, bmp)
                bmp
            } catch (e: Exception) {
                null
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = null,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    } else {
        // fallback letter badge while loading / on failure
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(fallbackColor),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Text(
                fallbackLetter,
                color = Color.White,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontSize = androidx.compose.ui.unit.TextUnit(size.value / 2.2f, androidx.compose.ui.unit.TextUnitType.Sp)
            )
        }
    }
}
