package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.withTransform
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
private val AlbumBottomEdgeFade = 48.dp

/** Album-only continuation; its centre crop follows the sharp cover without changing player blur. */
@Composable
internal fun AppleAlbumArtworkBackdrop(url: String?, modifier: Modifier = Modifier) {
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
                // Crop the backdrop to the same taller frame as the sharp artwork.
                val tileSize = maxOf(size.width, size.height).coerceAtLeast(1f)
                val tileLeft = (size.width - tileSize) / 2f
                val tileTop = (size.height - tileSize) / 2f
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
            // Smoothly settle the reflected colours into the exact list background, with no bottom seam.
            Box(Modifier.matchParentSize().drawWithCache {
                val start = (size.height - AlbumBottomEdgeFade.toPx()).coerceAtLeast(0f)
                val end = size.height.coerceAtLeast(start + 1f)
                val fade = Brush.verticalGradient(*List(33) { step ->
                    val t = step / 32f
                    val smooth = t * t * (3f - 2f * t)
                    ((start + (end - start) * t) / size.height.coerceAtLeast(1f)) to background.copy(alpha = smooth)
                }.toTypedArray())
                onDrawBehind { drawRect(fade) }
            })
        }
    }
}

/** Fade only at the bottom of the full header, beneath the playback controls. */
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

/** Darken, rather than blur or replace, the artwork behind white header text. */
internal fun Modifier.albumArtworkReadability(titleTop: Dp): Modifier = drawWithCache {
    val height = size.height.coerceAtLeast(1f)
    val textStart = titleTop.toPx().coerceIn(0f, height)
    val fadeStart = (textStart - 64.dp.toPx()).coerceAtLeast(0f)
    val fadeOutStart = maxOf(textStart, height - AlbumBottomEdgeFade.toPx())
    val scrim = Brush.verticalGradient(
        0f to Color.Transparent,
        fadeStart / height to Color.Transparent,
        textStart / height to Color.Black.copy(alpha = 0.6f),
        fadeOutStart / height to Color.Black.copy(alpha = 0.6f),
        1f to Color.Transparent,
    )
    onDrawBehind { drawRect(scrim) }
}
