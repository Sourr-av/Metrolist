package com.metrolist.shared.api.artwork

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/** Small runtime-only cache. Serialises modern lookups so duplicate requests reuse the first result. */
internal class ModernArtistMediaCache(private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }) {
    private val mutex = Mutex()
    private val entries = linkedMapOf<List<String>, Pair<Long, ModernArtistPhotoLookup>>()

    suspend fun getOrLoad(key: List<String>, artistName: String, load: suspend () -> ModernArtistPhotoLookup): ModernArtistPhotoLookup = mutex.withLock {
        entries[key]?.takeIf { now() - it.first < 15 * 60 * 1000L }?.let { return@withLock it.second.copy(cacheHit = true) }
        entries.remove(key)
        val result = load()
        val artwork = result.artwork
        if (artwork?.appleArtistId != null && modernAppleArtistNamesMatch(artistName, artwork.appleArtistName) &&
            ((artwork.imageUrl != null && (artwork.imageWidth ?: 0) > 0 && (artwork.imageHeight ?: 0) > 0) || artwork.videoUrl != null) &&
            artwork.videoStatus !in setOf("error", "timeout", "unresolved")) {
            entries[key] = now() to result
            while (entries.size > 100) entries.remove(entries.keys.first())
        }
        result
    }

    suspend fun photoFor(sourceId: String, name: String, country: String, language: String): ModernArtistPhotoLookup? = mutex.withLock {
        entries.entries.firstOrNull { (key, cached) ->
            key.take(4) == listOf(sourceId, modernAppleArtistName(name), country, language) &&
                now() - cached.first < 15 * 60 * 1000L && modernArtistProfileUrl(cached.second, name) != null
        }?.value?.second
    }

    suspend fun clear() = mutex.withLock { entries.clear() }
}
