package com.metrolist.shared.ui.apple

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.metrolist.shared.ui.components.CrossfadeArtwork
import com.metrolist.shared.ui.theme.ArtworkFallbackSeedColor
import com.metrolist.shared.ui.theme.selectArtworkSeedColor
import com.metrolist.shared.ui.utils.toImageBitmap
import com.metrolist.shared.utils.Logger
import com.metrolist.shared.utils.artworkColors
import com.metrolist.shared.utils.sizedArtworkUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/** Sample the real artwork, not a Material palette seed, before choosing a modern tint. */
@Composable
internal fun rememberAppleArtworkTint(url: String?): Color {
    val context = LocalPlatformContext.current
    val tint by produceState(AppleStyleColors.NeutralTint, url, context) {
        value = AppleStyleColors.NeutralTint
        if (url.isNullOrBlank()) return@produceState
        try {
            value = withContext(Dispatchers.IO) {
                val request = ImageRequest.Builder(context).artworkColors(url).build()
                val image = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image
                    ?: return@withContext AppleStyleColors.NeutralTint
                val bitmap = image.toImageBitmap()
                val pixels = IntArray(bitmap.width * bitmap.height)
                bitmap.readPixels(pixels)
                val opaque = pixels.filter { it ushr 24 >= 128 }
                if (opaque.isEmpty()) return@withContext AppleStyleColors.NeutralTint
                // Inspect HSV saturation before asking the palette scorer for a seed. Also
                // reject near-black chroma/noise, whose relative saturation alone can be high.
                var saturationSum = 0.0
                var chromaSum = 0.0
                for (pixel in opaque) {
                    val r = pixel ushr 16 and 255
                    val g = pixel ushr 8 and 255
                    val b = pixel and 255
                    val maximum = maxOf(r, g, b)
                    val chroma = maximum - minOf(r, g, b)
                    saturationSum += if (maximum == 0) 0.0 else chroma.toDouble() / maximum
                    chromaSum += chroma.toDouble() / 255.0
                }
                val meanSaturation = saturationSum / opaque.size
                val meanChroma = chromaSum / opaque.size
                // Monochrome/low-saturation images never enter Score's Google Blue fallback.
                if (meanSaturation < 0.10 || meanChroma < 0.10) return@withContext AppleStyleColors.NeutralTint
                val seed = selectArtworkSeedColor(bitmap.width, bitmap.height) { x, y -> pixels[y * bitmap.width + x] }
                if (seed == ArtworkFallbackSeedColor) AppleStyleColors.NeutralTint else seed
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            value = AppleStyleColors.NeutralTint
        }
    }
    return tint
}

/** Same resolver and full-size decode contract for player, album and playlist heroes. */
@Composable
internal fun AppleFullArtwork(
    url: String?,
    role: String,
    modifier: Modifier,
    nextUrl: String? = null,
    progress: () -> Float = { 0f },
    active: Boolean = true,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val resolved = url?.let { sizedArtworkUrl(it, 1600) }
    LaunchedEffect(url, resolved, role) {
        Logger.d("ModernArtwork", "$role original=$url resolved=$resolved decode=1600px")
    }
    CrossfadeArtwork(
        currentUrl = resolved,
        nextUrl = nextUrl?.let { sizedArtworkUrl(it, 1600) },
        progress = progress,
        contentDescription = null,
        contentScale = contentScale,
        modifier = modifier,
        animate = active,
        requestSizePx = 1600,
        onArtworkLoaded = { actualUrl, width, height ->
            Logger.d("ModernArtwork", "$role loaded=$actualUrl decoded=${width}x$height")
        },
    )
}
