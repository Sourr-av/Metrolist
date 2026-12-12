package com.metrolist.shared.ui.apple

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppleArtworkEdgeMaskTest {
    @Test
    fun albumMaskKeepsTheTopOpaqueAndOnlyFadesTheBottom() {
        val stops = splitArtworkEdgeMaskStops(0f, 0.8f, fadeTop = false)
        assertEquals(0f to 1f, stops.first())
        assertEquals(0.8f to 1f, stops[1])
        assertEquals(1f to 0f, stops.last())
        assertTrue(stops.zipWithNext().all { (a, b) -> a.first < b.first })
        assertTrue(stops.zipWithNext().all { (a, b) -> a.second >= b.second })
    }

    @Test
    fun maskHasTransparentEdgesAndAnUnmodifiedCentre() {
        val stops = splitArtworkEdgeMaskStops(64f / 360f, 1f - 28f / 360f)
        assertEquals(0f to 0f, stops.first())
        assertEquals(1f to 0f, stops.last())
        assertEquals(1f, stops[16].second)
        assertEquals(1f, stops[17].second)
        assertTrue(stops.zipWithNext().all { (a, b) -> a.first < b.first })
        assertTrue(stops.all { (y, alpha) -> y in 0f..1f && alpha in 0f..1f })
    }

    @Test
    fun transitionsHaveGentleEndsRatherThanASuddenSlopeChange() {
        val stops = splitArtworkEdgeMaskStops(0.2f, 0.9f)
        assertTrue(stops[1].second < 0.02f)
        assertTrue(stops[15].second > 0.98f)
        assertEquals(0.5f, stops[8].second)
        assertTrue(stops.take(17).zipWithNext().all { (a, b) -> a.second <= b.second })
        assertTrue(stops.drop(17).zipWithNext().all { (a, b) -> a.second >= b.second })
    }
}
