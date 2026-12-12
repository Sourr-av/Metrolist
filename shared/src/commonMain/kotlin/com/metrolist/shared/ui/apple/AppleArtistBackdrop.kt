package com.metrolist.shared.ui.apple

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

// Artist-only tuning, independent of album/player framing and blur.
// Extend content only: artwork stays at its original top/square size.
// 32dp total puts the name and following sections 16dp below the previous layout.
internal val ArtistHeroContentExtension = 32.dp
internal const val ArtistBackdropBlurRadiusPx = 180f
internal const val ArtistHeroScrollBlurRadiusPx = 80f
internal const val ArtistHeroBlurScrollFraction = 0.55f

internal fun artistHeroScrollBlurProgress(scrollPx: Float, heroPx: Float): Float {
    val t = (scrollPx.coerceAtLeast(0f) / (heroPx * ArtistHeroBlurScrollFraction).coerceAtLeast(1f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private val ArtistHeroBottomBlend = 112.dp

/** No top fade: keep the hero clear, blending only its lower edge into the backdrop. */
internal fun artistHeroBottomMaskStops(bottomFadeStart: Float): List<Pair<Float, Float>> {
    val bottom = bottomFadeStart.coerceIn(0.6f, 0.9999f)
    return listOf(0f to 1f) + (0..16).map { step ->
        val t = step / 16f
        (bottom + (1f - bottom) * t) to (1f - t * t * (3f - 2f * t))
    }
}

internal data class ArtistBackdropState(val bitmap: ImageBitmap? = null, val isLoading: Boolean = false)

/** Independent low-res decode of the verified Apple photo; never changes the native hero request. */
@Composable
internal fun rememberArtistBackdrop(url: String?): ArtistBackdropState {
    val context = LocalPlatformContext.current
    return key(url, context) {
        val bitmap by produceState(ArtistBackdropState(isLoading = !url.isNullOrBlank())) {
            if (url.isNullOrBlank()) return@produceState
            var decoded: ImageBitmap? = null
            withTimeoutOrNull(8_000L) {
                try {
                    decoded = withContext(Dispatchers.IO) {
                        val request = ImageRequest.Builder(context).data(url).size(256, 256)
                            .precision(Precision.EXACT).scale(Scale.FILL)
                            .memoryCacheKey("modern-artist-backdrop:$url:256").build()
                        val source = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image
                        source?.let { prepareSplitBackdropLevel(prepareSplitBackdrop(it), 32) }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Neutral black while unavailable. No raw source URLs, exceptions or YouTube fallback.
                }
            }
            value = ArtistBackdropState(decoded)
        }
        bitmap
    }
}

/** Persistent mirrored photo backdrop behind the entire page, not a second video player. */
@Composable
internal fun AppleArtistBackdrop(image: ImageBitmap?, heroHeightPx: () -> Float, heroScrollPx: () -> Float,
    modifier: Modifier = Modifier) {
    val blur = remember { Modifier.splitBackdropBlur(ArtistBackdropBlurRadiusPx) }
    Box(modifier.background(Color.Black)) {
        Box(Modifier.matchParentSize().then(blur).drawWithCache {
            val tileSize = heroHeightPx().coerceAtLeast(1f)
            val tileTop = -heroScrollPx()
            val tileLeft = (size.width - tileSize) / 2f
            val sourceSide = image?.let { minOf(it.width, it.height) } ?: 0
            val sourceOffset = image?.let { IntOffset((it.width - sourceSide) / 2, (it.height - sourceSide) / 2) } ?: IntOffset.Zero
            val overscan = ArtistBackdropBlurRadiusPx * 3
            val first = floor((-tileTop - overscan) / tileSize).toInt()
            val last = ceil((size.height - tileTop + overscan) / tileSize).toInt()
            onDrawBehind {
                if (image != null && sourceSide > 0) for (index in first..last) {
                    val y = tileTop + index * tileSize
                    withTransform({ if (index % 2 != 0) scale(1f, -1f, pivot = Offset(0f, y + tileSize / 2f)) }) {
                        drawImage(image, srcOffset = sourceOffset, srcSize = IntSize(sourceSide, sourceSide),
                            dstOffset = IntOffset(tileLeft.roundToInt(), y.roundToInt()),
                            dstSize = IntSize(tileSize.roundToInt().coerceAtLeast(1), tileSize.roundToInt().coerceAtLeast(1)),
                            filterQuality = FilterQuality.High)
                    }
                }
            }
        })
        // Untinted source colour, muted enough for sharp white text across bright and dark portraits.
        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.60f)))
    }
}

/** Only photo/video pixels enter this layer. Names, bio, controls and lists remain sharp. */
@Composable
internal fun AppleArtistHeroArtwork(bitmap: ImageBitmap?, modifier: Modifier,
    videoLayer: (@Composable (Modifier) -> Unit)?) {
    Box(modifier) {
        if (bitmap != null) Image(bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        videoLayer?.invoke(Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0.50f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.30f))))
    }
}

internal fun Modifier.artistHeroEdgeFade(): Modifier = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithCache {
    val height = size.height.coerceAtLeast(1f)
    val mask = Brush.verticalGradient(*artistHeroBottomMaskStops(1f - ArtistHeroBottomBlend.toPx() / height).map { (y, alpha) -> y to Color.White.copy(alpha = alpha) }.toTypedArray())
    onDrawWithContent { drawContent(); drawRect(mask, blendMode = BlendMode.DstIn) }
}
