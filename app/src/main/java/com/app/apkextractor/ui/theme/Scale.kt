package com.app.apkextractor.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Uniform dp scaling so layout numbers read consistently across phones, tablets,
 * landscape, and TV — same idea as JioSandesh-TV's scaledDp. Anchored at a compact
 * phone's smallestScreenWidthDp (411dp, e.g. Pixel): factor is 1x there (existing
 * phone screens render unchanged) and scales up proportionally as the device's
 * smallest width grows (tablets, TV).
 */
private const val ANCHOR_SMALLEST_WIDTH_DP = 411f

val LocalScaleFactor = staticCompositionLocalOf { 1f }

@Composable
fun rememberScaleFactor(): Float {
    val smallestWidthDp = LocalConfiguration.current.smallestScreenWidthDp
    return (smallestWidthDp / ANCHOR_SMALLEST_WIDTH_DP).coerceAtLeast(1f)
}

/**
 * The raw device-width ratio reads as oversized when applied directly to fixed control
 * chrome (buttons, search bars, sheet padding) — a 1.31x TV factor makes a 56dp button
 * balloon to 73dp. Half growth keeps controls visibly larger on TV without feeling bloated.
 */
fun dampedLayoutScale(factor: Float): Float = 1f + (factor - 1f) * 0.5f

/**
 * Text needs to grow even more conservatively than layout — a large screen is legible at
 * more modest text sizes than the same proportional bump applied to padding/icons.
 * Quarter growth (half of the already-damped layout scale) reads right in practice.
 */
fun dampedTextScale(factor: Float): Float = 1f + (factor - 1f) * 0.25f

/** Drop-in replacement for `.dp` that scales gently with device size, e.g. `24.scaledDp`. */
val Number.scaledDp: Dp
    @Composable get() = (this.toFloat() * dampedLayoutScale(LocalScaleFactor.current)).dp

/** Drop-in replacement for `.sp` that scales gently with device size, e.g. `14.scaledSp`. */
val Number.scaledSp: TextUnit
    @Composable get() = (this.toFloat() * dampedTextScale(LocalScaleFactor.current)).sp

private fun TextUnit.scaleBy(factor: Float): TextUnit =
    if (type == TextUnitType.Sp) (value * factor).sp else this

private fun TextStyle.scaledBy(factor: Float): TextStyle = copy(
    fontSize = fontSize.scaleBy(factor),
    lineHeight = lineHeight.scaleBy(factor),
    letterSpacing = letterSpacing.scaleBy(factor)
)

/** Scales every text style in a [Typography] by [factor], keeping the whole type scale proportional to device size. */
fun Typography.scaledBy(factor: Float): Typography = Typography(
    displayLarge = displayLarge.scaledBy(factor),
    displayMedium = displayMedium.scaledBy(factor),
    displaySmall = displaySmall.scaledBy(factor),
    headlineLarge = headlineLarge.scaledBy(factor),
    headlineMedium = headlineMedium.scaledBy(factor),
    headlineSmall = headlineSmall.scaledBy(factor),
    titleLarge = titleLarge.scaledBy(factor),
    titleMedium = titleMedium.scaledBy(factor),
    titleSmall = titleSmall.scaledBy(factor),
    bodyLarge = bodyLarge.scaledBy(factor),
    bodyMedium = bodyMedium.scaledBy(factor),
    bodySmall = bodySmall.scaledBy(factor),
    labelLarge = labelLarge.scaledBy(factor),
    labelMedium = labelMedium.scaledBy(factor),
    labelSmall = labelSmall.scaledBy(factor)
)
