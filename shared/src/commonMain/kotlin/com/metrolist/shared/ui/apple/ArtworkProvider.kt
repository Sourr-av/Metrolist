package com.metrolist.shared.ui.apple

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class ArtworkSet(
    val albumSquareUrl: String? = null,
    val artistHeroUrl: String? = null,
    val artistLogoUrl: String? = null,
    val artistTintColor: Color? = null,
)

data class ArtworkRequest(
    val youtubeId: String?,
    val albumSquareUrl: String? = null,
    val artistHeroUrl: String? = null,
    val artistName: String? = null,
    val albumTitle: String? = null,
)

interface ArtworkProvider {
    @Composable
    fun artwork(request: ArtworkRequest): ArtworkSet
}

object YouTubeArtworkProvider : ArtworkProvider {
    @Composable
    override fun artwork(request: ArtworkRequest): ArtworkSet =
        ArtworkSet(
            albumSquareUrl = request.albumSquareUrl,
            artistHeroUrl = request.artistHeroUrl,
        )
}

val LocalArtworkProvider = staticCompositionLocalOf<ArtworkProvider> { YouTubeArtworkProvider }
