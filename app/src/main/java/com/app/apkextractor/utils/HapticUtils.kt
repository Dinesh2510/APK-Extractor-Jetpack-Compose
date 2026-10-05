/*
 * Project     : APK Extractor
 * File        : HapticUtils.kt
 * Module      : com.app.apkextractor.utils
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.utils

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalView
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat

enum class AppHaptic {
    Click, LongPress, Confirm, Reject, ToggleOn, ToggleOff,
    GestureStart, GestureEnd, GestureThresholdActivate, GestureThresholdDeactivate
}

private fun AppHaptic.toConstant(): Int = when (this) {
    AppHaptic.Click -> HapticFeedbackConstantsCompat.CONTEXT_CLICK
    AppHaptic.LongPress -> HapticFeedbackConstantsCompat.LONG_PRESS
    AppHaptic.Confirm -> HapticFeedbackConstantsCompat.CONFIRM
    AppHaptic.Reject -> HapticFeedbackConstantsCompat.REJECT
    AppHaptic.ToggleOn -> HapticFeedbackConstantsCompat.TOGGLE_ON
    AppHaptic.ToggleOff -> HapticFeedbackConstantsCompat.TOGGLE_OFF
    AppHaptic.GestureStart -> HapticFeedbackConstantsCompat.GESTURE_START
    AppHaptic.GestureEnd -> HapticFeedbackConstantsCompat.GESTURE_END
    AppHaptic.GestureThresholdActivate -> HapticFeedbackConstantsCompat.GESTURE_THRESHOLD_ACTIVATE
    AppHaptic.GestureThresholdDeactivate -> HapticFeedbackConstantsCompat.GESTURE_THRESHOLD_DEACTIVATE
}

class HapticController(private val view: View) {
    fun trigger(type: AppHaptic) {
        ViewCompat.performHapticFeedback(view, type.toConstant())
    }
}

@Composable
@ReadOnlyComposable
fun rememberHapticController(): HapticController {
    val view = LocalView.current
    return HapticController(view)
}
