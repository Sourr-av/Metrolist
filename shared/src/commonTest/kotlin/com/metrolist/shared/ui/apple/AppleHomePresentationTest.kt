package com.metrolist.shared.ui.apple

import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.screens.HomeShelf
import com.metrolist.shared.ui.screens.HomeShelfStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppleHomePresentationTest {
    private val searchesTitle = "From recent searches"
    private val song = SongItem("song", "Real song", null, emptyList(), null)
    private val album = AlbumItem("album", "Real album", null, emptyList())
    private fun shelf(key: String, style: HomeShelfStyle = HomeShelfStyle.CAROUSEL) =
        HomeShelf(key, key, listOf(song), style)

    @Test
    fun featuredThenRecommendationsAndListenAgainWithoutInventingContent() {
        val quick = shelf("quick_picks")
        val recent = shelf("keep_listening")
        val featured = shelf("editorial").copy(items = listOf(album))
        val speed = shelf("speed_dial", HomeShelfStyle.SPEED_DIAL)
        val result = appleHomeShelfOrder(listOf(speed, quick, recent, featured), searchesTitle)
        assertEquals(listOf(featured, quick, recent), result)
        assertEquals(featured.items, result.first().items)
        assertEquals("keep_listening", result[2].title)
    }

    @Test
    fun sparseAndEmptyFeedsDoNotGenerateFakeCards() {
        val quick = shelf("quick_picks")
        assertEquals(listOf(quick), appleHomeShelfOrder(listOf(quick), searchesTitle))
        assertTrue(appleHomeShelfOrder(emptyList(), searchesTitle).isEmpty())
        assertTrue(appleHomeShelfOrder(listOf(shelf("empty").copy(items = emptyList())), searchesTitle).isEmpty())
    }

    @Test
    fun albumBearingListenAgainAppearsOnceAfterOtherShelves() {
        val recent = shelf("keep_listening").copy(items = listOf(album))
        val a = shelf("a")
        val b = shelf("b")
        assertEquals(listOf(a, b, recent), appleHomeShelfOrder(listOf(a, recent, b), searchesTitle))
    }

    @Test
    fun recentSearchesLeadEvenWhenListenAgainContainsAlbums() {
        val recent = shelf("keep_listening").copy(items = listOf(album))
        val search = shelf("server_section").copy(title = searchesTitle)
        val quick = shelf("quick_picks")
        assertEquals(listOf(search, quick, recent), appleHomeShelfOrder(listOf(recent, quick, search), searchesTitle))
    }

    @Test
    fun localizedSearchContextLeadsAndApiListenAgainStaysLast() {
        val title = "Recherches récentes"
        val search = shelf("context").copy(label = title)
        val recent = shelf("server_recent").copy(browseId = "FEmusic_listen_again")
        val other = shelf("other")
        assertEquals(listOf(search, other, recent), appleHomeShelfOrder(listOf(recent, other, search), title))
        assertEquals(listOf(recent), appleHomeShelfOrder(listOf(recent), title))
    }

}
