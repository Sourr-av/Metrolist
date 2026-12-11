package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.components.CrossfadeArtwork
import com.metrolist.shared.utils.highResolutionArtworkUrl

@Composable
internal fun AppleArtworkBackground(
    artwork: ArtworkSet,
    tint: Color,
    isPlaying: Boolean,
    lyricsVisible: Boolean,
    nextArtworkUrl: String?,
    artworkCrossfadeProgress: () -> Float,
    active: Boolean,
    artworkModifier: Modifier,
    feedback: @Composable () -> Unit,
) {
    // Identical opaque base in both modes, including the controls area and fade endpoint.
    val background = appleBackgroundColor(tint)
    val scale by animateFloatAsState(
        if (isPlaying) 1f else AppleStyleMotion.PausedArtworkScale,
        animationSpec = AppleStyleMotion.ArtworkSpring,
        label = "modernArtworkScale",
    )
    val cornerRadius by animateFloatAsState(
        if (isPlaying) 0f else AppleStyleMotion.PausedArtworkCornerRadius.value,
        animationSpec = AppleStyleMotion.ArtworkSpring,
        label = "modernArtworkCorner",
    )
    Box(Modifier.fillMaxSize().background(background).clipToBounds()) {
        if (!lyricsVisible) {
            Box(
                Modifier.fillMaxWidth().fillMaxHeight(0.68f).then(artworkModifier).graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin.Center
                    shape = RoundedCornerShape(cornerRadius.dp)
                    clip = true
                },
            ) {
                CrossfadeArtwork(
                    currentUrl = artwork.albumSquareUrl?.let(::highResolutionArtworkUrl),
                    nextUrl = nextArtworkUrl?.let(::highResolutionArtworkUrl),
                    progress = artworkCrossfadeProgress,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    animate = active,
                    requestSizePx = 1200,
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.12f),
                            0.5f to Color.Transparent,
                            0.75f to background.copy(alpha = 0.55f),
                            1f to background,
                        ),
                    ),
                )
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { feedback() }
            }
        }
    }
}
