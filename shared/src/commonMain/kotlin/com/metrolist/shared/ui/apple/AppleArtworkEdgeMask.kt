package com.metrolist.shared.ui.apple

/** Normalised y/opacity pairs. Smooth slopes at both ends keep the sharp/blur join from looking ruled. */
internal fun splitArtworkEdgeMaskStops(
    topFadeEnd: Float,
    bottomFadeStart: Float,
    fadeTop: Boolean = true,
): List<Pair<Float, Float>> {
    val top = topFadeEnd.coerceIn(0.0001f, 0.4f)
    val bottom = bottomFadeStart.coerceIn(0.6f, 0.9999f)
    fun smooth(t: Float): Float = t * t * (3f - 2f * t)
    return buildList {
        if (fadeTop) {
            for (step in 0..16) {
                val t = step / 16f
                add(top * t to smooth(t))
            }
        } else {
            add(0f to 1f)
        }
        for (step in 0..16) {
            val t = step / 16f
            add((bottom + (1f - bottom) * t) to (1f - smooth(t)))
        }
    }
}
