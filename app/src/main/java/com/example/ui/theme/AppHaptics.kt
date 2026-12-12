package com.example.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

/**
 * Semantic haptic feedback layer respecting user preferences without requiring extra permissions.
 */
@Stable
class AppHaptics(
    private val view: View?,
    val enabled: Boolean
) {
    /** Crisp subtle tick for navigation switches, chips, and step pills. */
    fun navigationTick() {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            HapticFeedbackConstants.TEXT_HANDLE_MOVE
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** Positive confirmation pulse when passing a lesson step or unlocking a theme. */
    fun stepSuccess() {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }

    /** Gentle corrective feedback when an educational error diagnostic is detected. */
    fun educationalError() {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    /** Subtle tactile click for code symbol insertion and interactive controls. */
    fun controlTap() {
        if (!enabled || view == null) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
}

val LocalAppHaptics = staticCompositionLocalOf {
    AppHaptics(view = null, enabled = false)
}

@Composable
fun rememberAppHaptics(enabled: Boolean): AppHaptics {
    val view = LocalView.current
    return remember(view, enabled) {
        AppHaptics(view = view, enabled = enabled)
    }
}
