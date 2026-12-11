package com.metrolist.shared.ui.apple

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppleArtistAudienceTest {
    @Test
    fun formatsWholeCountsInMillions() {
        assertEquals("94.21", artistMonthlyListenersInMillions("94,210,000"))
        assertEquals("94.21", artistMonthlyListenersInMillions("94.210.000"))
        assertEquals("94.21", artistMonthlyListenersInMillions("94\u00a0210\u00a0000"))
        assertEquals("12.35", artistMonthlyListenersInMillions("1,23,45,678"))
        assertEquals("1", artistMonthlyListenersInMillions("1000000"))
        assertEquals("0", artistMonthlyListenersInMillions("0"))
    }

    @Test
    fun formatsCompactCountsWithoutInventingPrecision() {
        assertEquals("94.2", artistMonthlyListenersInMillions("94.2M monthly listeners"))
        assertEquals("94.2", artistMonthlyListenersInMillions("94,2 M monthly audience"))
        assertEquals("0.85", artistMonthlyListenersInMillions("850K"))
        assertEquals("1200", artistMonthlyListenersInMillions("1.2B"))
        assertEquals("<0.01", artistMonthlyListenersInMillions("1200"))
    }

    @Test
    fun missingAndUnknownCountsStayUnformatted() {
        assertNull(artistMonthlyListenersInMillions(null))
        assertNull(artistMonthlyListenersInMillions(""))
        assertNull(artistMonthlyListenersInMillions("unavailable"))
        assertNull(artistMonthlyListenersInMillions("12 unusualUnits"))
        assertNull(artistMonthlyListenersInMillions("12,34,56"))
        assertNull(artistMonthlyListenersInMillions("-100"))
        assertNull(artistMonthlyListenersInMillions("1.234M"))
    }
}
