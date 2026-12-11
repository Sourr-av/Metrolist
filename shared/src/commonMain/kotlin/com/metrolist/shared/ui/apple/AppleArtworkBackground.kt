package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.components.CrossfadeArtwork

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
    val background = lerp(Color.Black, tint, 0.16f)
    val scale by animateFloatAsState(if (isPlaying) 1f else 0.94f, label = "modernArtworkScale")
    Box(Modifier.fillMaxSize().background(background).clipToBounds()) {
        if (lyricsVisible) {
            BlurredArtworkBackground(
                url = artwork.albumSquareUrl,
                modifier = Modifier.fillMaxSize(),
                blurRadiusPx = with(LocalDensity.current) { 48.dp.toPx() },
            )
            Box(Modifier.fillMaxSize().background(background.copy(alpha = 0.72f)))
        } else {
            Box(
                Modifier.fillMaxWidth().fillMaxHeight(0.68f).then(artworkModifier),
            ) {
                CrossfadeArtwork(
                    currentUrl = artwork.albumSquareUrl,
                    nextUrl = nextArtworkUrl,
                    progress = artworkCrossfadeProgress,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
                    animate = active,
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
