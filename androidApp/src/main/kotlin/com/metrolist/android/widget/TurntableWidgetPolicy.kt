package com.metrolist.android.widget

internal fun turntableWidgetPadding(
    width: Int,
    height: Int,
    contentPadding: Int = 2,
): Pair<Float, Float> {
    val side = minOf(width, height)
    return contentPadding + (width - side) / 2f to contentPadding + (height - side) / 2f
}

/** Geometry is physical southwest in both LTR and RTL launcher locales. */
internal data class TurntableWidgetGeometry(val sideDp: Int, val buttonDp: Int, val buttonInsetDp: Int)

internal fun turntableWidgetGeometry(width: Int, height: Int): TurntableWidgetGeometry {
    val side = minOf(width, height).coerceAtLeast(1)
    val button = (side * 0.32f).toInt().coerceIn(60, 104).coerceAtMost(side)
    // Preserve the southwest anchor but leave room for the control's 1.10x press pulse.
    val pulseMargin = (button * 0.06f).toInt() + 1
    val inset = (side * 0.164f - button / 2f).toInt()
        .coerceAtLeast(pulseMargin)
        .coerceAtMost((side - button) / 2)
    return TurntableWidgetGeometry(side, button, inset)
}
