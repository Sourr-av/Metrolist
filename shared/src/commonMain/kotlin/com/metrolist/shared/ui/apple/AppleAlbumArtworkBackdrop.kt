package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.metrolist.shared.ui.utils.artworkVerticalProgressiveBlur
import com.metrolist.shared.utils.sizedArtworkUrl
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

// Album-only tuning. Player blur radii, geometry, tint and native artwork requests are untouched.
internal const val AlbumBackdropBlurRadiusPx = 96f
private val AlbumTopExtensionBlurRadius = 20.dp
private val AlbumBottomEdgeFade = 96.dp
private val AlbumColourBlendLead = 144.dp

/** Mirrored continuations extend the cover without enlarging it; the upper blur grows toward the top. */
@Composable
internal fun AppleAlbumArtworkBackdrop(url: String?, titleTop: Dp, artworkTop: Dp, modifier: Modifier = Modifier) {
    val context = LocalPlatformContext.current
    val background = LocalModernCollectionBackground.current ?: Color.Black
    key(url, context) {
        val image by produceState<ImageBitmap?>(null) {
            if (url.isNullOrBlank()) return@produceState
            try {
                value = withContext(Dispatchers.IO) {
                    val resolved = sizedArtworkUrl(url, 256)
                    val request = ImageRequest.Builder(context).data(resolved).size(256, 256)
                        .precision(Precision.EXACT).scale(Scale.FILL)
                        .memoryCacheKey("modern-album-backdrop:$resolved:256").build()
                    val source = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image
                    source?.let { prepareSplitBackdropLevel(prepareSplitBackdrop(it), 32) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Optional low-res continuation; the independent full-size cover remains available.
            }
        }
        Box(modifier.background(background)) {
            Box(Modifier.matchParentSize().splitBackdropBlur(AlbumBackdropBlurRadiusPx).drawWithCache {
                val bitmap = image
                val tileSize = size.width.coerceAtLeast(1f)
                val tileLeft = (size.width - tileSize) / 2f
                val tileTop = artworkTop.toPx()
                val sourceSide = bitmap?.let { minOf(it.width, it.height) } ?: 0
                val sourceOffset = bitmap?.let { IntOffset((it.width - sourceSide) / 2, (it.height - sourceSide) / 2) } ?: IntOffset.Zero
                val overscan = AlbumBackdropBlurRadiusPx * 3
                val first = floor((-tileTop - overscan) / tileSize).toInt()
                val last = ceil((size.height - tileTop + overscan) / tileSize).toInt()
                onDrawBehind {
                    if (bitmap != null && sourceSide > 0) for (index in first..last) {
                        val y = tileTop + index * tileSize
                        withTransform({ if (index % 2 != 0) scale(1f, -1f, pivot = Offset(0f, y + tileSize / 2)) }) {
                            drawImage(bitmap, srcOffset = sourceOffset, srcSize = IntSize(sourceSide, sourceSide),
                                dstOffset = IntOffset(tileLeft.roundToInt(), y.roundToInt()),
                                dstSize = IntSize(tileSize.roundToInt().coerceAtLeast(1), tileSize.roundToInt().coerceAtLeast(1)),
                                filterQuality = FilterQuality.High)
                        }
                    }
                }
            })
            // A vertical mirror joins the cover's top edge. Blur only the extension,
            // leaving the join sharp and progressively softening toward the status area.
            BoxWithConstraints(Modifier.fillMaxWidth().height(artworkTop).clipToBounds()
                .artworkVerticalProgressiveBlur(
                    topStartFraction = 0f,
                    topEndFraction = 1f,
                    bottomStartFraction = 1f,
                    bottomEndFraction = 1f,
                    maxRadius = AlbumTopExtensionBlurRadius,
                ).background(background)) {
                AppleFullArtwork(
                    url = url,
                    role = "album-top-extension",
                    modifier = Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
                        .size(maxWidth).offset(y = artworkTop - maxWidth)
                        .graphicsLayer { scaleY = -1f },
                    contentScale = ContentScale.Fit,
                )
            }
            // Smoothly settle the reflected colours into the exact list background, with no bottom seam.
            Box(Modifier.matchParentSize().drawWithCache {
                val height = size.height.coerceAtLeast(1f)
                val textStart = titleTop.toPx().coerceIn(0f, height)
                val coverBottom = artworkTop.toPx() + size.width
                val start = (minOf(coverBottom, textStart) - AlbumColourBlendLead.toPx()).coerceAtLeast(0f)
                val span = (height - start).coerceAtLeast(1f)
                val pivot = ((textStart - start) / span).coerceIn(0.05f, 0.95f)
                fun smooth(t: Float): Float = t * t * (3f - 2f * t)
                val fade = Brush.verticalGradient(*List(65) { step ->
                    val t = step / 64f
                    // Ease into the actual album colour, not a constant black rectangle.
                    // Zero slopes at the title anchor and bottom avoid a visible join.
                    val alpha = if (t <= pivot) 0.8f * smooth(t / pivot)
                        else 0.8f + 0.2f * smooth((t - pivot) / (1f - pivot))
                    ((start + span * t) / height).coerceIn(0f, 1f) to background.copy(alpha = alpha)
                }.toTypedArray())
                onDrawBehind { drawRect(fade) }
            })
        }
    }
}

/** Gently crossfade the lower cover into its image-based continuation. */
internal fun Modifier.albumArtworkEdgeFade(): Modifier = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithCache {
    val height = size.height.coerceAtLeast(1f)
    val mask = Brush.verticalGradient(*splitArtworkEdgeMaskStops(0f,
        1f - AlbumBottomEdgeFade.toPx() / height, fadeTop = false).map { (position, alpha) ->
        position to Color.White.copy(alpha = alpha)
    }.toTypedArray())
    onDrawWithContent { drawContent(); drawRect(mask, blendMode = BlendMode.DstIn) }
}
