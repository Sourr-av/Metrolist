package com.metrolist.shared.ui.apple

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
import com.metrolist.shared.ui.components.CrossfadeArtwork
import com.metrolist.shared.ui.components.PlayerSheetSurface
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppleMiniPlayer(
    youtubeId: String,
    title: String,
    artist: String,
    albumTitle: String?,
    artworkUrl: String?,
    nextArtworkUrl: String?,
    artworkCrossfadeProgress: () -> Float,
    isLoading: Boolean,
    active: Boolean,
    playIcon: ImageVector,
    playLabel: String,
    canSkipNext: Boolean,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    marqueeModifier: Modifier = Modifier,
    artwork: (@Composable () -> Unit)? = null,
    compactDock: Boolean = false,
    searchDock: Boolean = false,
) {
    val artworkSize = if (compactDock) 32.dp else 40.dp
    val morph = LocalApplePlayerMorph.current
    val backdrop = LocalAppleGlassBackdrop.current
    SideEffect { morph?.backdrop = backdrop }
    val resolvedArtwork = LocalArtworkProvider.current.artwork(
        ArtworkRequest(youtubeId = youtubeId, albumSquareUrl = artworkUrl, artistName = artist, albumTitle = albumTitle),
    )
    AppleStyleTheme {
        PlayerSheetSurface(
            modifier = modifier.clickable(interactionSource = remember { MutableInteractionSource() },
                indication = null, onClick = onExpand),
            color = AppleStyleColors.MiniPlayer,
            continuousCorners = compactDock,
            cornerRadius = if (compactDock) 30.dp else 32.dp,
            elevation = 8.dp,
            border = if (compactDock) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            onClick = null,
        ) {
          AppleMiniPlayerGlass(compactDock, youtubeId) {
            Row(
                Modifier.fillMaxSize().padding(start = if (compactDock) 12.dp else 8.dp, end = if (searchDock) 4.dp else if (compactDock) 0.dp else 10.dp,
                    top = if (compactDock) 0.dp else 8.dp, bottom = if (compactDock) 0.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compactDock) 8.dp else 10.dp),
            ) {
                Box(Modifier.size(artworkSize).playerMorphElement(PlayerMorphPart.Artwork, expanded = false, cornerRadius = 8.dp)) {
                    if (artwork != null) {
                        artwork()
                    } else {
                        CrossfadeArtwork(
                            currentUrl = resolvedArtwork.albumSquareUrl,
                            nextUrl = nextArtworkUrl,
                            progress = artworkCrossfadeProgress,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            animate = active,
                            placeholderTint = AppleStyleColors.Muted,
                        )
                    }
                }
                Column(Modifier.weight(1f).clipToBounds()) {
                    Text(
                        text = title,
                        style = AppleStyleTypography.miniTitle,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.playerMorphElement(PlayerMorphPart.Title, expanded = false).clipToBounds().then(marqueeModifier),
                    )
                    Text(
                        text = artist,
                        style = AppleStyleTypography.caption,
                        color = Color.White.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.playerMorphElement(PlayerMorphPart.Artist, expanded = false).clipToBounds().then(marqueeModifier),
                    )
                }
                // Search history's plus centre is 76dp from the page's trailing edge:
                // 12dp host inset + 4dp inner inset + 40dp Next + half a 40dp Play.
                // Keep the two targets contiguous here; other dock layouts retain their spacing.
                Row(horizontalArrangement = Arrangement.spacedBy(if (searchDock) 0.dp else if (compactDock) 8.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    val actionSize = if (searchDock) 40.dp else 48.dp
                    if (isLoading) {
                        Box(Modifier.size(actionSize), contentAlignment = Alignment.Center) {
                            if (compactDock) CircularProgressIndicator(Modifier.size(24.dp), color = AppleStyleColors.Text, strokeWidth = 2.dp)
                            else ContainedLoadingIndicator(Modifier.size(28.dp), containerColor = Color.Transparent, indicatorColor = AppleStyleColors.Text)
                        }
                    } else {
                        AppleIconButton(playIcon, playLabel, onTogglePlay, size = actionSize,
                            glyphSize = AppleDockIconSize, clipContent = false,
                            glyphModifier = Modifier.playerMorphElement(PlayerMorphPart.Play, expanded = false))
                    }
                    if (!compactDock || searchDock) AppleIconButton(AppleIcons.Next, stringResource(Res.string.next), onNext,
                        enabled = canSkipNext, size = actionSize, glyphSize = AppleDockIconSize)
                }
            }
          }
        }
    }
}

@Composable
private fun AppleMiniPlayerGlass(enabled: Boolean, trackId: String, content: @Composable () -> Unit) {
    if (enabled && LocalApplePlayerMorph.current == null) AppleGlassSurface(Modifier.fillMaxSize(), sceneKey = trackId, backdropTrial = true) { content() } else content()
}
