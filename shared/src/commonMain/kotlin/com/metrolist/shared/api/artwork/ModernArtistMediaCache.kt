package com.metrolist.shared.api.artwork

import kotlin.time.Clock

/** Small runtime-only cache; duplicate identities coalesce without blocking other artists. */
internal class ModernArtistMediaCache(private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }) {
    private val cache = ModernArtistRequestCache<ModernArtistPhotoLookup>(now)

    suspend fun getOrLoad(key: List<String>, artistName: String, load: suspend () -> ModernArtistPhotoLookup): ModernArtistPhotoLookup {
        val result = cache.getOrLoad(key, cacheIf = { lookup ->
            val artwork = lookup.artwork
            lookup.stage != "persistent_identity" && artwork?.appleArtistId != null && modernAppleArtistNamesMatch(artistName, artwork.appleArtistName) &&
                ((artwork.imageUrl != null && (artwork.imageWidth ?: 0) > 0 && (artwork.imageHeight ?: 0) > 0) || artwork.videoUrl != null) &&
                artwork.videoStatus !in setOf("error", "timeout", "unresolved")
        }, load = load)
        return result.value.copy(cacheHit = result.cacheHit)
    }

    suspend fun photoFor(sourceId: String, name: String, country: String, language: String): ModernArtistPhotoLookup? =
        cache.find { key, lookup ->
            key.take(4) == listOf(sourceId, modernAppleArtistName(name), country, language) && modernArtistProfileUrl(lookup, name) != null
        }

    suspend fun clear() = cache.clear()
}
