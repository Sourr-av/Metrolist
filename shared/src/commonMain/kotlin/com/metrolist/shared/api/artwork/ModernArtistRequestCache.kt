package com.metrolist.shared.api.artwork

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/** Coalesces each identity separately. Network work never holds the cache-wide lock. */
internal class ModernArtistRequestCache<T>(private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }) {
    private data class Cached<T>(val value: T, val loadedAt: Long)
    private class Entry<T> {
        val lock = Mutex()
        var cached: Cached<T>? = null
        var users = 0
    }
    data class Result<T>(val value: T, val cacheHit: Boolean)

    private val lock = Mutex()
    private val entries = linkedMapOf<List<String>, Entry<T>>()
    private val lifetime = 15 * 60 * 1000L

    suspend fun getOrLoad(key: List<String>, cacheIf: (T) -> Boolean, load: suspend () -> T): Result<T> {
        val entry = lock.withLock { entries.getOrPut(key) { Entry() }.also { it.users++ } }
        try {
            return entry.lock.withLock {
                val cached = lock.withLock { entry.cached?.takeIf { now() - it.loadedAt < lifetime } }
                if (cached != null) return@withLock Result(cached.value, true)
                val result = load()
                lock.withLock {
                    // A clear during IO must not repopulate the cleared cache.
                    if (entries[key] === entry) entry.cached = if (cacheIf(result)) Cached(result, now()) else null
                }
                Result(result, false)
            }
        } finally {
            withContext(NonCancellable) {
                lock.withLock {
                    entry.users--
                    if (entries[key] === entry && entry.users == 0 && entry.cached == null) entries.remove(key)
                    val removable = entries.filter { it.value.users == 0 }.keys.iterator()
                    while (entries.size > 100 && removable.hasNext()) entries.remove(removable.next())
                }
            }
        }
    }

    suspend fun find(predicate: (List<String>, T) -> Boolean): T? = lock.withLock {
        entries.entries.firstNotNullOfOrNull { (key, entry) ->
            entry.cached?.takeIf { now() - it.loadedAt < lifetime && predicate(key, it.value) }?.value
        }
    }

    suspend fun clear() = lock.withLock { entries.clear() }
}
