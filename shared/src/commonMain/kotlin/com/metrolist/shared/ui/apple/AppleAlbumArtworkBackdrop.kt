package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.withTransform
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

// Album-only tuning. Player blur radii, geometry, tint and native artwork requests are untouched.
internal const val AlbumBackdropBlurRadiusPx = 180f
private val AlbumBottomEdgeFade = 96.dp

/** Same mirror-continuation technique/platform blur as the player, with a much stronger uniform blur. */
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
            Box(Modifier.matchParentSize().drawWithContent {
                // Reflect only below the sharp cover's lower fade, never behind its top/status area.
                val reflectionTop = (AlbumArtworkTopInset.toPx() + size.width - AlbumBottomEdgeFade.toPx())
                    .coerceIn(0f, size.height)
                clipRect(top = reflectionTop) { this@drawWithContent.drawContent() }
            }.splitBackdropBlur(AlbumBackdropBlurRadiusPx).drawWithCache {
                val bitmap = image
                val tileSize = size.width.coerceAtLeast(1f)
                val tileTop = AlbumArtworkTopInset.toPx()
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
                                dstOffset = IntOffset(0, y.roundToInt()),
                                dstSize = IntSize(tileSize.roundToInt().coerceAtLeast(1), tileSize.roundToInt().coerceAtLeast(1)),
                                filterQuality = FilterQuality.High)
                        }
                    }
                }
            })
            // Smoothly settle the reflected colours into the exact list background, with no bottom seam.
            Box(Modifier.matchParentSize().drawWithCache {
                val coverBottom = AlbumArtworkTopInset.toPx() + size.width
                val start = (coverBottom - AlbumBottomEdgeFade.toPx()).coerceAtLeast(0f)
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

/** Keep the top sharp; blend only the lower cover edge into its reflected continuation. */
internal fun Modifier.albumArtworkEdgeFade(): Modifier = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithCache {
    val height = size.height.coerceAtLeast(1f)
    val mask = Brush.verticalGradient(*splitArtworkEdgeMaskStops(topFadeEnd = 0f,
        bottomFadeStart = 1f - AlbumBottomEdgeFade.toPx() / height, fadeTop = false).map { (position, alpha) ->
        position to Color.White.copy(alpha = alpha)
    }.toTypedArray())
    onDrawWithContent { drawContent(); drawRect(mask, blendMode = BlendMode.DstIn) }
}
