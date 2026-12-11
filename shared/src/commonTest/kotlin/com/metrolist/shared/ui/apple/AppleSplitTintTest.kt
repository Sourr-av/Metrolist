package com.metrolist.shared.ui.apple

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppleSplitTintTest {
    @Test
    fun tintIsAbsentAtTheJoinAndGraduallyIncreasesWithDistance() {
        assertEquals(0f, splitBackdropTintAlpha(-20f))
        assertEquals(0f, splitBackdropTintAlpha(0f))
        assertEquals(0f, splitBackdropTintAlpha(SplitTintStartDp))
        assertEquals(SplitTintMaxAlpha / 2, splitBackdropTintAlpha((SplitTintStartDp + SplitTintEndDp) / 2), 0.0001f)
        assertEquals(SplitTintMaxAlpha, splitBackdropTintAlpha(SplitTintEndDp), 0.0001f)
        var previous = 0f
        for (distance in 0..500) {
            val alpha = splitBackdropTintAlpha(distance.toFloat())
            assertTrue(alpha >= previous - 0.0001f)
            assertTrue(alpha in 0f..(SplitTintMaxAlpha + 0.0001f))
            previous = alpha
        }
    }

    @Test
    fun neutralTintRemainsEqualRgbAndChromaticTintComesFromTheArtwork() {
        val neutral = splitBackdropTintColor(AppleStyleColors.NeutralTint)
        assertEquals(neutral.red, neutral.green)
        assertEquals(neutral.green, neutral.blue)
        assertTrue(neutral.red < 0.1f)
        val red = splitBackdropTintColor(Color.Red)
        val green = splitBackdropTintColor(Color.Green)
        assertTrue(red.red > red.green && red.red > red.blue)
        assertTrue(green.green > green.red && green.green > green.blue)
        assertTrue(listOf(red.red, red.green, red.blue, green.red, green.green, green.blue).all { it < 0.25f })
    }
}
