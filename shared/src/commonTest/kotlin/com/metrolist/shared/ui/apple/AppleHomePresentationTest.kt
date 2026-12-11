package com.metrolist.shared.ui.apple

import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.screens.HomeShelf
import com.metrolist.shared.ui.screens.HomeShelfStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppleHomePresentationTest {
    private val song = SongItem("song", "Real song", null, emptyList(), null)
    private val album = AlbumItem("album", "Real album", null, emptyList())
    private fun shelf(key: String, style: HomeShelfStyle = HomeShelfStyle.CAROUSEL) =
        HomeShelf(key, key, listOf(song), style)

    @Test
    fun featuredThenExistingRecentShelfWithoutInventingContent() {
        val quick = shelf("quick_picks")
        val recent = shelf("keep_listening")
        val featured = shelf("editorial").copy(items = listOf(album))
        val speed = shelf("speed_dial", HomeShelfStyle.SPEED_DIAL)
        val result = appleHomeShelfOrder(listOf(speed, quick, recent, featured))
        assertEquals(listOf(featured, recent, quick), result)
        assertEquals(featured.items, result.first().items)
        assertEquals("keep_listening", result[1].title)
    }

    @Test
    fun sparseAndEmptyFeedsDoNotGenerateFakeCards() {
        val quick = shelf("quick_picks")
        assertEquals(listOf(quick), appleHomeShelfOrder(listOf(quick)))
        assertTrue(appleHomeShelfOrder(emptyList()).isEmpty())
        assertTrue(appleHomeShelfOrder(listOf(shelf("empty").copy(items = emptyList()))).isEmpty())
    }

    @Test
    fun featuredRecentShelfAppearsOnceAndOtherShelvesKeepOrder() {
        val recent = shelf("keep_listening").copy(items = listOf(album))
        val a = shelf("a")
        val b = shelf("b")
        assertEquals(listOf(recent, a, b), appleHomeShelfOrder(listOf(a, recent, b)))
    }
}
