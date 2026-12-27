package com.metrolist.shared.ui.apple

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.metrolist.shared.api.artwork.ModernArtistPhotoLookup
import com.metrolist.shared.api.artwork.modernAppleArtistNamesMatch
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.storage.ResolvedArtistArtworkStore
import com.metrolist.shared.storage.LibraryArtistArtwork
import com.metrolist.shared.storage.LibraryArtistImages
import com.metrolist.shared.ui.utils.configurePreparedArtwork
import com.metrolist.shared.ui.utils.toImageBitmap
import com.metrolist.shared.utils.Logger
import kotlin.time.TimeSource
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal data class ArtistMediaDiagnostics(
    val localRead: String = "not_checked",
    val stage: String = "idle",
    val reason: String = "none",
    val elapsedMs: Long = 0,
    val lookup: ModernArtistPhotoLookup? = null,
)

internal data class AppleArtistMedia(val bitmap: ImageBitmap? = null, val videoUrl: String? = null,
    val appleArtistId: Long? = null, val storefront: String? = null, val backdrop: ImageBitmap? = null,
    val isLoading: Boolean = false, val savedImages: LibraryArtistImages? = null,
    val diagnostics: ArtistMediaDiagnostics = ArtistMediaDiagnostics())

/** Runtime Apple-only media; no YouTube URL, album fallback or pixel classification. */
@Composable
internal fun rememberAppleArtistPhoto(
    artistId: String,
    artistName: String,
    enabled: Boolean,
    referenceTitles: List<String>,
    videoAllowed: Boolean,
    load: suspend (String, List<String>, Boolean) -> ModernArtistPhotoLookup,
): AppleArtistMedia {
    val context = LocalPlatformContext.current
    val country = Settings.shared.lastResolvedContentCountry.lowercase()
    val language = Settings.shared.lastResolvedContentLanguage.lowercase()
    val loader by rememberUpdatedState(load)
    val media by produceState(AppleArtistMedia(isLoading = enabled), context, artistId, artistName, enabled, referenceTitles, videoAllowed, country, language) {
        val started = TimeSource.Monotonic.markNow()
        value = AppleArtistMedia(isLoading = enabled,
            diagnostics = ArtistMediaDiagnostics(stage = "local_read"))
        val saved = if (enabled) LibraryArtistArtwork.read(artistId, artistName,
            country, language) else null
        var localRead = if (!enabled) "disabled" else if (saved != null) "hit" else "miss"
        if (saved != null) {
            val metadata = saved.metadata
            value = AppleArtistMedia(appleArtistId = metadata.appleArtistId, storefront = metadata.storefront,
                isLoading = true, savedImages = saved,
                diagnostics = ArtistMediaDiagnostics(localRead, "local_decode"))
            val local = withTimeoutOrNull(20_000L) {
                try {
                    withContext(Dispatchers.IO) {
                        val request = ImageRequest.Builder(context).data(saved.photo)
                            .size(metadata.photoWidth, metadata.photoHeight).configurePreparedArtwork()
                            .precision(Precision.EXACT).scale(Scale.FIT)
                            .memoryCacheKey("library-artist-photo:${saved.photo}").build()
                        val photo = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toImageBitmap()
                            ?: return@withContext null
                        val backdrop = try { prepareArtistBackdrop(photo) } catch (_: Exception) { null }
                        AppleArtistMedia(photo, appleArtistId = metadata.appleArtistId, storefront = metadata.storefront,
                            backdrop = backdrop, savedImages = saved,
                            diagnostics = ArtistMediaDiagnostics(localRead, "display", "local_ready",
                                started.elapsedNow().inWholeMilliseconds))
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) { null }
            }
            if (local != null) {
                value = local
                // Pinned stills never wait for optional video metadata or download a video file.
                if (videoAllowed) {
                    withTimeoutOrNull(20_000L) {
                        try {
                            val remote = withContext(Dispatchers.IO) { loader(artistName, referenceTitles, true) }.artwork
                            if (remote != null && remote.appleArtistId == metadata.appleArtistId && modernAppleArtistNamesMatch(artistName, remote.appleArtistName)) {
                                value = local.copy(videoUrl = remote.videoUrl)
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) { /* Keep the retained still. */ }
                    }
                }
                return@produceState
            }
            // A corrupt/missing local image must be repairable through the ordinary resolver.
            LibraryArtistArtwork.remove(artistId)
            localRead = "decode_failed"
        }
        value = AppleArtistMedia(isLoading = enabled,
            diagnostics = ArtistMediaDiagnostics(localRead, if (enabled) "lookup" else "setting"))
        var lookup = ModernArtistPhotoLookup(stage = "setting", reason = "override_disabled")
        var nameMatch = false
        var nameMatchChecked = false
        var stage = "setting"
        var reason = "override_disabled"
        var imageError: String? = null
        var displayedUrl: String? = null
        var decoded: ImageBitmap? = null
        var videoUrl: String? = null
        var backdrop: ImageBitmap? = null
        val completed = withTimeoutOrNull(20_000L) {
            try {
                if (enabled) {
                    stage = "lookup"
                    reason = "loader_error"
                    lookup = withContext(Dispatchers.IO) { loader(artistName, referenceTitles, false) }
                    stage = lookup.stage
                    reason = lookup.reason
                    val candidate = lookup.artwork
                    nameMatchChecked = !candidate?.appleArtistName.isNullOrBlank()
                    nameMatch = modernAppleArtistNamesMatch(artistName, candidate?.appleArtistName)
                    videoUrl = candidate?.videoUrl?.takeIf { videoAllowed && nameMatch && candidate?.appleArtistId != null }
                    val url = candidate?.imageUrl
                    val width = candidate?.imageWidth ?: 0
                    val height = candidate?.imageHeight ?: 0
                    if (candidate != null) {
                        stage = "image_validation"
                        reason = when {
                            !nameMatchChecked -> "missing_apple_name"
                            !nameMatch -> "name_mismatch"
                            candidate.appleArtistId == null -> "missing_apple_id"
                            url.isNullOrBlank() -> "missing_or_rejected_artwork_url"
                            width <= 0 || height <= 0 -> "missing_artwork_dimensions"
                            else -> "ready"
                        }
                    }
                    if (nameMatch && candidate?.appleArtistId != null) {
                        // Start the wordmark lookup/decode while the native photo loads.
                        // Keep isLoading true so this metadata cannot reveal partial artwork.
                        value = AppleArtistMedia(appleArtistId = candidate.appleArtistId,
                            storefront = lookup.storefront, isLoading = true,
                            diagnostics = ArtistMediaDiagnostics(localRead, "image_decode", "pending",
                                started.elapsedNow().inWholeMilliseconds, lookup))
                    }
                    if (nameMatch && candidate?.appleArtistId != null && !url.isNullOrBlank() && width > 0 && height > 0) {
                        stage = "image_decode"
                        reason = "image_request_failed"
                        decoded = withContext(Dispatchers.IO) {
                            // Resolver substitutes Apple's largest advertised width/height into its template.
                            val size = maxOf(width, height)
                            val request = ImageRequest.Builder(context).data(url).size(width, height)
                                .precision(Precision.EXACT).scale(Scale.FIT).configurePreparedArtwork()
                                .memoryCacheKey("modern-artist-apple:$url:$size").build()
                            when (val result = SingletonImageLoader.get(context).execute(request)) {
                                is SuccessResult -> result.image.toImageBitmap().also { photo ->
                                    backdrop = try {
                                        prepareArtistBackdrop(photo)
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        // Optional continuation failure must not discard a valid hero.
                                        null
                                    }
                                }
                                is ErrorResult -> {
                                    imageError = result.throwable::class.simpleName
                                    null
                                }
                            }
                        }
                        if (decoded != null) {
                            displayedUrl = url
                            stage = "display"
                            reason = "loaded"
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                // Only the exception type, never messages/headers/request objects that may carry credentials.
                reason = "request_or_decode_exception"
                imageError = error::class.simpleName
            }
            true
        }
        if (completed == null) reason = "timeout"
        if (decoded == null && lookup.stage == "persistent_identity") {
            ResolvedArtistArtworkStore.invalidate(artistId, artistName,
                country, language, lookup.artwork?.imageUrl)
        }
        if (decoded == null && videoUrl != null) {
            stage = "video"
            reason = "awaiting_first_frame"
        }
        value = AppleArtistMedia(decoded, videoUrl,
            appleArtistId = lookup.artwork?.appleArtistId?.takeIf { nameMatch }, storefront = lookup.storefront, backdrop = backdrop,
            diagnostics = ArtistMediaDiagnostics(localRead, stage, reason, started.elapsedNow().inWholeMilliseconds, lookup))
        val still = value
        val stillId = still.appleArtistId
        val photo = decoded
        if (photo != null && stillId != null) {
            launch(Dispatchers.IO) {
                ResolvedArtistArtworkStore.savePortrait(artistId, artistName,
                    country, language, stillId, photo)
            }
        }
        if (enabled && videoAllowed && stillId != null) {
            withTimeoutOrNull(20_000L) {
                try {
                    val remote = withContext(Dispatchers.IO) { loader(artistName, referenceTitles, true) }.artwork
                    if (remote != null && remote.appleArtistId == stillId && modernAppleArtistNamesMatch(artistName, remote.appleArtistName)) {
                        videoUrl = remote.videoUrl
                        value = still.copy(videoUrl = videoUrl)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // The ready still remains visible.
                }
            }
        }
        fun quoted(text: String?): String = text?.let { "\"" + it.replace("\\", "\\\\")
            .replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\"" } ?: "none"
        // Artwork URLs normally have no query. Omit any query/fragment rather than risk logging a signed token.
        val loggedUrl = displayedUrl?.substringBefore('?')?.substringBefore('#')
        Logger.d("ModernArtwork", "artistId=${quoted(artistId)} artistName=${quoted(artistName)} " +
            "source=${if (decoded != null || videoUrl != null) "apple" else "none"} appleArtistId=${lookup.appleArtistId ?: "none"} " +
            "appleArtistName=${quoted(lookup.artwork?.appleArtistName)} nameMatch=$nameMatch nameMatchChecked=$nameMatchChecked " +
            "displayedUrl=${quoted(loggedUrl)} decodedWxH=${decoded?.let { "${it.width}x${it.height}" } ?: "none"} " +
            "overrideEnabled=$enabled stage=$stage reason=$reason httpStatus=${lookup.httpStatus ?: "none"} " +
            "storefront=${quoted(lookup.storefront)} imageError=${quoted(imageError)} " +
            "candidateCount=${lookup.candidateCount} referenceTrackCount=${lookup.referenceTrackCount} " +
            "cacheHit=${lookup.cacheHit} elapsedMs=${started.elapsedNow().inWholeMilliseconds} " +
            "videoAllowed=$videoAllowed videoAvailable=${videoUrl != null} videoStatus=${lookup.artwork?.videoStatus ?: "none"} " +
            "resolution=${lookup.resolution} catalogScores=${quoted(lookup.catalogScores.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" })}")
    }
    return media
}

/** Existing header-sized still-image framing only; the full real-photo hero is deferred. */
@Composable
internal fun AppleArtistPhoto(bitmap: ImageBitmap?, modifier: Modifier, videoLayer: (@Composable (Modifier) -> Unit)? = null) {
    Box(modifier.background(Color(0xFF080808))) {
        if (bitmap != null) Image(bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        videoLayer?.invoke(Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.25f), 0.18f to Color.Transparent,
            0.78f to Color.Transparent, 1f to Color(0xFF080808),
        )))
    }
}
