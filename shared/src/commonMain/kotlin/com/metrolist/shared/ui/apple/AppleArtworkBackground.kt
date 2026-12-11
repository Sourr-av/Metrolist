package com.metrolist.shared.ui.apple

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
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

private const val MaxSplitBlurRadiusPx = 110f
private val ArtworkFade = 28.dp
private val ArtworkTopFade = 32.dp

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
    val distanceTint = splitBackdropTintColor(tint)
    LaunchedEffect(tint, lyricsVisible) {
        Logger.d("ModernLayout", "dominantColourArgb=${tint.toArgb().toUInt().toString(16)} " +
            "colourOverlay=${if (lyricsVisible) "lyricsGlass" else "glassDistanceTint"} tintArgb=${distanceTint.toArgb().toUInt().toString(16)} " +
            "tintStartDp=$SplitTintStartDp tintEndDp=$SplitTintEndDp tintMaxAlpha=$SplitTintMaxAlpha neutral=$neutral " +
            "backdropBlurPath=$splitBackdropBlurPath blurProfile=${if (lyricsVisible) "uniform90px" else "progressive8_45_110px"} saturation=${if (neutral) 0f else 1f} " +
            "zoom=1.04 continuation=verticalMirror decodePx=256 fadeDp=${ArtworkFade.value}")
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
        val geometry = splitArtworkGeometry(maxWidth.value, maxHeight.value)
        val windowDensity = LocalDensity.current
        LaunchedEffect(geometry, windowDensity.density) {
            Logger.d("ModernLayout", "sharpVisibleTopPx=${geometry.top * windowDensity.density} " +
                "sharpVisibleBottomPx=${geometry.bottom * windowDensity.density} " +
                "sharpSizeDp=${geometry.size} sharpBottomFraction=0.545 zoom=1.04")
        }
        // Decode once per source, then reuse the bitmap across three real blur levels.
        val currentLevels = rememberSplitBackdropLevels(artwork.albumSquareUrl)
        val nextLevels = rememberSplitBackdropLevels(nextArtworkUrl)
        // Lyrics must not inherit the near-sharp centre of the main player's distance profile.
        val backdropIndices = if (lyricsVisible) listOf(SplitBlurStages.lastIndex) else SplitBlurStages.indices.toList()
        for (index in backdropIndices) {
            val stage = SplitBlurStages[index]
            val mask = if (lyricsVisible) Modifier else Modifier.splitBlurDistanceMask(geometry, stage)
            Box(Modifier.fillMaxSize().then(mask)
                .splitBackdropBlur(if (lyricsVisible) 90f else stage.radiusPx)) {
                SplitBackdropImage(currentLevels?.get(index), neutral, geometry,
                    Modifier.fillMaxSize().graphicsLayer { alpha = 1f - progress() })
                if (nextArtworkUrl != null) {
                    SplitBackdropImage(nextLevels?.get(index), neutral, geometry,
                        Modifier.fillMaxSize().graphicsLayer { alpha = progress() })
                }
            }
        }
        // The image layers above remain untinted. All readability/tint paint belongs to the
        // lower glass surface below, not a full-screen wash behind the sharp artwork.

        if (!lyricsVisible) {
            // Move the square down, rather than stretching/cropping it to the marked lower edge.
            // Centre-pivot 1.04x zoom adds half the extra height on each side of this layout frame.
            val frameTop = geometry.top + (geometry.size - maxWidth.value) / 2f
            Box(Modifier.fillMaxWidth().offset(y = frameTop.dp).aspectRatio(1f)
                .then(modernPlayerMeasuredRow("artworkBox"))
                .graphicsLayer { scaleX = 1.04f; scaleY = 1.04f }
                .then(artworkModifier)) {
                AppleFullArtwork(
                    url = artwork.albumSquareUrl, role = "player:split", nextUrl = nextArtworkUrl,
                    progress = artworkCrossfadeProgress, active = active,
                    modifier = Modifier.fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithCache {
                            val top = (ArtworkTopFade.toPx() / size.height).coerceIn(0f, 0.4f)
                            val bottom = (1f - ArtworkFade.toPx() / size.height).coerceIn(0.6f, 1f)
                            val mask = Brush.verticalGradient(
                                0f to Color.Transparent,
                                top * 0.3f to Color.White.copy(alpha = 0.15f),
                                top * 0.7f to Color.White.copy(alpha = 0.85f),
                                top to Color.White,
                                bottom to Color.White,
                                (bottom + (1f - bottom) * 0.3f) to Color.White.copy(alpha = 0.85f),
                                (bottom + (1f - bottom) * 0.7f) to Color.White.copy(alpha = 0.15f),
                                1f to Color.Transparent,
                            )
                            onDrawWithContent { drawContent(); drawRect(mask, blendMode = BlendMode.DstIn) }
                        },
                )
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { feedback() }
            }
        }
        val panelTop = if (lyricsVisible) 0.dp else (geometry.bottom.dp - ArtworkFade).coerceAtLeast(0.dp)
        val panelHeight = (maxHeight - panelTop).coerceAtLeast(0.dp)
        // Flat glass softly enters at the new lower artwork edge, without a ruled seam.
        Box(Modifier.fillMaxWidth().offset(y = panelTop).height(panelHeight)
            .drawWithCache {
                val blendEnd = ArtworkFade.toPx().coerceAtMost(size.height).coerceAtLeast(1f)
                val fill = Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.04f)), endY = blendEnd)
                val dark = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f)), endY = blendEnd)
                val heightDp = (size.height / this.density).coerceAtLeast(1f)
                val fadeFraction = (blendEnd / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val glassDim = if (lyricsVisible) {
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.25f)))
                } else Brush.verticalGradient(
                    0f to Color.Transparent,
                    fadeFraction to Color.Black.copy(alpha = 0.10f),
                    1f to Color.Black.copy(alpha = 0.24f),
                )
                val positions = buildList {
                    add(0f)
                    add(heightDp)
                    for (i in 0..16) {
                        val distance = SplitTintStartDp + (SplitTintEndDp - SplitTintStartDp) * i / 16f
                        add((geometry.bottom + distance - panelTop.value).coerceIn(0f, heightDp))
                    }
                }.distinct().sorted()
                // Full-height lyrics glass has no imaginary artwork edge or untinted middle.
                val glassTint = if (lyricsVisible) {
                    Brush.verticalGradient(listOf(distanceTint.copy(alpha = 0.50f), distanceTint.copy(alpha = 0.65f)))
                } else Brush.verticalGradient(*positions.map { y ->
                    // y is panel-local; tint distance is measured below the artwork's lower edge.
                    val distance = (panelTop.value + y - geometry.bottom).coerceAtLeast(0f)
                    (y / heightDp) to distanceTint.copy(alpha = splitBackdropTintAlpha(distance))
                }.toTypedArray())
                onDrawBehind {
                    drawRect(glassDim)
                    drawRect(fill)
                    drawRect(dark)
                    drawRect(glassTint)
                    drawRect(noise)
                }
            })
    }
}

