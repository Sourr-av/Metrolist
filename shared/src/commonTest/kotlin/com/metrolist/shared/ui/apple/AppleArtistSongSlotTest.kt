package com.metrolist.shared.ui.apple

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class AppleArtistSongSlotTest {
    @Test
    fun normalTextReservesArtworkAndEqualRowPadding() {
        assertEquals(66.dp, artistSongSlotHeight(21.25.dp, 16.25.dp))
    }

    @Test
    fun largeTextExpandsTheSharedSlotForEveryColumn() {
        assertEquals(99.5.dp, artistSongSlotHeight(42.5.dp, 32.5.dp))
        assertEquals(204.5.dp, artistSongSlotHeight(100.dp, 80.dp))
    }
}
