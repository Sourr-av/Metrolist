package com.metrolist.shared.ui.apple

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.metrolist.shared.ui.utils.pixelsToImageBitmap
import com.metrolist.shared.utils.Logger
import com.metrolist.shared.utils.sizedArtworkUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

private const val SplitBlurRadiusPx = 50f
private val ArtworkFade = 40.dp

/** 90caa0c's full-width presentation, with the requested independent blurred lower extension. */
@Composable
internal fun AppleSplitArtworkBackground(
    artwork: ArtworkSet,
    lyricsVisible: Boolean,
    nextArtworkUrl: String?,
    artworkCrossfadeProgress: () -> Float,
    active: Boolean,
    artworkModifier: Modifier,
    feedback: @Composable () -> Unit,
) {
    val tint = rememberAppleArtworkTint(artwork.albumSquareUrl)
    val neutral = tint == AppleStyleColors.NeutralTint
    val muted = if (neutral) Color(0xFF101010) else lerp(tint, Color(0xFF101010), 0.8f)
    LaunchedEffect(tint) {
        Logger.d("ModernLayout", "dominantColourArgb=${tint.toArgb().toUInt().toString(16)} " +
            "mutedTintArgb=${muted.toArgb().toUInt().toString(16)} neutral=$neutral " +
            "backdropBlurPath=$splitBackdropBlurPath radiusPx=$SplitBlurRadiusPx saturation=${if (neutral) 0f else 0.8f} " +
            "zoom=1.14 decodePx=256 fadeDp=${ArtworkFade.value}")
    }
    val noise = remember {
        // Deterministic procedural 32px tile: 3% black/white, no asset or per-frame random work.
        var state = 73421
        val pixels = IntArray(32 * 32) {
            state = state xor (state shl 13)
            state = state xor (state ushr 17)
            state = state xor (state shl 5)
            if (state and 1 == 0) 0x08FFFFFF else 0x08000000
        }
        ShaderBrush(ImageShader(pixelsToImageBitmap(pixels, 32, 32), TileMode.Repeated, TileMode.Repeated))
    }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().background(Color.Black)) {
        val progress = { if (nextArtworkUrl == null) 0f else artworkCrossfadeProgress().coerceIn(0f, 1f) }
        // One backdrop effect, on the artwork layer only. Never captures the glass or any controls.
        Box(Modifier.fillMaxSize().graphicsLayer { scaleX = 1.14f; scaleY = 1.14f }
            .splitBackdropBlur(SplitBlurRadiusPx)) {
            SplitBackdropImage(artwork.albumSquareUrl, neutral, Modifier.fillMaxSize().graphicsLayer { alpha = 1f - progress() })
            if (nextArtworkUrl != null) {
                SplitBackdropImage(nextArtworkUrl, neutral, Modifier.fillMaxSize().graphicsLayer { alpha = progress() })
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
            muted.copy(alpha = 0.60f), muted.copy(alpha = 0.80f), Color.Black.copy(alpha = 0.85f),
        ))).drawWithCache { onDrawBehind { drawRect(noise) } })

        if (!lyricsVisible) {
            // Width alone sets the square: no 70%-height crop, status inset, radius or playback-state scale.
            Box(Modifier.fillMaxWidth().aspectRatio(1f).then(modernPlayerMeasuredRow("artworkBox"))
                .then(artworkModifier)) {
                AppleFullArtwork(
                    url = artwork.albumSquareUrl, role = "player:split", nextUrl = nextArtworkUrl,
                    progress = artworkCrossfadeProgress, active = active,
                    modifier = Modifier.fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithCache {
                            val mask = Brush.verticalGradient(
                                colors = listOf(Color.White, Color.Transparent),
                                startY = (size.height - ArtworkFade.toPx()).coerceAtLeast(0f), endY = size.height,
                            )
                            onDrawWithContent { drawContent(); drawRect(mask, blendMode = BlendMode.DstIn) }
                        },
                )
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { feedback() }
            }
        }
        val panelTop = if (lyricsVisible) 0.dp else (maxWidth - ArtworkFade).coerceAtLeast(0.dp)
        val panelHeight = (maxHeight - panelTop).coerceAtLeast(0.dp)
        // Flat full-width glass, blended into the last 40dp of the hero, not a rounded floating card.
        Box(Modifier.fillMaxWidth().offset(y = panelTop).height(panelHeight)
            .drawWithCache {
                val blendEnd = ArtworkFade.toPx().coerceAtMost(size.height).coerceAtLeast(1f)
                val fill = Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.10f)), endY = blendEnd)
                val dark = Brush.verticalGradient(listOf(Color.Transparent, muted.copy(alpha = 0.36f)), endY = blendEnd)
                val edge = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.05f)), endY = 1.dp.toPx())
                onDrawBehind {
                    drawRect(fill)
                    drawRect(dark)
                    // Attenuate the 1dp highlight into the overlap rather than exposing a bright seam.
                    drawRect(edge, size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()), alpha = 0.2f)
                }
            })
    }
}

/** Independently decoded 256px source; it cannot reuse or change the 1600px full-artwork key. */
@Composable
private fun SplitBackdropImage(url: String?, neutral: Boolean, modifier: Modifier) {
    val context = LocalPlatformContext.current
    val bitmap by produceState<ImageBitmap?>(null, context, url) {
        value = null
        if (url.isNullOrBlank()) return@produceState
        try {
            value = withContext(Dispatchers.IO) {
                val resolved = sizedArtworkUrl(url, 256)
                val request = ImageRequest.Builder(context).data(resolved).size(256, 256)
                    .precision(Precision.EXACT).scale(Scale.FILL)
                    .memoryCacheKey("modern-split-backdrop:$resolved:256").build()
                val image = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image
                image?.let(::prepareSplitBackdrop)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Logger.d("ModernLayout", "backdropLoad=failed fallback=darkSampledTint")
        }
    }
    val desaturate = remember(neutral) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(if (neutral) 0f else 0.8f) })
    }
    bitmap?.let {
        Image(bitmap = it, contentDescription = null, contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.High, colorFilter = desaturate, modifier = modifier)
    }
}
