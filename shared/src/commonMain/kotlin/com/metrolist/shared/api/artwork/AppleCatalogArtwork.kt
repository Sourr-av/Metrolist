package com.metrolist.shared.api.artwork

import com.metrolist.shared.network.readTextLimited
import io.ktor.client.HttpClient
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock

/** Source metadata only; playback IDs and saved YouTube thumbnails are never replaced. */
data class AppleCatalogArtworkQuery(
    val title: String,
    val artist: String,
    val album: String? = null,
    val isAlbum: Boolean = false,
)

/** Bounded, single-flight still-art lookup, independent of animated-cover preferences. */
internal class AppleCatalogArtwork(private val client: HttpClient) {
    private class Entry {
        val lock = Mutex()
        var loadedAt: Long? = null
        var url: String? = null
    }
    private val entries = linkedMapOf<List<String>, Entry>()
    private val lock = Mutex()
    private val permits = Semaphore(3)
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun lookup(query: AppleCatalogArtworkQuery, country: String): String? {
        if (catalogName(query.title).isBlank() || query.artist.isBlank() || country.isBlank() ||
            query.title.length > 500 || query.artist.length > 500 || (query.album?.length ?: 0) > 500) return null
        val key = listOf(query.title, query.artist, query.album.orEmpty(), query.isAlbum.toString(), country)
        val entry = lock.withLock { entries.getOrPut(key) { Entry() } }
        return entry.lock.withLock {
            val now = Clock.System.now().toEpochMilliseconds()
            val ttl = if (entry.url == null) 60_000L else 24 * 60 * 60_000L
            if (entry.loadedAt?.let { now - it < ttl } == true) return@withLock entry.url
            val url = permits.withPermit { search(query, country) }
            entry.url = url
            entry.loadedAt = now
            lock.withLock {
                val evictable = entries.filter { it.value !== entry && !it.value.lock.isLocked }.keys.iterator()
                while (entries.size > 200 && evictable.hasNext()) entries.remove(evictable.next())
            }
            url
        }
    }

    suspend fun clear() = lock.withLock { entries.clear() }

    private suspend fun search(query: AppleCatalogArtworkQuery, country: String): String? {
        return try {
            val response = withTimeout(8_000L) {
                client.prepareGet("https://itunes.apple.com/search") {
                    parameter("term", "${query.artist} ${query.title}")
                    parameter("entity", if (query.isAlbum) "album" else "song")
                    parameter("country", country)
                    parameter("limit", 50)
                }.readTextLimited(1024 * 1024)
            }
            val body = response.body
            if (!response.status.isSuccess() || body.isNullOrBlank()) return null
            val candidates = json.decodeFromString<CatalogResponse>(body).results.filter { item ->
                modernAppleArtistNamesMatch(query.artist, item.artistName) &&
                    catalogName(query.title) == catalogName(if (query.isAlbum) item.collectionName else item.trackName) &&
                    (query.isAlbum || query.album.isNullOrBlank() || catalogName(query.album) == catalogName(item.collectionName))
            }.filter { it.collectionId != null && it.artworkUrl100 != null }
                .distinctBy { it.collectionId }
            // Multiple releases without enough metadata are ambiguous; keep the source artwork.
            candidates.singleOrNull()?.artworkUrl100?.takeIf(::isTrustedAnimatedArtworkUrl)
                ?.replace(Regex("/\\d+x\\d+bb(?=[.-])"), "/1200x1200bb")
        } catch (_: TimeoutCancellationException) {
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }
}

private fun catalogName(value: String?): String = modernAppleArtistName(value.orEmpty()).filter(Char::isLetterOrDigit)

@Serializable
private data class CatalogResponse(val results: List<CatalogResult> = emptyList())

@Serializable
private data class CatalogResult(
    val artistName: String = "",
    val trackName: String = "",
    val collectionName: String = "",
    val collectionId: Long? = null,
    val artworkUrl100: String? = null,
)
