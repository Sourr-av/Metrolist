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
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.metrolist.shared.api.artwork.ArtistArtworkResult
import com.metrolist.shared.api.artwork.modernAppleArtistNamesMatch
import com.metrolist.shared.ui.utils.toImageBitmap
import com.metrolist.shared.utils.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/** Runtime Apple-only image. No YouTube URL, album fallback, video, or pixel classification. */
@Composable
internal fun rememberAppleArtistPhoto(
    artistId: String,
    artistName: String,
    enabled: Boolean,
    load: suspend (String) -> ArtistArtworkResult?,
): ImageBitmap? {
    val context = LocalPlatformContext.current
    val loader by rememberUpdatedState(load)
    val bitmap by produceState<ImageBitmap?>(null, context, artistId, artistName, enabled) {
        value = null
        var apple: ArtistArtworkResult? = null
        var nameMatch = false
        var displayedUrl: String? = null
        var decoded: ImageBitmap? = null
        try {
            if (enabled) {
                apple = withContext(Dispatchers.IO) { loader(artistName) }
                val candidate = apple
                nameMatch = modernAppleArtistNamesMatch(artistName, candidate?.appleArtistName)
                val url = candidate?.imageUrl
                val width = candidate?.imageWidth ?: 0
                val height = candidate?.imageHeight ?: 0
                if (nameMatch && candidate?.appleArtistId != null && !url.isNullOrBlank() && width > 0 && height > 0) {
                    decoded = withContext(Dispatchers.IO) {
                        // Resolver substitutes Apple's largest advertised width/height into its template.
                        val size = maxOf(width, height)
                        val request = ImageRequest.Builder(context).data(url).size(width, height)
                            .precision(Precision.EXACT).scale(Scale.FIT)
                            .memoryCacheKey("modern-artist-apple:$url:$size").build()
                        (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toImageBitmap()
                    }
                    if (decoded != null) displayedUrl = url
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Failure is no hero, never a fallback photo. Do not log exception text/credentials.
        }
        value = decoded
        fun quoted(text: String?): String = text?.let { "\"" + it.replace("\\", "\\\\")
            .replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\"" } ?: "none"
        // Artwork URLs normally have no query. Omit any query/fragment rather than risk logging a signed token.
        val loggedUrl = displayedUrl?.substringBefore('?')?.substringBefore('#')
        Logger.d("ModernArtwork", "artistId=${quoted(artistId)} artistName=${quoted(artistName)} " +
            "source=${if (decoded != null) "apple" else "none"} appleArtistId=${apple?.appleArtistId ?: "none"} " +
            "appleArtistName=${quoted(apple?.appleArtistName)} nameMatch=$nameMatch " +
            "displayedUrl=${quoted(loggedUrl)} decodedWxH=${decoded?.let { "${it.width}x${it.height}" } ?: "none"}")
    }
    return bitmap
}

/** Existing header-sized still-image framing only; the full real-photo hero is deferred. */
@Composable
internal fun AppleArtistPhoto(bitmap: ImageBitmap, modifier: Modifier) {
    Box(modifier) {
        Image(bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.25f), 0.18f to Color.Transparent,
            0.78f to Color.Transparent, 1f to Color(0xFF080808),
        )))
    }
}
