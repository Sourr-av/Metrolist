package com.metrolist.shared.ui.apple

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppleArtistBackdropTest {
    @Test
    fun scrollBlurIsClearAtRestAndFullySoftBeforeHeroLeaves() {
        assertEquals(0f, artistHeroScrollBlurProgress(-100f, 400f))
        assertEquals(0f, artistHeroScrollBlurProgress(0f, 400f))
        assertEquals(0.5f, artistHeroScrollBlurProgress(110f, 400f), 0.0001f)
        assertEquals(1f, artistHeroScrollBlurProgress(220f, 400f), 0.0001f)
        assertEquals(1f, artistHeroScrollBlurProgress(900f, 400f))
    }

    @Test
    fun progressIsSmoothMonotonicAndSizeRelative() {
        for (height in listOf(320f, 432f, 1080f)) {
            val values = (0..100).map { artistHeroScrollBlurProgress(it * height / 100f, height) }
            assertTrue(values.all { it in 0f..1f })
            assertTrue(values.zipWithNext().all { (a, b) -> b >= a })
            assertEquals(0.5f, artistHeroScrollBlurProgress(height * ArtistHeroBlurScrollFraction / 2, height), 0.0001f)
        }
        assertEquals(0f, artistHeroScrollBlurProgress(0f, 0f))
    }
}
