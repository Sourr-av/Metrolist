package com.metrolist.shared.api.artwork

import com.metrolist.shared.network.readTextLimited
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.http.URLBuilder
import io.ktor.http.isSuccess
import io.ktor.http.encodedPath
import io.ktor.http.takeFrom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.*
import kotlin.time.Clock

/** A real Apple artist-header PNG, not a generated font or album-art substitute. */
data class ModernArtistLogo(val url: String, val width: Int, val height: Int)

/** Separate from hero loading: slow/missing wordmarks must never hold up photo/video playback. */
internal class ModernArtistLogoLookup(private val client: HttpClient) {
    private val mutex = Mutex()
    private val cache = linkedMapOf<List<String>, Pair<Long, ModernArtistLogo?>>()

    suspend fun load(artistId: Long, name: String, storefront: String): ModernArtistLogo? {
        if (artistId <= 0 || name.isBlank() || !Regex("[a-z]{2}").matches(storefront)) return null
        val key = listOf(artistId.toString(), modernAppleArtistName(name), storefront)
        return mutex.withLock {
            val now = Clock.System.now().toEpochMilliseconds()
            cache[key]?.takeIf { now - it.first < 15 * 60 * 1000L }?.let { return@withLock it.second }
            try {
                val response = withTimeout(8_000L) {
                    client.prepareGet("https://music.apple.com/$storefront/artist/$artistId") {
                        header("Accept", "text/html")
                    }.readTextLimited(4 * 1024 * 1024)
                }
                if (!response.status.isSuccess()) return@withLock null
                val logo = response.body?.let { parseModernArtistLogo(it, artistId, storefront) }
                cache[key] = now to logo
                while (cache.size > 100) cache.remove(cache.keys.first())
                logo
            } catch (_: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Never log page payloads, token-bearing URLs or raw exceptions.
                null
            }
        }
    }

    suspend fun clear() = mutex.withLock { cache.clear() }
}

/** Unsupported HTML/schema or an unrelated embedded resource fails closed to the ordinary title. */
internal fun parseModernArtistLogo(html: String, artistId: Long, storefront: String): ModernArtistLogo? {
    if (artistId <= 0 || !Regex("[a-z]{2}").matches(storefront)) return null
    val script = Regex("""<script\b[^>]*\bid=["']serialized-server-data["'][^>]*>(.*?)</script\s*>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)?.groupValues?.get(1) ?: return null
    val root = try { Json.parseToJsonElement(script) } catch (_: Exception) { return null }
    val blocks = (root as? JsonObject)?.get("data") as? JsonArray ?: root as? JsonArray ?: return null
    fun JsonObject.text(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull
    fun JsonObject.matchesArtist(): Boolean {
        val ids = get("identifiers") as? JsonObject ?: return false
        return text("kind") == "artist" && ids.text("storeAdamID") == artistId.toString()
    }
    val pages = blocks.filterIsInstance<JsonObject>().filter { block ->
        val intent = block["intent"] as? JsonObject
        val descriptor = intent?.get("contentDescriptor") as? JsonObject
        val locale = descriptor?.get("locale") as? JsonObject
        intent?.text("\$kind") == "ArtistDetailPageIntent" && descriptor?.matchesArtist() == true &&
            (locale?.text("storefront")?.let { it == storefront } != false)
    }
    val page = pages.singleOrNull()?.get("data") as? JsonObject ?: return null
    val sections = page["sections"] as? JsonArray ?: return null
    val headers = sections.filterIsInstance<JsonObject>().filter { it.text("itemKind") == "artistDetailHeader" }
        .flatMap { (it["items"] as? JsonArray).orEmpty() }.filterIsInstance<JsonObject>()
        .filter { it.text("id") == artistId.toString() && (it["contentDescriptor"] as? JsonObject)?.matchesArtist() == true }
    val header = headers.singleOrNull() ?: return null
    val logo = header["artistLogo"] as? JsonObject ?: return null
    val image = logo["dictionary"] as? JsonObject ?: return null
    val width = image.text("width")?.toIntOrNull()?.takeIf { it in 1..16384 } ?: return null
    val height = image.text("height")?.toIntOrNull()?.takeIf { it in 1..16384 } ?: return null
    val crop = logo.text("cropStyle")?.takeIf { Regex("[a-zA-Z0-9-]{1,16}").matches(it) } ?: "bb"
    val template = image.text("url") ?: return null
    val url = template.replace("{w}", width.toString()).replace("{h}", height.toString())
        .replace("{c}", crop).replace("{f}", "png")
    if ('{' in url || '}' in url || !isTrustedAnimatedArtworkUrl(url)) return null
    val parsed = try { URLBuilder().takeFrom(url) } catch (_: Exception) { return null }
    if (!parsed.host.lowercase().endsWith(".mzstatic.com") ||
        !parsed.encodedPath.startsWith("/image/thumb/") || !parsed.encodedPath.endsWith(".png")) return null
    return ModernArtistLogo(url, width, height)
}
