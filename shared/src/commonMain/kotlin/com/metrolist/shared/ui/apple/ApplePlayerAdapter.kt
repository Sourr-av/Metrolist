package com.metrolist.shared.ui.apple

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.unknown
import com.metrolist.shared.settings.displayName
import com.metrolist.shared.ui.components.lyrics.LyricsOffsetEditor
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.player.LyricsViewWithPosition
import com.metrolist.shared.ui.player.PlayerArtistLine
import com.metrolist.shared.ui.player.PlayerProgressSlider
import com.metrolist.shared.viewmodels.PlayerViewModel
import org.jetbrains.compose.resources.stringResource

// Adapts the existing host without owning playback, sheets, menus or lyrics timing.
@Composable
internal fun ApplePlayerAdapter(
    viewModel: PlayerViewModel,
    song: PlayerViewModel.SongUiModel?,
    uiState: PlayerViewModel.PlayerUiState,
    duration: Long,
    isPlaying: Boolean,
    isLoading: Boolean,
    canControlPlayback: Boolean,
    displaysPlayingSong: Boolean,
    volume: Float,
    isCasting: Boolean,
    isBuffering: Boolean,
    active: Boolean,
    nextArtworkUrl: String?,
    artworkCrossfadeProgress: () -> Float,
    artworkModifier: Modifier,
    playPauseModifier: Modifier,
    showLyricsOffsetEditor: Boolean,
    onDoneLyricsOffset: () -> Unit,
    onNavigateToAlbum: (String) -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onClose: () -> Unit,
    onMore: () -> Unit,
    onLike: () -> Unit,
    onLyricsMenu: () -> Unit,
    onOutput: () -> Unit,
    onQueue: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    feedback: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    queueVisible: Boolean = false,
    queueContent: (@Composable () -> Unit)? = null,
) {
    val haptics = rememberMetrolistHaptics()
    fun press(action: () -> Unit) {
        haptics.perform(HapticEvent.PRESS)
        action()
    }
    ApplePlayerContent(
        artworkRequest =
            ArtworkRequest(
                youtubeId = song?.id,
                albumSquareUrl = song?.displayThumbnail,
                artistName = song?.artists?.joinToString { it.displayName },
                albumTitle = song?.album,
            ),
        queueVisible = queueVisible,
        queueContent = queueContent,
        title = song?.title ?: stringResource(Res.string.unknown),
        isExplicit = song?.isExplicit == true,
        artist = {
            PlayerArtistLine(
                artists = song?.artists,
                onNavigateToArtist = onNavigateToArtist,
                style = AppleStyleTypography.playerArtist,
                modifier = modernPlayerMeasuredRow("artist"),
                color = Color.White.copy(alpha = 0.65f),
                iterations = if (active) 1 else 0,
            )
        },
        isPlaying = isPlaying,
        isLoading = isLoading,
        isLiked = song?.isLiked == true,
        canLike = song != null && displaysPlayingSong,
        canControlPlayback = canControlPlayback,
        volume = volume,
        lyricsVisible = uiState.isLyricsVisible,
        isCasting = isCasting,
        active = active,
        nextArtworkUrl = nextArtworkUrl,
        artworkCrossfadeProgress = artworkCrossfadeProgress,
        artworkModifier = artworkModifier,
        playPauseModifier = playPauseModifier,
        onTitleClick = song?.albumId?.let { albumId -> { onNavigateToAlbum(albumId) } },
        onClose = { press(onClose) },
        onMore = { press(onMore) },
        onLike = {
            haptics.toggle(song?.isLiked != true)
            onLike()
        },
        onPrevious = { press(viewModel::previous) },
        onTogglePlay = { press(onTogglePlay) },
        onNext = { press(viewModel::next) },
        onVolumeChange = onVolumeChange,
        onToggleLyrics = {
            haptics.toggle(!uiState.isLyricsVisible)
            viewModel.setLyricsVisible(!uiState.isLyricsVisible)
        },
        onLyricsMenu = { press(onLyricsMenu) },
        onOutput = { press(onOutput) },
        onQueue = { press(onQueue) },
        progress = {
            PlayerProgressSlider(
                viewModel = viewModel,
                duration = duration,
                isPlaying = isPlaying,
                textBackgroundColor = Color.White,
                canSeek = canControlPlayback,
                isCasting = isCasting,
                songId = song?.id,
                progressColor = Color.White.copy(alpha = 0.9f),
                isLive = uiState.isLive,
                modernLayout = true,
                timerTextStyle = AppleStyleTypography.playerTime,
            )
        },
        lyrics = {
            LyricsViewWithPosition(
                viewModel = viewModel,
                lyrics = uiState.lyrics,
                songwriters = uiState.lyricsSongwriters,
                agents = uiState.lyricsAgents,
                provider = uiState.lyricsProvider,
                timingOffsetMs = uiState.lyricsOffsetMs,
                onSeek = viewModel::seekToPosition,
                isLoading = uiState.isLyricsLoading,
                textColor = Color.White,
                isCasting = isCasting,
                isBuffering = isBuffering,
            )
        },
        lyricsOffset = {
            if (showLyricsOffsetEditor) {
                LyricsOffsetEditor(
                    offsetMs = uiState.lyricsOffsetMs,
                    onOffsetChange = { offset -> song?.let { viewModel.setLyricsOffset(it.id, offset) } },
                    onDone = onDoneLyricsOffset,
                    contentColor = Color.White,
                )
            }
        },
        feedback = feedback,
        modifier = modifier,
    )
}
