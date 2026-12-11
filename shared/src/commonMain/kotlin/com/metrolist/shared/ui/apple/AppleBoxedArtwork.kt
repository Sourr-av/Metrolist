package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** Round 4 default: a tonal background, NOT the retained expanded blurred-image treatment. */
@Composable
internal fun AppleBoxedArtwork(
    artwork: ArtworkSet,
    lyricsVisible: Boolean,
    nextArtworkUrl: String?,
    artworkCrossfadeProgress: () -> Float,
    active: Boolean,
    artworkModifier: Modifier,
    feedback: @Composable () -> Unit,
) {
    val tint = rememberAppleArtworkTint(artwork.albumSquareUrl)
    Box(Modifier.fillMaxSize().background(appleBoxedBackground(tint))) {
        if (!lyricsVisible) {
            val shape = RoundedCornerShape(12.dp)
            Box(Modifier.fillMaxWidth().statusBarsPadding()
                .padding(top = ApplePlayerMetrics.ArtworkTopGap, start = 24.dp, end = 24.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f)
                    .then(modernPlayerMeasuredRow("artworkBox"))
                    .dropShadow(shape, Shadow(radius = 24.dp, offset = DpOffset(0.dp, 8.dp), color = Color.Black.copy(alpha = 0.35f)))
                    .clip(shape).then(artworkModifier)) {
                    AppleFullArtwork(
                        url = artwork.albumSquareUrl, role = "player:boxed", nextUrl = nextArtworkUrl,
                        progress = artworkCrossfadeProgress, modifier = Modifier.fillMaxSize(), active = active,
                    )
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { feedback() }
                }
            }
        }
    }
}
