package com.metrolist.shared.ui.apple

import androidx.compose.ui.graphics.ImageBitmap
import kotlin.test.Test
import kotlin.test.assertSame
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class ApplePlayerArtworkFrameTest {
    private fun frame(url: String): PlayerArtworkFrame {
        val image = ImageBitmap(2, 2)
        return PlayerArtworkFrame(url, image, image)
    }

    @Test
    fun pendingSkipNeverDisplaysADifferentSongsArtwork() {
        val previous = frame("old")
        assertNull(playerFrameForDisplay("new", PlayerArtworkLoad("new"), previous))
        assertNull(playerFrameForDisplay("new", PlayerArtworkLoad("old", previous), previous))
    }

    @Test
    fun previewMayUpgradeButLatePreviewCannotReplaceHighResolutionOrAnotherTrack() {
        assertTrue(playerArtworkCanPublish("current", "current", 0, 1))
        assertTrue(playerArtworkCanPublish("current", "current", 1, 2))
        assertFalse(playerArtworkCanPublish("current", "current", 2, 1))
        assertFalse(playerArtworkCanPublish("current", "previous", 0, 2))
        val preview = frame("current")
        assertSame(preview, playerFrameForDisplay("current", PlayerArtworkLoad("current", preview), null))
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
