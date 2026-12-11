package com.metrolist.shared.viewmodels

import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.SearchSuggestions
import com.metrolist.shared.viewmodels.SearchViewModel.SearchUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class ModernSearchQueryStateTest {
    @Test
    fun eachEditClearsPreviousSuggestionsWithoutSubmittingAFullSearch() {
        val previous = SearchUiState(query = "dr", isQuerySubmitted = true, isSearching = true,
            searchSuggestions = SearchSuggestions(listOf("drake"), listOf(ArtistItem("artist", "Drake", null))))
        for (query in listOf("d", "dra", "", " ")) {
            val next = modernSearchQueryChangeState(previous, query)
            assertEquals(query, next.query)
            assertNull(next.searchSuggestions)
            assertFalse(next.isQuerySubmitted)
            assertFalse(next.isSearching)
        }
    }

    @Test
    fun previousLetterResponseIsRejectedAfterAnEdit() {
        val next = modernSearchQueryChangeState(SearchUiState(query = "dr"), "dra")
        assertFalse(isCurrentSearchRequest(next, "dr", submitted = false))
        assertFalse(isCurrentSearchRequest(next.copy(isQuerySubmitted = true), "dra", submitted = false))
    }
}
