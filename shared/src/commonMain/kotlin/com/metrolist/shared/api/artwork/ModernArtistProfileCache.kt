package com.metrolist.shared.api.artwork

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlin.time.Clock

/** Profile lookups never hold the hero cache lock; duplicate visible cards share an entry. */
internal class ModernArtistProfileCache(private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }) {
    private class Entry {
        val lock = Mutex()
        var result: ModernArtistPhotoLookup? = null
        var loadedAt = 0L
    }
    private val lock = Mutex()
    private val permits = Semaphore(3)
    private val entries = linkedMapOf<List<String>, Entry>()

    suspend fun getOrLoad(key: List<String>, load: suspend () -> ModernArtistPhotoLookup): ModernArtistPhotoLookup {
        val entry = lock.withLock { entries.getOrPut(key) { Entry() } }
        return entry.lock.withLock {
            val cached = entry.result
            val lifetime = if (cached?.artwork?.imageUrl != null) 15 * 60 * 1000L else 60 * 1000L
            if (cached != null && now() - entry.loadedAt < lifetime) return@withLock cached
            val result = permits.withPermit { load() }
            entry.result = result
            entry.loadedAt = now()
            lock.withLock {
                val evictable = entries.filter { it.value !== entry && !it.value.lock.isLocked }.keys.iterator()
                while (entries.size > 200 && evictable.hasNext()) entries.remove(evictable.next())
            }
            result
        }
    }

    suspend fun clear() = lock.withLock { entries.clear() }
}

internal fun modernArtistProfileUrl(lookup: ModernArtistPhotoLookup, name: String): String? {
    val art = lookup.artwork ?: return null
    if ((art.appleArtistId ?: 0) <= 0 || !modernAppleArtistNamesMatch(name, art.appleArtistName) ||
        (art.imageWidth ?: 0) <= 0 || (art.imageHeight ?: 0) <= 0) return null
    return (art.profileImageUrl ?: art.imageUrl)?.takeIf(::isTrustedAnimatedArtworkUrl)
}
