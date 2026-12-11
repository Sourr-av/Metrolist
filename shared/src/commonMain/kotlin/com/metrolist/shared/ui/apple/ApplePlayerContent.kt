package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.collapse
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.unlike
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

@Composable
fun ApplePlayerContent(
    artworkRequest: ArtworkRequest,
    title: String,
    artist: @Composable () -> Unit,
    tint: Color,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    canLike: Boolean,
    canControlPlayback: Boolean,
    volume: Float,
    lyricsVisible: Boolean,
    isCasting: Boolean,
    active: Boolean,
    nextArtworkUrl: String?,
    artworkCrossfadeProgress: () -> Float,
    artworkModifier: Modifier,
    playPauseModifier: Modifier,
    onTitleClick: (() -> Unit)?,
    onClose: () -> Unit,
    onMore: () -> Unit,
    onLike: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleLyrics: () -> Unit,
    onLyricsMenu: () -> Unit,
    onOutput: () -> Unit,
    onQueue: () -> Unit,
    progress: @Composable () -> Unit,
    lyrics: @Composable () -> Unit,
    lyricsOffset: @Composable () -> Unit,
    feedback: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artwork = LocalArtworkProvider.current.artwork(artworkRequest)
    AppleStyleTheme {
        BoxWithConstraints(modifier.fillMaxSize()) {
            AppleArtworkBackground(
                artwork = artwork,
                tint = tint,
                isPlaying = isPlaying,
                lyricsVisible = lyricsVisible,
                nextArtworkUrl = nextArtworkUrl,
                artworkCrossfadeProgress = artworkCrossfadeProgress,
                active = active,
                artworkModifier = artworkModifier,
                feedback = feedback,
            )
            val shortWindow = maxHeight < 620.dp
            val scrollState = rememberScrollState()
            Column(
                Modifier.fillMaxWidth()
                    .then(
                        if (shortWindow) {
                            Modifier.verticalScroll(scrollState).height(620.dp)
                        } else {
                            Modifier.fillMaxHeight()
                        },
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp),
            ) {
                val collapseLabel = stringResource(Res.string.collapse)
                Box(
                    Modifier.fillMaxWidth().height(40.dp).clickable(onClickLabel = collapseLabel, onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Spacer(Modifier.size(width = 36.dp, height = 4.dp).background(Color.White.copy(alpha = 0.4f), CircleShape))
                }
                if (lyricsVisible) {
                    AppleLyricsContent(
                        artworkUrl = artwork.albumSquareUrl,
                        title = title,
                        artist = artist,
                        onMore = onMore,
                        modifier = Modifier.weight(1f),
                        lyrics = lyrics,
                    )
                    lyricsOffset()
                } else {
                    Spacer(Modifier.weight(1f))
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(enabled = onTitleClick != null) { onTitleClick?.invoke() },
                            )
                            artist()
                        }
                        AppleRoundButton(MetrolistIcons.Filled.MoreHoriz, stringResource(Res.string.more_options), onMore)
                        AppleRoundButton(
                            icon = if (isLiked) MetrolistIcons.Filled.Star else MetrolistIcons.Outlined.Star,
                            label = stringResource(if (isLiked) Res.string.unlike else Res.string.action_like),
                            onClick = onLike,
                            selected = isLiked,
                            enabled = canLike,
                        )
                    }
                }
                progress()
                ApplePlayerControls(
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    canControlPlayback = canControlPlayback,
                    volume = volume,
                    lyricsVisible = lyricsVisible,
                    isCasting = isCasting,
                    playPauseModifier = playPauseModifier,
                    onPrevious = onPrevious,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext,
                    onVolumeChange = onVolumeChange,
                    onToggleLyrics = onToggleLyrics,
                    onLyricsMenu = onLyricsMenu,
                    onOutput = onOutput,
                    onQueue = onQueue,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
