package com.metrolist.shared.api.artwork

import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ModernArtistCatalogMatchTest {
    private val ids = listOf(11L, 22L, 33L)
    private val references = listOf("First Song", "Second Song", "Third Song")

    @Test
    fun choosesOnlyCandidateWithAtLeastTwoDistinctTrackMatchesRegardlessOfOrder() {
        val catalogs = mapOf(11L to listOf("Unrelated"), 22L to listOf("First Song", "Second Song"), 33L to listOf("Third Song"))
        for (order in listOf(ids, ids.reversed())) {
            val result = selectModernArtistByCatalog(references, order, catalogs)
            assertEquals(22L, result.artistId)
            assertEquals("catalog_unique_match", result.reason)
            assertEquals(mapOf(11L to 0, 22L to 2, 33L to 1), result.scores)
        }
    }

    @Test
    fun rejectsEqualTopScores() {
        val result = selectModernArtistByCatalog(references, ids,
            mapOf(11L to references.take(2), 22L to references.take(2), 33L to emptyList()))
        assertNull(result.artistId)
        assertEquals("catalog_ambiguous", result.reason)
    }

    @Test
    fun choosesUniqueHighestScoreEvenWhenOtherCandidatesQualify() {
        // Synthetic titles reproduce the reported 9-versus-4 score pattern, not downloaded catalogs.
        val tracks = (1..21).map { "Track $it" }
        val candidateIds = listOf(11L, 22L, 33L, 44L, 55L, 66L)
        val catalogs = candidateIds.associateWith { id -> when (id) {
            11L -> tracks.take(9)
            55L -> tracks.take(4)
            else -> emptyList()
        } }
        for (order in listOf(candidateIds, candidateIds.reversed())) {
            val result = selectModernArtistByCatalog(tracks, order, catalogs)
            assertEquals(11L, result.artistId)
            assertEquals("catalog_top_match", result.reason)
            assertEquals(9, result.scores[11L])
            assertEquals(4, result.scores[55L])
        }
    }

    @Test
    fun duplicatesAndCaseVariantsDoNotCountAsTwoSongs() {
        val result = selectModernArtistByCatalog(references, ids,
            mapOf(11L to listOf("FIRST SONG", "First Song"), 22L to emptyList(), 33L to emptyList()))
        assertNull(result.artistId)
        assertEquals(1, result.scores[11L])
        assertEquals("catalog_no_match", result.reason)
    }

    @Test
    fun rejectsInsufficientReferencesAndMissingCandidateResponses() {
        val catalogs = mapOf(11L to references)
        assertEquals("insufficient_reference_tracks",
            selectModernArtistByCatalog(listOf("First Song", " FIRST SONG "), ids, catalogs).reason)
        val incomplete = selectModernArtistByCatalog(references, ids, catalogs)
        assertNull(incomplete.artistId)
        assertEquals("incomplete_candidate_catalogs", incomplete.reason)
    }

    @Test
    fun neverTruncatesAnOversizedCandidateSetToChooseAWinner() {
        val result = selectModernArtistByCatalog(references, (1L..9L).toList(), mapOf(1L to references))
        assertNull(result.artistId)
        assertEquals("too_many_candidates", result.reason)
    }

    @Test
    fun matchingIsExactAfterCaseDiacriticAndWhitespaceNormalization() {
        val result = selectModernArtistByCatalog(listOf("Café Song", "Second   Song"), listOf(11L, 22L),
            mapOf(11L to listOf("CAFE SONG", "second song"), 22L to listOf("Café Song (Live)", "Second Song - Remix")))
        assertEquals(11L, result.artistId)
        assertEquals(0, result.scores[22L])
    }

    @Test
    fun referencesExcludeUnlinkedSongsAndRelatedArtists() {
        fun song(id: String, title: String, linkedId: String?) = SongItem(
            id = id, title = title, thumbnail = null, artists = listOf(ArtistTiny(linkedId, "Same Name")), album = null)
        val result = modernArtistReferenceTitles("target", mapOf(
            "songs" to listOf(song("a", "B", "target"), song("b", "A", "target"), song("c", "B", "target"),
                song("d", "Not linked", null), song("e", "Other artist", "other")),
            "related" to listOf(ArtistItem("other", "Same Name", null)),
        ))
        assertEquals(listOf("A", "B"), result)
    }
    @Test
    fun largeNameSetNeedsTwoDistinctTitleLinksAndRejectsCompetingIdentities() {
        val candidates = (1L..23L).toList()
        val evidence = mapOf("First Song" to setOf(11L), "Second Song" to setOf(11L), "Third Song" to setOf(22L, 99L))
        assertEquals(11L, selectModernArtistBySearchEvidence(candidates, evidence).artistId)
        assertNull(selectModernArtistBySearchEvidence(candidates,
            mapOf("First Song" to setOf(11L), " FIRST SONG " to setOf(11L))).artistId)
        val ambiguous = selectModernArtistBySearchEvidence(candidates,
            mapOf("First Song" to setOf(11L, 22L), "Second Song" to setOf(11L, 22L), "Third Song" to setOf(11L)))
        assertNull(ambiguous.artistId)
        assertEquals("track_search_ambiguous", ambiguous.reason)
        assertNull(selectModernArtistBySearchEvidence(candidates,
            mapOf("First Song" to setOf(99L), "Second Song" to setOf(99L))).artistId)
    }

}
