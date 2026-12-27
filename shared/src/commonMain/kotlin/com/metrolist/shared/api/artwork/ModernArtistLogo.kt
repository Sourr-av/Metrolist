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
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.*

/** A real Apple artist-header PNG, not a generated font or album-art substitute. */
data class ModernArtistLogo(val url: String, val width: Int, val height: Int)

data class ModernArtistLogoResult(
    val logo: ModernArtistLogo? = null,
    val reason: String = "loader_unavailable",
    val httpStatus: Int? = null,
    val cacheHit: Boolean = false,
)

/** Separate from hero loading: slow/missing wordmarks must never hold up photo/video playback. */
internal class ModernArtistLogoLookup(private val client: HttpClient) {
    private val cache = ModernArtistRequestCache<ModernArtistLogoResult>()

    suspend fun load(artistId: Long, name: String, storefront: String): ModernArtistLogo? = loadResult(artistId, name, storefront).logo

    suspend fun loadResult(artistId: Long, name: String, storefront: String): ModernArtistLogoResult {
        if (artistId <= 0 || name.isBlank() || !Regex("[a-z]{2}").matches(storefront)) return ModernArtistLogoResult(reason = "invalid_identity")
        val key = listOf(artistId.toString(), modernAppleArtistName(name), storefront)
        val result = cache.getOrLoad(key, cacheIf = { it.logo != null }) {
            try {
                val response = withTimeout(8_000L) {
                    client.prepareGet("https://music.apple.com/$storefront/artist/$artistId") {
                        header("Accept", "text/html")
                    }.readTextLimited(4 * 1024 * 1024)
                }
                val body = response.body
                when {
                    !response.status.isSuccess() -> ModernArtistLogoResult(reason = "http_error", httpStatus = response.status.value)
                    body.isNullOrBlank() -> ModernArtistLogoResult(reason = "empty_response", httpStatus = response.status.value)
                    else -> inspectModernArtistLogo(body, artistId, storefront).copy(httpStatus = response.status.value)
                }
            } catch (_: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                ModernArtistLogoResult(reason = "lookup_timeout")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ModernArtistLogoResult(reason = "request_error")
            }
        }
        return result.value.copy(cacheHit = result.cacheHit)
    }

    suspend fun clear() = cache.clear()
}

/** Unsupported HTML/schema or an unrelated embedded resource fails closed to the ordinary title. */
internal fun parseModernArtistLogo(html: String, artistId: Long, storefront: String): ModernArtistLogo? =
    inspectModernArtistLogo(html, artistId, storefront).logo

internal fun inspectModernArtistLogo(html: String, artistId: Long, storefront: String): ModernArtistLogoResult {
    if (artistId <= 0 || !Regex("[a-z]{2}").matches(storefront)) return ModernArtistLogoResult(reason = "invalid_identity")
    val script = Regex("""<script\b[^>]*\bid=["']serialized-server-data["'][^>]*>(.*?)</script\s*>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)?.groupValues?.get(1) ?: return ModernArtistLogoResult(reason = "schema_unavailable")
    val root = try { Json.parseToJsonElement(script) } catch (_: Exception) { return ModernArtistLogoResult(reason = "malformed_json") }
    val blocks = (root as? JsonObject)?.get("data") as? JsonArray ?: root as? JsonArray ?: return ModernArtistLogoResult(reason = "unsupported_schema")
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
    val page = pages.singleOrNull()?.get("data") as? JsonObject ?: return ModernArtistLogoResult(reason = "unverified_page")
    val sections = page["sections"] as? JsonArray ?: return ModernArtistLogoResult(reason = "unsupported_schema")
    val headers = sections.filterIsInstance<JsonObject>().filter { it.text("itemKind") == "artistDetailHeader" }
        .flatMap { (it["items"] as? JsonArray).orEmpty() }.filterIsInstance<JsonObject>()
        .filter { it.text("id") == artistId.toString() && (it["contentDescriptor"] as? JsonObject)?.matchesArtist() == true }
    val header = headers.singleOrNull() ?: return ModernArtistLogoResult(reason = "unverified_header")
    val asset = header["artistLogo"]
    if (asset == null || asset == JsonNull) return ModernArtistLogoResult(reason = "logo_absent")
    val logo = asset as? JsonObject ?: return ModernArtistLogoResult(reason = "invalid_logo")
    val image = logo["dictionary"] as? JsonObject ?: return ModernArtistLogoResult(reason = "invalid_logo")
    val width = image.text("width")?.toIntOrNull()?.takeIf { it in 1..16384 } ?: return ModernArtistLogoResult(reason = "invalid_dimensions")
    val height = image.text("height")?.toIntOrNull()?.takeIf { it in 1..16384 } ?: return ModernArtistLogoResult(reason = "invalid_dimensions")
    val crop = logo.text("cropStyle")?.takeIf { Regex("[a-zA-Z0-9-]{1,16}").matches(it) } ?: "bb"
    val template = image.text("url") ?: return ModernArtistLogoResult(reason = "missing_logo_url")
    val url = template.replace("{w}", width.toString()).replace("{h}", height.toString())
        .replace("{c}", crop).replace("{f}", "png")
    if ('{' in url || '}' in url || !isTrustedAnimatedArtworkUrl(url)) return ModernArtistLogoResult(reason = "rejected_logo_url")
    val parsed = try { URLBuilder().takeFrom(url) } catch (_: Exception) { return ModernArtistLogoResult(reason = "rejected_logo_url") }
    if (!parsed.host.lowercase().endsWith(".mzstatic.com") ||
        !parsed.encodedPath.startsWith("/image/thumb/") || !parsed.encodedPath.endsWith(".png")) return ModernArtistLogoResult(reason = "rejected_logo_url")
    return ModernArtistLogoResult(ModernArtistLogo(url, width, height), reason = "logo_ready")
}
