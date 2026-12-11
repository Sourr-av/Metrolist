package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
internal fun AppleArtworkBackground(
    artwork: ArtworkSet,
    tint: Color,
    lyricsVisible: Boolean,
    nextArtworkUrl: String?,
    artworkCrossfadeProgress: () -> Float,
    active: Boolean,
    artworkModifier: Modifier,
    feedback: @Composable () -> Unit,
) {
    val background = appleBackgroundColor(tint)
    Box(Modifier.fillMaxSize().background(background)) {
        if (!lyricsVisible) {
            Box(Modifier.fillMaxWidth().fillMaxHeight(0.70f).then(artworkModifier)) {
                AppleFullArtwork(
                    url = artwork.albumSquareUrl,
                    role = "player",
                    nextUrl = nextArtworkUrl,
                    progress = artworkCrossfadeProgress,
                    modifier = Modifier.fillMaxSize(),
                    active = active,
                )
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { feedback() }
            }
            // Opaque before the image ends: there is no clipped/scaled fade boundary to expose.
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.12f),
                0.34f to Color.Transparent,
                0.53f to background.copy(alpha = 0.35f),
                0.665f to background,
                1f to background,
            )))
        }
    }
}
