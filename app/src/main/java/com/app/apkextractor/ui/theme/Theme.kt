/*
 * Project     : APK Extractor
 * File        : Theme.kt
 * Module      : com.app.apkextractor.ui.theme
 *
 * Author      : Dinesh
 * GitHub      : https://github.com/Dinesh2510
 * Website     : https://pixeldev.in
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat

// ── Brand palette, matched to the reference UI ─────────────────────────
object ApkColors {
    val AccentBlue        = Color(0xFF2F6BFF)
    val AccentBlueDark    = Color(0xFF1E4FD6)
    val AccentBlueLight   = Color(0xFF5B8CFF)

    // Dark theme surfaces
    val DarkBackground    = Color(0xFF0B1220)
    val DarkSurface       = Color(0xFF131C2E)
    val DarkSurfaceElevated = Color(0xFF1A2438)
    val DarkBorder        = Color(0xFF26314A)

    // Light theme surfaces
    val LightBackground   = Color(0xFFF4F6FB)
    val LightSurface      = Color(0xFFFFFFFF)
    val LightBorder       = Color(0xFFE4E8F0)

    val TextPrimaryDark   = Color(0xFFF2F4F8)
    val TextSecondaryDark = Color(0xFF8A94A6)
    val TextPrimaryLight  = Color(0xFF141A26)
    val TextSecondaryLight= Color(0xFF6B7280)

    val Success           = Color(0xFF2ECC71)
    val Danger            = Color(0xFFE5484D)
    val Warning           = Color(0xFFF5A623)
    val FavoriteRed       = Color(0xFFE5484D)

    // App-icon badge colors (used as colored circular backgrounds for Letter/Icon chips)
    val IconWhatsApp      = Color(0xFF25D366)
    val IconInstagram1    = Color(0xFFE1306C)
    val IconInstagram2    = Color(0xFFF77737)
    val IconYouTube       = Color(0xFFFF0000)
    val IconChrome        = Color(0xFF4285F4)
    val IconGmail         = Color(0xFFEA4335)
    val IconMaps          = Color(0xFF34A853)
    val IconTelegram      = Color(0xFF29A9EB)
}

private val DarkColors = darkColorScheme(
    primary = ApkColors.AccentBlue,
    onPrimary = Color.White,
    background = ApkColors.DarkBackground,
    onBackground = ApkColors.TextPrimaryDark,
    surface = ApkColors.DarkSurface,
    onSurface = ApkColors.TextPrimaryDark,
    surfaceVariant = ApkColors.DarkSurfaceElevated,
    onSurfaceVariant = ApkColors.TextSecondaryDark,
    outline = ApkColors.DarkBorder,
    error = ApkColors.Danger
)

private val LightColors = lightColorScheme(
    primary = ApkColors.AccentBlue,
    onPrimary = Color.White,
    background = ApkColors.LightBackground,
    onBackground = ApkColors.TextPrimaryLight,
    surface = ApkColors.LightSurface,
    onSurface = ApkColors.TextPrimaryLight,
    surfaceVariant = Color(0xFFF0F2F7),
    onSurfaceVariant = ApkColors.TextSecondaryLight,
    outline = ApkColors.LightBorder,
    error = ApkColors.Danger
)

@Composable
fun ApkExtractorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    // 1. Use your existing scale factor
    val scaleFactor = rememberScaleFactor()

    // 2. Clamp accessibility font scale between 0.85f and 1.15f
    val density = LocalDensity.current
    val clampedDensity = Density(
        density = density.density,
        fontScale = density.fontScale.coerceIn(0.85f, 1.15f)
    )

    CompositionLocalProvider(
        LocalScaleFactor provides scaleFactor,
        LocalDensity provides clampedDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            // 3. Uses your existing Typography.scaledBy(dampedTextScale(...))
            typography = MaterialTheme.typography.scaledBy(dampedTextScale(scaleFactor)),
            content = content
        )
    }
}