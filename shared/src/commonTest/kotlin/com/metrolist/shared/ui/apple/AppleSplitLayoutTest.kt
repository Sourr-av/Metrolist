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
}
