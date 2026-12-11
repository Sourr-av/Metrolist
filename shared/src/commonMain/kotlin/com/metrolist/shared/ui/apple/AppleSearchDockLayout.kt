package com.metrolist.shared.ui.apple

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp

/** Search footer metrics supplied by the Android dock host; no platform APIs in shared UI. */
data class AppleSearchDockLayout(
    val bottomInset: Dp,
    val playerSpace: Dp,
    val onSearchRowHeight: (Dp) -> Unit,
)

val LocalAppleSearchDockLayout = staticCompositionLocalOf<AppleSearchDockLayout?> { null }
