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
import com.metrolist.shared.ui.player.LocalPlayerPlatform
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
    onLyricsMenu: () -> Unit,
    onComments: () -> Unit,
    onQueue: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    feedback: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    squareArtwork: Boolean = false,
    queueVisible: Boolean = false,
    queueContent: (@Composable () -> Unit)? = null,
    videoContent: (@Composable (Modifier) -> Unit)? = null,
) {
    val haptics = rememberMetrolistHaptics()
    val platform = LocalPlayerPlatform.current
    val downloadAction = song?.toSongItem()?.let { platform.songDownloadAction(it) }
    fun press(action: () -> Unit) {
        haptics.perform(HapticEvent.PRESS)
        action()
    }
    ApplePlayerContent(
        videoContent = videoContent,
        squareArtwork = squareArtwork,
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
        isDownloaded = downloadAction?.first == true,
        canDownload = song != null && !song.isLocal && displaysPlayingSong,
        canControlPlayback = canControlPlayback,
        volume = volume,
        lyricsVisible = uiState.isLyricsVisible,
        active = active,
        nextArtworkUrl = nextArtworkUrl,
        artworkCrossfadeProgress = artworkCrossfadeProgress,
        artworkModifier = artworkModifier,
        playPauseModifier = playPauseModifier,
        onTitleClick = song?.albumId?.let { albumId -> { onNavigateToAlbum(albumId) } },
        onClose = { press(onClose) },
        onMore = { press(onMore) },
        onDownload = {
            haptics.perform(HapticEvent.PRESS)
            downloadAction?.second?.invoke()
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
        onComments = { press(onComments) },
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
