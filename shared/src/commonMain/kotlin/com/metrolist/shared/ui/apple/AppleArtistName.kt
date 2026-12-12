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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.metrolist.shared.api.artwork.ModernArtistLogo
import com.metrolist.shared.ui.utils.toImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/** Logos are loaded independently after identity verification; retain the real text on any failure. */
@Composable
internal fun AppleArtistName(name: String, appleArtistId: Long?, storefront: String?,
    load: suspend (Long, String, String) -> ModernArtistLogo?, modifier: Modifier = Modifier) {
    val context = LocalPlatformContext.current
    val loader by rememberUpdatedState(load)
    // key resets the displayed logo synchronously when navigating to another artist/storefront.
    key(appleArtistId, name, storefront, context) {
        val bitmap by produceState<ImageBitmap?>(null) {
            if (appleArtistId == null || appleArtistId <= 0 || storefront == null) return@produceState
            try {
                value = withContext(Dispatchers.IO) {
                    val logo = loader(appleArtistId, name, storefront) ?: return@withContext null
                    // Decode for the name overlay only. This does not change native hero-photo requests.
                    val edge = maxOf(logo.width, logo.height).coerceAtMost(1600)
                    val ratio = edge.toFloat() / maxOf(logo.width, logo.height)
                    val request = ImageRequest.Builder(context).data(logo.url)
                        .size((logo.width * ratio).toInt().coerceAtLeast(1), (logo.height * ratio).toInt().coerceAtLeast(1))
                        .precision(Precision.EXACT).scale(Scale.FIT)
                        .memoryCacheKey("modern-artist-logo:${logo.url}:$edge").build()
                    when (val result = SingletonImageLoader.get(context).execute(request)) {
                        is SuccessResult -> result.image.toImageBitmap()
                        is ErrorResult -> null
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // A wordmark is optional. Do not expose raw network errors or request URLs.
            }
        }
        Box(modifier.fillMaxWidth().appleButtonGlassSource(), contentAlignment = Alignment.BottomCenter) {
            val logo = bitmap
            if (logo != null) Image(logo, contentDescription = name, contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter, modifier = Modifier.fillMaxWidth().height(80.dp))
            else Text(name, style = AppleStyleTypography.largeTitle, color = Color.White,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}
