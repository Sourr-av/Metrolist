package com.metrolist.shared.api.artwork

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModernArtistProfileCacheTest {
    private fun found(name: String = "Artist", width: Int = 1200) = ModernArtistPhotoLookup(
        artwork = ArtistArtworkResult("https://is1-ssl.mzstatic.com/image/thumb/profile/1200x1200.webp", null,
            appleArtistId = 42L, appleArtistName = name, imageWidth = width, imageHeight = 1200),
        reason = "metadata_loaded")

    @Test
    fun concurrentCardsReuseTheSameProfileLookup() = runTest {
        val cache = ModernArtistProfileCache { 0L }
        var calls = 0
        List(4) { async { cache.getOrLoad(listOf("source", "artist", "in")) { calls++; delay(10); found() } } }.awaitAll()
        assertEquals(1, calls)
    }

    @Test
    fun limitsDistinctLookupsToThreeAtATime() = runTest {
        val cache = ModernArtistProfileCache { 0L }
        var active = 0
        var maximum = 0
        List(8) { index -> async {
            cache.getOrLoad(listOf("$index")) {
                active++; maximum = maxOf(maximum, active); delay(10); active--; found()
            }
        } }.awaitAll()
        assertTrue(maximum <= 3)
    }

    @Test
    fun missingProfilesExpireSoonAndKeysKeepIdentitiesSeparate() = runTest {
        var now = 0L
        var calls = 0
        val cache = ModernArtistProfileCache { now }
        suspend fun load() = ModernArtistPhotoLookup().also { calls++ }
        repeat(2) { cache.getOrLoad(listOf("source1", "artist", "in"), ::load) }
        assertEquals(1, calls)
        cache.getOrLoad(listOf("source2", "artist", "in"), ::load)
        cache.getOrLoad(listOf("source1", "artist", "us"), ::load)
        assertEquals(3, calls)
        now = 60_000L
        cache.getOrLoad(listOf("source1", "artist", "in"), ::load)
        assertEquals(4, calls)
        cache.clear()
        cache.getOrLoad(listOf("source1", "artist", "in"), ::load)
        assertEquals(5, calls)
    }

    @Test
    fun profileSelectionRequiresNameIdentityDimensionsAndTrustedUrl() {
        assertEquals(found().artwork?.imageUrl, modernArtistProfileUrl(found(), "Artist"))
        assertNull(modernArtistProfileUrl(found("Other Artist"), "Artist"))
        assertNull(modernArtistProfileUrl(found(width = 0), "Artist"))
        assertNull(modernArtistProfileUrl(found().copy(artwork = found().artwork?.copy(appleArtistId = null)), "Artist"))
        assertNull(modernArtistProfileUrl(found().copy(artwork = found().artwork?.copy(imageUrl = "https://example.invalid/photo")), "Artist"))
    }
}
