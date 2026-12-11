package com.metrolist.shared.ui.apple

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Scale
import com.metrolist.shared.utils.sizedArtworkUrl

@Composable
// Retained for a future Expanded state. Round 4's boxed default does not compose this subtree.
internal fun AppleExpandedArtworkBackground(
    artwork: ArtworkSet,
    lyricsVisible: Boolean,
    nextArtworkUrl: String?,
    artworkCrossfadeProgress: () -> Float,
    active: Boolean,
    artworkModifier: Modifier,
    feedback: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().clipToBounds().background(Color.Black)) {
        // One shared blurred backdrop, all the way through the navigation inset.
        Box(Modifier.fillMaxSize().graphicsLayer { scaleX = 1.12f; scaleY = 1.12f }
            .blur(32.dp, BlurredEdgeTreatment.Unbounded)) {
            val progress = { if (nextArtworkUrl == null) 0f else artworkCrossfadeProgress().coerceIn(0f, 1f) }
            AppleArtworkExtension(artwork.albumSquareUrl, Modifier.fillMaxSize().graphicsLayer { alpha = 1f - progress() })
            if (nextArtworkUrl != null) {
                AppleArtworkExtension(nextArtworkUrl, Modifier.fillMaxSize().graphicsLayer { alpha = progress() })
            }
        }
        if (!lyricsVisible) {
            // Match the album's square geometry. Playing and paused have the same layout.
            Box(Modifier.fillMaxWidth().aspectRatio(1f).then(artworkModifier)) {
                AppleFullArtwork(
                    url = artwork.albumSquareUrl, role = "player", nextUrl = nextArtworkUrl,
                    progress = artworkCrossfadeProgress,
                    modifier = Modifier.fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithCache {
                            // Alpha-mask only the square's lower edge into the extension, not a second dark scrim.
                            val edgeMask = Brush.verticalGradient(0f to Color.White, 0.78f to Color.White, 1f to Color.Transparent)
                            onDrawWithContent {
                                drawContent()
                                drawRect(edgeMask, blendMode = BlendMode.DstIn)
                            }
                        },
                    active = active,
                )
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { feedback() }
            }
        }
        // A single continuous translucent scrim, never an opaque flat-colour fade endpoint.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0.00f to Color.Black.copy(alpha = 0.16f),
            0.10f to Color.Black.copy(alpha = 0.07f),
            0.28f to Color.Black.copy(alpha = 0.05f),
            0.40f to Color.Black.copy(alpha = 0.22f),
            0.47f to Color.Black.copy(alpha = 0.62f),
            0.58f to Color.Black.copy(alpha = 0.76f),
            0.78f to Color.Black.copy(alpha = 0.87f),
            1.00f to Color.Black.copy(alpha = 0.93f),
        )))
    }
}

/** Independent low-resolution request: never reads or publishes the mini-player's bitmap. */
@Composable
private fun AppleArtworkExtension(url: String?, modifier: Modifier) {
    val context = LocalPlatformContext.current
    val request = remember(context, url) {
        val resolved = url?.let { sizedArtworkUrl(it, 256) }
        ImageRequest.Builder(context).data(resolved).size(256, 256).precision(Precision.EXACT)
            .scale(Scale.FILL).memoryCacheKey("modern-extension:$resolved:256").build()
    }
    val desaturate = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.7f) }) }
    Image(
        painter = rememberAsyncImagePainter(model = request, contentScale = ContentScale.Crop, filterQuality = FilterQuality.Medium),
        contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop,
        colorFilter = desaturate,
    )
}
