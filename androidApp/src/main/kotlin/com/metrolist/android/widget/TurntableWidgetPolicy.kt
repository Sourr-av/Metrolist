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
    val button = (side * 0.24f).toInt().coerceIn(48, 88).coerceAtMost(side)
    // Reference placement: center 16.4% from the cover's left and bottom, inside its rim.
    val inset = (side * 0.164f - button / 2f).toInt().coerceAtLeast(0)
    return TurntableWidgetGeometry(side, button, inset)
}
