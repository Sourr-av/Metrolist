package com.metrolist.shared.ui.apple

import kotlin.test.Test
import kotlin.test.assertEquals

class AppleArtistHeroStretchTest {
    @Test
    fun pullIsOneToOneThenCapsAtFortyPercent() {
        assertEquals(90f, artistHeroStretchAmount(40f, 50f, 400f))
        assertEquals(160f, artistHeroStretchAmount(150f, 100f, 400f))
        assertEquals(0f, artistHeroStretchAmount(40f, -100f, 400f))
    }

    @Test
    fun zoomUsesSameStretchAndCannotExceedTenPercent() {
        assertEquals(1f, artistHeroStretchZoom(0f, 400f))
        assertEquals(1.05f, artistHeroStretchZoom(80f, 400f), 0.0001f)
        assertEquals(1.10f, artistHeroStretchZoom(160f, 400f), 0.0001f)
        assertEquals(1.10f, artistHeroStretchZoom(900f, 400f), 0.0001f)
    }
}
