package com.metrolist.shared.ui.apple

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
import com.metrolist.shared.ui.components.CrossfadeArtwork
import com.metrolist.shared.ui.components.PlayerSheetSurface
import com.metrolist.shared.ui.icons.MetrolistIcons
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
    tint: Color,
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
) {
    val resolvedArtwork = LocalArtworkProvider.current.artwork(
        ArtworkRequest(youtubeId = youtubeId, albumSquareUrl = artworkUrl, artistName = artist, albumTitle = albumTitle),
    )
    AppleStyleTheme {
        PlayerSheetSurface(
            modifier = modifier,
            color = lerp(Color(0xFF202024), tint, 0.2f).copy(alpha = 0.92f),
            cornerRadius = 32.dp,
            elevation = 8.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            onClick = onExpand,
        ) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))) {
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
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = marqueeModifier,
                    )
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = marqueeModifier,
                    )
                }
                IconButton(onClick = onTogglePlay) {
                    if (isLoading) {
                        ContainedLoadingIndicator(Modifier.size(28.dp), containerColor = Color.Transparent, indicatorColor = Color.White)
                    } else {
                        Icon(playIcon, playLabel, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }
                IconButton(onClick = onNext, enabled = canSkipNext) {
                    Icon(
                        MetrolistIcons.Rounded.SkipNext,
                        stringResource(Res.string.next),
                        tint = Color.White.copy(alpha = if (canSkipNext) 1f else 0.3f),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}
