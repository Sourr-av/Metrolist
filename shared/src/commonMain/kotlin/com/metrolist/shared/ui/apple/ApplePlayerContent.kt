package com.metrolist.shared.ui.apple

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.collapse
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.unlike
import org.jetbrains.compose.resources.stringResource

@Composable
fun ApplePlayerContent(
    artworkRequest: ArtworkRequest,
    title: String,
    artist: @Composable () -> Unit,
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
    val artworkTint = rememberAppleArtworkTint(artwork.albumSquareUrl)
    AppleStyleTheme {
        Box(modifier.fillMaxSize()) {
            AppleArtworkBackground(
                artwork = artwork, tint = artworkTint, lyricsVisible = lyricsVisible,
                nextArtworkUrl = nextArtworkUrl, artworkCrossfadeProgress = artworkCrossfadeProgress,
                active = active, artworkModifier = artworkModifier, feedback = feedback,
            )
            Box(
                Modifier.fillMaxWidth().statusBarsPadding().height(40.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,
                        onClickLabel = stringResource(Res.string.collapse), onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Spacer(Modifier.size(width = 36.dp, height = 4.dp).background(AppleStyleColors.Glass, CircleShape))
            }
            Column(
                Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 24.dp)
                    .padding(bottom = ApplePlayerMetrics.BottomPadding),
                verticalArrangement = Arrangement.Bottom,
            ) {
                if (lyricsVisible) {
                    AppleLyricsContent(
                        artworkUrl = artwork.albumSquareUrl, title = title, artist = artist, onMore = onMore,
                        modifier = Modifier.weight(1f).statusBarsPadding().padding(top = 40.dp), lyrics = lyrics,
                    )
                    lyricsOffset()
                } else {
                    Row(
                        Modifier.fillMaxWidth().height(ApplePlayerMetrics.TitleHeight),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = title, style = AppleStyleTypography.title,
                                color = AppleStyleColors.Text, maxLines = 1, softWrap = false,
                                modifier = Modifier.basicMarquee(iterations = if (active) Int.MAX_VALUE else 0,
                                    initialDelayMillis = 3000, velocity = 22.dp)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,
                                        enabled = onTitleClick != null) { onTitleClick?.invoke() },
                            )
                            artist()
                        }
                        AppleRoundButton(AppleIcons.More, stringResource(Res.string.more_options), onMore)
                        AppleRoundButton(
                            if (isLiked) AppleIcons.StarFilled else AppleIcons.Star,
                            stringResource(if (isLiked) Res.string.unlike else Res.string.action_like),
                            onLike, selected = isLiked, enabled = canLike,
                        )
                    }
                    Spacer(Modifier.height(ApplePlayerMetrics.TitleToProgress))
                }
                progress()
                Spacer(Modifier.height(ApplePlayerMetrics.ProgressToTransport))
                ApplePlayerControls(
                    isPlaying = isPlaying, isLoading = isLoading, canControlPlayback = canControlPlayback,
                    volume = volume, lyricsVisible = lyricsVisible, isCasting = isCasting,
                    playPauseModifier = playPauseModifier, onPrevious = onPrevious, onTogglePlay = onTogglePlay,
                    onNext = onNext, onVolumeChange = onVolumeChange, onToggleLyrics = onToggleLyrics,
                    onLyricsMenu = onLyricsMenu, onOutput = onOutput, onQueue = onQueue,
                )
            }
        }
    }
}
