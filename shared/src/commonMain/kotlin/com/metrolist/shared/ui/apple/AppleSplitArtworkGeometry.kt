package com.metrolist.shared.ui.apple

/** Dp values for both sharp image and reflected backdrop; no device-model dimensions. */
internal data class SplitArtworkGeometry(val top: Float, val size: Float) {
    val bottom: Float get() = top + size
}

internal fun splitArtworkGeometry(widthDp: Float, heightDp: Float): SplitArtworkGeometry {
    val size = widthDp.coerceAtLeast(1f) * 1.04f
    // The user's marked transition is ~54–55% down the screenshot. Shift, don't stretch.
    val top = (heightDp * 0.545f - size).coerceAtLeast(0f)
    return SplitArtworkGeometry(top, size)
}
