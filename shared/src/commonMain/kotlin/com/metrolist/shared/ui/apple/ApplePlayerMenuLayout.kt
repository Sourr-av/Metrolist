package com.metrolist.shared.ui.apple

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect

/** Window coordinates of the inline queue, from its current-song header to just above seek. */
@Stable
internal class ApplePlayerMenuLayout {
    var queueBounds by mutableStateOf<Rect?>(null)
}

internal val LocalApplePlayerMenuLayout = staticCompositionLocalOf<ApplePlayerMenuLayout?> { null }
