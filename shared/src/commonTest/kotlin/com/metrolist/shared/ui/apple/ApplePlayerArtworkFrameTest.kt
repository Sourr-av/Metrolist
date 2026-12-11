package com.metrolist.shared.ui.apple

import androidx.compose.ui.graphics.ImageBitmap
import kotlin.test.Test
import kotlin.test.assertSame
import kotlin.test.assertNull

class ApplePlayerArtworkFrameTest {
    private fun frame(url: String): PlayerArtworkFrame {
        val image = ImageBitmap(2, 2)
        return PlayerArtworkFrame(url, image, image)
    }

    @Test
    fun pendingSkipKeepsOneCoherentPreviousPair() {
        val previous = frame("old")
        assertSame(previous, playerFrameForDisplay("new", PlayerArtworkLoad("new"), previous))
        assertSame(previous, playerFrameForDisplay("new", PlayerArtworkLoad("old", previous), previous))
    }

    @Test
    fun readyPairCommitsTogetherAndFailureDoesNotKeepStaleArtworkForever() {
        val previous = frame("old")
        val ready = frame("new")
        assertSame(ready, playerFrameForDisplay("new", PlayerArtworkLoad("new", ready), previous))
        assertNull(playerFrameForDisplay("new", PlayerArtworkLoad("new", failed = true), previous))
        assertNull(playerFrameForDisplay(null, PlayerArtworkLoad(null), previous))
    }
}
