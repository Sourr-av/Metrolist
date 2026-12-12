package com.metrolist.shared.ui.haptics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat

// Keep the rest of the app silent; only the explicitly requested timer ruler ticks.
@Composable
internal actual fun rememberPlatformHaptics(): (HapticEvent) -> Unit {
    val view = LocalView.current
    return remember(view) {
        { event ->
            if (event == HapticEvent.TIMER_TICK) {
                ViewCompat.performHapticFeedback(view, HapticFeedbackConstantsCompat.SEGMENT_TICK)
            }
        }
    }
}
