package com.metrolist.shared.ui.apple

import kotlin.math.abs

internal const val ArtistPlaceholderDistinctColourThreshold = 24
internal const val ArtistPlaceholderAmbiguousColourThreshold = 48
internal const val ArtistPlaceholderDominantTolerance = 16
internal const val ArtistPlaceholderDominantShareThreshold = 0.90f

internal data class ArtistPlaceholderMeasurement(
    val distinctColours: Int,
    val dominantShare: Float,
    val placeholder: Boolean,
)

/** Box-downsample decoded pixels to 32x32, then quantise RGB channels to four bits. */
internal fun measureArtistPlaceholder(width: Int, height: Int, pixel: (Int, Int) -> Int): ArtistPlaceholderMeasurement {
    require(width > 0 && height > 0)
    val samples = IntArray(32 * 32) { index ->
        val x = index % 32
        val y = index / 32
        val left = x * width / 32
        val top = y * height / 32
        val right = maxOf(left + 1, (x + 1) * width / 32).coerceAtMost(width)
        val bottom = maxOf(top + 1, (y + 1) * height / 32).coerceAtMost(height)
        var r = 0L; var g = 0L; var b = 0L; var count = 0
        for (sy in top until bottom) for (sx in left until right) {
            val colour = pixel(sx, sy)
            r += colour ushr 16 and 255
            g += colour ushr 8 and 255
            b += colour and 255
            count++
        }
        ((r / count).toInt() shl 16) or ((g / count).toInt() shl 8) or (b / count).toInt()
    }
    fun bucket(rgb: Int): Int = ((rgb ushr 12) and 0xF00) or ((rgb ushr 8) and 0xF0) or ((rgb ushr 4) and 0xF)
    val counts = samples.toList().groupingBy(::bucket).eachCount()
    val dominant = counts.maxBy { it.value }.key
    val members = samples.filter { bucket(it) == dominant }
    val red = members.sumOf { it ushr 16 and 255 } / members.size
    val green = members.sumOf { it ushr 8 and 255 } / members.size
    val blue = members.sumOf { it and 255 } / members.size
    val share = samples.count {
        abs((it ushr 16 and 255) - red) <= ArtistPlaceholderDominantTolerance &&
            abs((it ushr 8 and 255) - green) <= ArtistPlaceholderDominantTolerance &&
            abs((it and 255) - blue) <= ArtistPlaceholderDominantTolerance
    } / samples.size.toFloat()
    return ArtistPlaceholderMeasurement(counts.size, share,
        counts.size <= ArtistPlaceholderDistinctColourThreshold ||
            (counts.size <= ArtistPlaceholderAmbiguousColourThreshold && share >= ArtistPlaceholderDominantShareThreshold))
}

internal enum class ArtistHeroStatus { Loading, Photo, NoHero }
