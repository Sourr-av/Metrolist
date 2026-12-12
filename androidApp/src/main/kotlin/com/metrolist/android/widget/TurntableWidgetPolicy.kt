package com.metrolist.android.widget

internal fun turntableWidgetPadding(
    width: Int,
    height: Int,
): Pair<Float, Float> {
    val side = minOf(width, height)
    return 4 + (width - side) / 2f to 4 + (height - side) / 2f
}

/** Geometry is physical southwest in both LTR and RTL launcher locales. */
internal data class TurntableWidgetGeometry(val sideDp: Int, val buttonDp: Int, val buttonInsetDp: Int)

internal fun turntableWidgetGeometry(width: Int, height: Int): TurntableWidgetGeometry {
    val side = (minOf(width, height) - 8).coerceAtLeast(1)
    val button = (side * 0.34f).toInt().coerceIn(60, 88).coerceAtMost(side)
    // Center the lens on the record's southwest rim, even after its diameter caps.
    val inset = (side * 0.21473f - button / 2f).toInt().coerceAtLeast(0)
    return TurntableWidgetGeometry(side, button, inset)
}