/** Only mask the already-blurred artwork, never the panel or controls. */
private fun Modifier.splitBlurDistanceMask(geometry: SplitArtworkGeometry, stage: SplitBlurStage): Modifier {
    if (stage.fadeEndDp == 0f) return this
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val heightDp = (size.height / this.density).coerceAtLeast(1f)
        val positions = buildList {
            add(0f)
            add(heightDp)
            for (i in 0..8) {
                val distance = stage.fadeStartDp + (stage.fadeEndDp - stage.fadeStartDp) * i / 8f
                add((geometry.top - distance).coerceIn(0f, heightDp))
                add((geometry.bottom + distance).coerceIn(0f, heightDp))
            }
        }.distinct().sorted()
        val mask = Brush.verticalGradient(*positions.map { y ->
            val distance = maxOf(geometry.top - y, y - geometry.bottom, 0f)
            (y / heightDp) to Color.White.copy(alpha = splitBlurStageAlpha(stage, distance))
        }.toTypedArray())
        onDrawWithContent {
            drawContent()
            drawRect(mask, blendMode = BlendMode.DstIn)
        }
    }
}

/** One independent 256px decode per source, shared by all stages; never the 1600px hero key. */
@Composable
private fun rememberSplitBackdropLevels(url: String?): List<ImageBitmap>? {
    val context = LocalPlatformContext.current
    val levels by produceState<List<ImageBitmap>?>(null, context, url) {
        value = null
        if (url.isNullOrBlank()) return@produceState
        try {
            value = withContext(Dispatchers.IO) {
                val resolved = sizedArtworkUrl(url, 256)
                val request = ImageRequest.Builder(context).data(resolved).size(256, 256)
                    .precision(Precision.EXACT).scale(Scale.FILL)
                    .memoryCacheKey("modern-split-backdrop:$resolved:256").build()
                val image = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image
                image?.let {
                    val source = prepareSplitBackdrop(it)
                    SplitBlurStages.map { stage -> prepareSplitBackdropLevel(source, stage.fallbackDivisor) }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Logger.d("ModernLayout", "backdropLoad=failed fallback=nearBlack")
        }
    }
    return levels
}

@Composable
private fun SplitBackdropImage(image: ImageBitmap?, neutral: Boolean, geometry: SplitArtworkGeometry, modifier: Modifier) {
    val desaturate = remember(neutral) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(if (neutral) 0f else 1f) })
    }
    val density = LocalDensity.current.density
    Box(modifier.drawWithCache {
        val tileSize = geometry.size * density
        val tileTop = geometry.top * density
        val tileLeft = (size.width - tileSize) / 2f
        val sourceSide = image?.let { minOf(it.width, it.height) } ?: 0
        val sourceOffset = image?.let { IntOffset((it.width - sourceSide) / 2, (it.height - sourceSide) / 2) } ?: IntOffset.Zero
        val first = kotlin.math.floor((-tileTop - MaxSplitBlurRadiusPx * 3) / tileSize).toInt()
        val last = ceil((size.height - tileTop + MaxSplitBlurRadiusPx * 3) / tileSize).toInt()
        onDrawBehind {
            if (image != null && sourceSide > 0) {
                for (index in first..last) {
                    val y = tileTop + index * tileSize
                    withTransform({
                        if (index % 2 != 0) scale(1f, -1f, pivot = Offset(0f, y + tileSize / 2f))
                    }) {
                        drawImage(image, srcOffset = sourceOffset, srcSize = IntSize(sourceSide, sourceSide),
                            dstOffset = IntOffset(tileLeft.roundToInt(), y.roundToInt()),
                            dstSize = IntSize(tileSize.roundToInt().coerceAtLeast(1), tileSize.roundToInt().coerceAtLeast(1)),
                            colorFilter = desaturate, filterQuality = FilterQuality.High)
                    }
                }
            }
        }
    })
}
