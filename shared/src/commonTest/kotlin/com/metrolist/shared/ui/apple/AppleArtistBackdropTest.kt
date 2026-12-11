package com.metrolist.shared.ui.apple

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppleArtistBackdropTest {
    @Test
    fun topRemainsOpaqueAndOnlyBottomFades() {
        val stops = artistHeroBottomMaskStops(0.72f)
        assertEquals(0f to 1f, stops.first())
        assertEquals(0.72f to 1f, stops[1])
        assertEquals(1f to 0f, stops.last())
        assertTrue(stops.zipWithNext().all { (a, b) -> b.first >= a.first && b.second <= a.second })
    }

    @Test
    fun fadeIsBoundedForShortAndTallHeroes() {
        for (start in listOf(-1f, 0f, 0.6f, 0.85f, 1f, 2f)) {
            val stops = artistHeroBottomMaskStops(start)
            assertTrue(stops.all { (y, alpha) -> y in 0f..1f && alpha in 0f..1f })
            assertEquals(1f, stops.first().second)
            assertEquals(0f, stops.last().second)
        }
    }
}
