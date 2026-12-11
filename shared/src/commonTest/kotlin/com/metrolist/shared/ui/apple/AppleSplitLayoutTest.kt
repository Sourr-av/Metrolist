package com.metrolist.shared.ui.apple

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppleSplitLayoutTest {
    @Test
    fun fixedGapsReconstructTheDeclaredCentres() {
        with(ApplePlayerMetrics) {
            val utilities = BottomPadding.value + ActionsHeight.value / 2
            val volume = utilities + ActionsHeight.value / 2 + VolumeToActions.value + VolumeHeight.value / 2
            val transport = volume + VolumeHeight.value / 2 + TransportToVolume.value + TransportHeight.value / 2
            // The shared progress frame has a 16dp seek box followed by a 16sp time line.
            val seek = transport + TransportHeight.value / 2 + ProgressToTransport.value + 24
            val title = seek + 8 + TitleToProgress.value + 20 + 13
            assertEquals(66f, utilities)
            assertEquals(114f, volume)
            assertEquals(188f, transport)
            assertEquals(260f, seek)
            assertEquals(328f, title)
            assertTrue(listOf(BottomPadding, VolumeToActions, TransportToVolume, ProgressToTransport, TitleToProgress).all { it.value >= 0 })
        }
    }

    @Test
    fun compactRhythmApproximatesReferenceFractionsInASyntheticWindow() {
        // Arithmetic fixture only: NOT a measurement or hardcoded device size used by the UI.
        val windowHeight = 800f
        val navigationInset = 24f
        fun fraction(offset: Float) = (windowHeight - navigationInset - offset) / windowHeight
        with(ApplePlayerMetrics) {
            assertTrue(fraction(TitleCenter.value) in 0.55f..0.60f)
            assertTrue(fraction(SeekCenter.value) in 0.64f..0.66f)
            assertTrue(fraction(TransportCenter.value) in 0.73f..0.75f)
            assertTrue(fraction(VolumeCenter.value) in 0.82f..0.84f)
            assertTrue(fraction(UtilityCenter.value) in 0.88f..0.90f)
        }
    }
    @Test
    fun sharpSquareMovesDownWithOnlyFourPercentZoom() {
        val geometry = splitArtworkGeometry(360f, 800f)
        assertEquals(374.4f, geometry.size, 0.01f)
        assertEquals(436f, geometry.bottom, 0.01f)
        assertEquals(61.6f, geometry.top, 0.01f)
        val taller = splitArtworkGeometry(360f, 900f)
        assertEquals(geometry.size, taller.size)
        assertEquals(490.5f, taller.bottom, 0.01f)
    }

    @Test
    fun reflectedContinuationStartsWithTheSameBottomRow() {
        // Vertical reflection: at the top of tile 1 the source y is 1, exactly as at tile 0's bottom.
        fun sourceY(tile: Int, localY: Float) = if (tile % 2 == 0) localY else 1f - localY
        assertEquals(sourceY(0, 1f), sourceY(1, 0f))
        assertEquals(sourceY(1, 1f), sourceY(2, 0f))
        assertTrue(splitArtworkGeometry(800f, 360f).top >= 0f)
    }

}
