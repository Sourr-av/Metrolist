package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.metrolist.shared.utils.Logger
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val MaxSplitBlurRadiusPx = 180f
private val ArtworkFade = 28.dp
private val ArtworkTopFade = 64.dp

/** Full-width player geometry, with an atomic sharp/soft pair and strongly diffused continuation. */
@Composable
internal fun AppleSplitArtworkBackground(
    artwork: ArtworkSet,
    lyricsVisible: Boolean,
    nextArtworkUrl: String?,
    artworkCrossfadeProgress: () -> Float,
    active: Boolean,
    artworkModifier: Modifier,
    feedback: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    squareArtwork: Boolean = false,
    controlsHeightPx: Int = 0,
    videoContent: (@Composable (Modifier) -> Unit)? = null,
) {
    val animatedInsetProgress by animateFloatAsState(if (squareArtwork) 1f else 0f,
        animationSpec = tween(300), label = "player_square_artwork")
    // Video has no inset variant, including during an artwork-mode animation.
    val insetProgress = if (videoContent != null) 0f else animatedInsetProgress
    val currentLoad = rememberPlayerArtworkFrame(artwork.albumSquareUrl)
    val nextLoad = rememberPlayerArtworkFrame(nextArtworkUrl, allowNetwork = false)
    var previous by remember { mutableStateOf<PlayerArtworkFrame?>(null) }
    val frame = nextLoad.frame?.takeIf { it.url == artwork.albumSquareUrl }
        ?: playerFrameForDisplay(artwork.albumSquareUrl, currentLoad, previous)
    SideEffect { previous = frame }
    val nextFrame = nextLoad.frame?.takeIf { it.url == nextArtworkUrl }
    val tint = rememberAppleArtworkTint(frame?.url)
    val neutral = tint == AppleStyleColors.NeutralTint
    val distanceTint = splitBackdropTintColor(tint)
    LaunchedEffect(tint, lyricsVisible) {
        Logger.d("ModernLayout", "dominantColourArgb=${tint.toArgb().toUInt().toString(16)} " +
            "colourOverlay=${if (lyricsVisible) "lyricsGlass" else "glassDistanceTint"} tintArgb=${distanceTint.toArgb().toUInt().toString(16)} " +
            "tintStartDp=$SplitTintStartDp tintEndDp=$SplitTintEndDp tintMaxAlpha=$SplitTintMaxAlpha neutralGlass=$neutral " +
            "backdropBlurPath=$splitBackdropBlurPath blurProfile=uniform180px reflectionColour=unaltered dither=off " +
            "zoom=1.04 continuation=verticalMirror decodePx=1600 backdropPx=256 fallbackDivisor=32 fadeDp=${ArtworkFade.value}")
    }
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds().background(Color.Black)) {
        val progress = { if (nextFrame == null) 0f else artworkCrossfadeProgress().coerceIn(0f, 1f) }
        val geometry = splitArtworkGeometry(maxWidth.value, maxHeight.value)
        val windowDensity = LocalDensity.current
        LaunchedEffect(geometry, windowDensity.density) {
            Logger.d("ModernLayout", "sharpVisibleTopPx=${geometry.top * windowDensity.density} " +
                "sharpVisibleBottomPx=${geometry.bottom * windowDensity.density} " +
                "sharpSizeDp=${geometry.size} sharpBottomFraction=0.545 zoom=1.04")
        }
        // Strong uniform blur removes the recognizable near-sharp mirrored figures.
        Box(Modifier.fillMaxSize().appleButtonGlassSource().splitBackdropBlur(MaxSplitBlurRadiusPx)) {
            SplitBackdropImage(frame?.backdrop, geometry,
                Modifier.fillMaxSize().graphicsLayer { alpha = 1f - progress() })
            if (nextFrame != null) SplitBackdropImage(nextFrame.backdrop, geometry,
                Modifier.fillMaxSize().graphicsLayer { alpha = progress() })
        }
        // The image layers above remain untinted. All readability/tint paint belongs to the
        // lower glass surface below, not a full-screen wash behind the sharp artwork.

        val controlsTop = maxHeight - with(windowDensity) { controlsHeightPx.toDp() } - 24.dp
        if (!lyricsVisible) {
            // A separate readability layer stays behind the cover, never tinting its pixels.
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.30f * insetProgress)))
            // Move the square down, rather than stretching/cropping it to the marked lower edge.
            // Centre-pivot 1.04x zoom adds half the extra height on each side of this layout frame.
            val edgeTop = geometry.top + (geometry.size - maxWidth.value) / 2f
            val safeTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 48.dp
            val squareBottom = minOf(maxHeight * 0.515f, controlsTop)
            val sideInset = (maxWidth * 0.055f).coerceIn(16.dp, 24.dp)
            val squareSide = minOf(maxWidth - sideInset * 2, (squareBottom - safeTop).coerceAtLeast(1.dp))
            val squareTop = (squareBottom - squareSide).coerceAtLeast(safeTop)
            val frameTop = edgeTop + (squareTop.value - edgeTop) * insetProgress
            val frameSide = maxWidth + (squareSide - maxWidth) * insetProgress
            val coverCorner = 8.dp * insetProgress
            // Video must also fit short windows and stay below the collapse handle.
            val mediaTop = if (videoContent != null) maxOf(frameTop.dp, safeTop) else frameTop.dp
            val mediaHeight = minOf(frameSide, (controlsTop - mediaTop).coerceAtLeast(1.dp))
            Box(Modifier.align(Alignment.TopCenter).width(frameSide).offset(y = mediaTop)
                .then(if (videoContent != null) Modifier.height(mediaHeight) else Modifier.aspectRatio(1f))
                .then(modernPlayerMeasuredRow("artworkBox"))
                .graphicsLayer {
                    // Fit video without the cover-only zoom cropping its outer pixels.
                    scaleX = if (videoContent != null) 1f else 1.04f - 0.04f * insetProgress; scaleY = scaleX
                    shadowElevation = 16.dp.toPx() * insetProgress
                    shape = RoundedCornerShape(coverCorner)
                }
                .then(artworkModifier)
                // A native video surface must not be recorded as an album-art morph bitmap.
                .then(if (videoContent == null) Modifier.playerMorphElement(
                    PlayerMorphPart.Artwork, expanded = true, ready = frame != null,
                    cornerRadius = coverCorner) else Modifier)) {
                if (videoContent != null) {
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(coverCorner)),
                        contentAlignment = Alignment.Center) {
                        videoContent(Modifier.fillMaxWidth())
                    }
                } else {
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(coverCorner))
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithCache {
                                val top = (ArtworkTopFade.toPx() / size.height).coerceIn(0f, 0.4f)
                                val bottom = (1f - ArtworkFade.toPx() / size.height).coerceIn(0.6f, 1f)
                                // Dense smoothstep stops avoid the old short, three-segment top ramp.
                                val mask = Brush.verticalGradient(*splitArtworkEdgeMaskStops(top, bottom).map { (y, alpha) ->
                                    y to Color.White.copy(alpha = alpha + (1f - alpha) * insetProgress)
                                }.toTypedArray())
                                onDrawWithContent { drawContent(); drawRect(mask, blendMode = BlendMode.DstIn) }
                            }) {
                        frame?.let { Image(it.cover, null, Modifier.fillMaxSize().graphicsLayer { alpha = 1f - progress() }, contentScale = ContentScale.Crop) }
                        nextFrame?.let { Image(it.cover, null, Modifier.fillMaxSize().graphicsLayer { alpha = progress() }, contentScale = ContentScale.Crop) }
                    }
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { feedback() }
            }
        }
        val panelTop = when {
            lyricsVisible -> 0.dp
            videoContent != null -> controlsTop.coerceAtLeast(0.dp)
            else -> (geometry.bottom.dp - ArtworkFade).coerceAtLeast(0.dp)
        }
        val panelHeight = (maxHeight - panelTop).coerceAtLeast(0.dp)
        // Flat glass softly enters at the new lower artwork edge, without a ruled seam.
        Box(Modifier.fillMaxWidth().offset(y = panelTop).height(panelHeight)
            .graphicsLayer { alpha = if (lyricsVisible) 1f else 1f - insetProgress }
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
                }
            })
    }
}

@Composable
private fun SplitBackdropImage(image: ImageBitmap?, geometry: SplitArtworkGeometry, modifier: Modifier) {
    // Tint classification controls the glass only. A dark/neutral seed must never desaturate
    // an otherwise coloured source image (including while the asynchronous sampler is pending).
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
                            filterQuality = FilterQuality.High)
                    }
                }
            }
        }
    })
}
