package com.metrolist.shared.api.artwork

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ModernArtistMediaCacheTest {
    private fun found(name: String = "Artist", status: String = "resolved") = ModernArtistPhotoLookup(
        artwork = ArtistArtworkResult("https://example.invalid/photo", "https://example.invalid/video",
            appleArtistId = 1L, appleArtistName = name, imageWidth = 100, imageHeight = 100, videoStatus = status),
        stage = "artist_metadata", reason = "metadata_loaded")

    @Test
    fun warmLookupReusesVerifiedResultUntilExpiry() = runTest {
        var now = 0L
        val cache = ModernArtistMediaCache { now }
        var calls = 0
        suspend fun load() = found().also { calls++ }
        assertFalse(cache.getOrLoad(listOf("artist", "in", "video"), "Artist", ::load).cacheHit)
        assertTrue(cache.getOrLoad(listOf("artist", "in", "video"), "Artist", ::load).cacheHit)
        assertEquals(1, calls)
        now = 15 * 60 * 1000L
        assertFalse(cache.getOrLoad(listOf("artist", "in", "video"), "Artist", ::load).cacheHit)
        assertEquals(2, calls)
    }

    @Test
    fun settingsKeysAndClearInvalidateReuse() = runTest {
        val cache = ModernArtistMediaCache { 0L }
        var calls = 0
        suspend fun load() = found().also { calls++ }
        for (key in listOf(listOf("in", "photo"), listOf("in", "video"), listOf("us", "video"))) {
            assertFalse(cache.getOrLoad(key, "Artist", ::load).cacheHit)
        }
        cache.clear()
        assertFalse(cache.getOrLoad(listOf("us", "video"), "Artist", ::load).cacheHit)
        assertEquals(4, calls)
    }

    @Test
    fun missingMismatchedAndVideoErrorResultsAreNotCached() = runTest {
        for (result in listOf(ModernArtistPhotoLookup(), found("Other Artist"), found(status = "error"))) {
            val cache = ModernArtistMediaCache { 0L }
            var calls = 0
            repeat(2) { cache.getOrLoad(listOf("artist"), "Artist") { calls++; result } }
            assertEquals(2, calls)
        }
    }

    @Test
    fun concurrentDuplicateRequestsShareFirstCompletedLookup() = runTest {
        val cache = ModernArtistMediaCache { 0L }
        var calls = 0
        val results = List(3) { async {
            cache.getOrLoad(listOf("artist"), "Artist") { calls++; delay(10); found() }
        } }.awaitAll()
        assertEquals(1, calls)
        assertEquals(2, results.count { it.cacheHit })
    }
}
