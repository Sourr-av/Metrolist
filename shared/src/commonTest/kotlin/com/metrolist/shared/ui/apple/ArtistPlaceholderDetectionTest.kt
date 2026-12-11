package com.metrolist.shared.ui.apple

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArtistPlaceholderDetectionTest {
    @Test
    fun flatBackgroundWithWhiteGlyphIsPlaceholder() {
        val measurement = measureArtistPlaceholder(32, 32) { x, y ->
            if (x in 11..20 && y in 6..25) 0xFFFFFFFF.toInt() else 0xFF305070.toInt()
        }
        assertEquals(2, measurement.distinctColours)
        assertEquals(824f / 1024f, measurement.dominantShare)
        assertTrue(measurement.placeholder)
    }

    @Test
    fun detailedColoursAreNotPlaceholder() {
        val measurement = measureArtistPlaceholder(32, 32) { x, y ->
            (0xFF shl 24) or (x * 8 shl 16) or (y * 8 shl 8) or ((x * y) and 255)
        }
        assertTrue(measurement.distinctColours > ArtistPlaceholderAmbiguousColourThreshold)
        assertFalse(measurement.placeholder)
    }

    @Test
    fun dominantShareOnlyDecidesTheAmbiguousRange() {
        val measurement = measureArtistPlaceholder(32, 32) { x, y ->
            val index = y * 32 + x
            if (index < 30) 0xFF000000.toInt() or (((index + 1) % 16) shl 4) or (((index + 1) / 16) shl 12)
            else 0xFF305070.toInt()
        }
        assertEquals(31, measurement.distinctColours)
        assertEquals(994f / 1024f, measurement.dominantShare)
        assertTrue(measurement.placeholder)
    }

    @Test
    fun boxDownsamplingWorksForBothLargerAndSmallerSources() {
        for (side in listOf(1, 16, 32, 64, 160)) {
            val measurement = measureArtistPlaceholder(side, side) { _, _ -> 0xFF303030.toInt() }
            assertEquals(1, measurement.distinctColours)
            assertEquals(1f, measurement.dominantShare)
            assertTrue(measurement.placeholder)
        }
    }
}
