package com.metrolist.shared.ui.apple

import com.metrolist.shared.model.*
import com.metrolist.shared.viewmodels.SearchViewModel.SearchUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppleSearchPresentationTest {
    private val artist = ArtistItem("artist", "Artist", null)
    private val song = SongItem("song", "Song", null, emptyList(), null)

    @Test
    fun summaryRowsKeepSourceRankAndDeduplicateAcrossShelves() {
        val state = SearchUiState(searchSummary = SearchSummaryPage(listOf(
            SearchSummary("Top", listOf(artist, song), isTopResult = true),
            SearchSummary("Songs", listOf(song)),
        )))
        assertEquals(listOf(artist, song), modernSearchResultItems(state))
    }

    @Test
    fun differentItemKindsWithSameIdAreNotLost() {
        val artistWithSameId = artist.copy(id = song.id)
        val state = SearchUiState(searchSummary = SearchSummaryPage(listOf(SearchSummary("Top", listOf(song, artistWithSameId)))))
        assertEquals(listOf(song, artistWithSameId), modernSearchResultItems(state))
    }

    @Test
    fun selectedFilterNeverLeaksUnfilteredSummaryWhileLoading() {
        val state = SearchUiState(selectedFilter = SearchFilter.SONG,
            searchSummary = SearchSummaryPage(listOf(SearchSummary("Artists", listOf(artist)))))
        assertTrue(modernSearchResultItems(state).isEmpty())
        assertEquals(listOf(song), modernSearchResultItems(state.copy(filteredResults = SearchResultPage(listOf(song)))))
    }

    @Test
    fun realCategoryDestinationsKeepDistinctParamsAndSourceArtwork() {
        val pop = BrowseItem("genre", "Pop", "https://example.invalid/source.png", "pop")
        val rock = pop.copy(title = "Rock", params = "rock")
        val page = BrowsePageData(sections = listOf(HomeSection("Categories", listOf(pop, song, pop, rock))))
        assertEquals(listOf(pop, rock), modernSearchCategoryItems(page))
    }
}
