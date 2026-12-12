package com.metrolist.android.widget

internal fun turntableWidgetPadding(
    width: Int,
    height: Int,
): Pair<Float, Float> {
    val side = minOf(width, height)
    return 2 + (width - side) / 2f to 2 + (height - side) / 2f
}

/** Geometry is physical southwest in both LTR and RTL launcher locales. */
internal data class TurntableWidgetGeometry(val sideDp: Int, val buttonDp: Int, val buttonInsetDp: Int)

internal fun turntableWidgetGeometry(width: Int, height: Int): TurntableWidgetGeometry {
    val side = (minOf(width, height) - 4).coerceAtLeast(1)
    val button = (side * 0.40f).toInt().coerceIn(68, 104).coerceAtMost(side)
    // Center the lens on the record's southwest rim, even after its diameter caps.
    val inset = (side * 0.16352f - button / 2f).toInt().coerceAtLeast(0)
    return TurntableWidgetGeometry(side, button, inset)
}
