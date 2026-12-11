package com.metrolist.shared.ui.apple

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

internal const val SplitTintStartDp = 24f
internal const val SplitTintEndDp = 300f
internal const val SplitTintMaxAlpha = 0.82f

/** Keep the join natural; progressively suppress reflected shapes farther from the sharp artwork. */
internal fun splitBackdropTintAlpha(distanceDp: Float): Float {
    val t = ((distanceDp - SplitTintStartDp) / (SplitTintEndDp - SplitTintStartDp)).coerceIn(0f, 1f)
    return SplitTintMaxAlpha * t * t * (3f - 2f * t)
}

/** Real artwork hue, heavily muted and darkened; the neutral path stays explicitly equal-RGB. */
internal fun splitBackdropTintColor(seed: Color): Color =
    if (seed == AppleStyleColors.NeutralTint) Color(0xFF0D0D0D)
    else lerp(lerp(seed.copy(alpha = 1f), Color(0xFF181818), 0.80f), Color.Black, 0.55f)
