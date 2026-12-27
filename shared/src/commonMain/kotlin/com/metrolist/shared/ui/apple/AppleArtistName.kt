package com.metrolist.shared.ui.apple

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.metrolist.shared.api.artwork.ModernArtistLogoResult
import com.metrolist.shared.storage.LibraryArtistArtwork
import com.metrolist.shared.storage.LibraryArtistImages
import com.metrolist.shared.ui.utils.toImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlin.time.TimeSource

internal data class ArtistWordmarkState(val bitmap: ImageBitmap? = null, val isLoading: Boolean = false,
    val status: String = "idle", val attempt: Int = 0, val elapsedMs: Long = 0)

/** Resolve the optional verified wordmark for the coordinated artwork reveal, not the core page. */
@Composable
internal fun rememberArtistWordmark(name: String, appleArtistId: Long?, storefront: String?,
    load: suspend (Long, String, String) -> ModernArtistLogoResult, saved: LibraryArtistImages? = null): ArtistWordmarkState {
    val context = LocalPlatformContext.current
    val loader by rememberUpdatedState(load)
    // key resets the displayed logo synchronously when navigating to another artist/storefront.
    return key(appleArtistId, name, storefront, context, saved?.wordmark) {
        val bitmap by produceState(ArtistWordmarkState(isLoading = appleArtistId != null && appleArtistId > 0 && storefront != null)) {
            if (appleArtistId == null || appleArtistId <= 0 || storefront == null) return@produceState
            val started = TimeSource.Monotonic.markNow()
            var localBroken = false
            for (attempt in 1..2) {
                var status = "lookup_empty"
                var confirmedAbsent = false
                var decoded: ImageBitmap? = null
                value = value.copy(status = "loading", attempt = attempt)
                val completed = withTimeoutOrNull(8_000L) {
                    try {
                        decoded = withContext(Dispatchers.IO) {
                            saved?.wordmark?.takeUnless { localBroken }?.let { path ->
                                status = "local_decode"
                                val request = ImageRequest.Builder(context).data(path)
                                    .size(saved.metadata.wordmarkWidth, saved.metadata.wordmarkHeight)
                                    .precision(Precision.EXACT).scale(Scale.FIT)
                                    .memoryCacheKey("library-artist-wordmark:$path").build()
                                val local = try {
                                    (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toImageBitmap()
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) { null }
                                if (local != null) {
                                    status = "local_ready"
                                    return@withContext local
                                }
                                localBroken = true
                                LibraryArtistArtwork.removeWordmark(saved)
                            }
                            val lookup = loader(appleArtistId, name, storefront)
                            confirmedAbsent = lookup.reason == "logo_absent"
                            status = lookup.reason + (lookup.httpStatus?.let { ":$it" } ?: "")
                            val logo = lookup.logo ?: return@withContext null
                            // Decode for the name overlay only; retain native hero-photo requests.
                            val edge = maxOf(logo.width, logo.height).coerceAtMost(1600)
                            val ratio = edge.toFloat() / maxOf(logo.width, logo.height)
                            val request = ImageRequest.Builder(context).data(logo.url)
                                .size((logo.width * ratio).toInt().coerceAtLeast(1), (logo.height * ratio).toInt().coerceAtLeast(1))
                                .precision(Precision.EXACT).scale(Scale.FIT)
                                .memoryCacheKey("modern-artist-logo:${logo.url}:$edge").build()
                            status = "image_decode"
                            when (val result = SingletonImageLoader.get(context).execute(request)) {
                                is SuccessResult -> result.image.toImageBitmap().also { status = "image_ready" }
                                is ErrorResult -> {
                                    status = "decode_error"
                                    null
                                }
                            }
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        status = "request_error"
                    }
                    true
                }
                if (completed == null) status = "timeout"
                // Release the coordinated reveal after the first attempt. A late retry
                // can update lettering in place without hiding a ready hero or video.
                value = ArtistWordmarkState(decoded, status = status, attempt = attempt,
                    elapsedMs = started.elapsedNow().inWholeMilliseconds)
                if (decoded != null || confirmedAbsent) return@produceState
                if (attempt == 1) delay(1_000L)
            }
        }
        bitmap
    }
}

@Composable
internal fun AppleArtistName(name: String, bitmap: ImageBitmap?, modifier: Modifier = Modifier,
    logoProgress: Float = 1f) {
    Box(modifier.fillMaxWidth().height(80.dp).appleButtonGlassSource(), contentAlignment = Alignment.BottomCenter) {
        if (bitmap != null) Image(bitmap, contentDescription = name, contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter, modifier = Modifier.fillMaxWidth().height(80.dp)
                .graphicsLayer { alpha = logoProgress.coerceIn(0f, 1f) })
        if (bitmap == null || logoProgress < 1f) Text(name, style = AppleStyleTypography.largeTitle, color = Color.White,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                .graphicsLayer { alpha = if (bitmap == null) 1f else 1f - logoProgress.coerceIn(0f, 1f) })
    }
}
