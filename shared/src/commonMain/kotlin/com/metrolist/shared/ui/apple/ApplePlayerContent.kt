package com.metrolist.shared.ui.apple

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.components.ExplicitBadge
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_download
import com.metrolist.shared.generated.resources.remove_download
import com.metrolist.shared.generated.resources.collapse
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.unlike
import com.metrolist.shared.ui.navigation.navigationPopupSource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ApplePlayerContent(
    artworkRequest: ArtworkRequest,
    title: String,
    artist: @Composable () -> Unit,
    isPlaying: Boolean,
    isLoading: Boolean,
    isDownloaded: Boolean,
    canDownload: Boolean,
    canControlPlayback: Boolean,
    volume: Float,
    lyricsVisible: Boolean,
    active: Boolean,
    nextArtworkUrl: String?,
    artworkCrossfadeProgress: () -> Float,
    artworkModifier: Modifier,
    playPauseModifier: Modifier,
    onTitleClick: (() -> Unit)?,
    onClose: () -> Unit,
    onMore: () -> Unit,
    onDownload: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleLyrics: () -> Unit,
    onLyricsMenu: () -> Unit,
    onComments: () -> Unit,
    onQueue: () -> Unit,
    progress: @Composable () -> Unit,
    lyrics: @Composable () -> Unit,
    lyricsOffset: @Composable () -> Unit,
    feedback: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isExplicit: Boolean = false,
    squareArtwork: Boolean = false,
    queueVisible: Boolean = false,
    queueContent: (@Composable () -> Unit)? = null,
    videoContent: (@Composable (Modifier) -> Unit)? = null,
) {
    val artwork = LocalArtworkProvider.current.artwork(artworkRequest)
    val playerGlass = LocalAppleGlassBackdrop.current
    val menuLayout = LocalApplePlayerMenuLayout.current
    DisposableEffect(queueVisible, menuLayout) {
        onDispose { menuLayout?.queueBounds = null }
    }
    val layoutLog = rememberModernPlayerLayoutLog()
    var normalControlsHeightPx by remember { mutableIntStateOf(0) }
    AppleButtonGlassScope {
        AppleStyleTheme {
            CompositionLocalProvider(LocalModernPlayerLayoutLog provides layoutLog) {
                Box(modifier.fillMaxSize().then(modernPlayerMeasuredRow("playerViewport"))) {
                    AppleSplitArtworkBackground(
                        artwork = artwork, lyricsVisible = lyricsVisible || queueVisible,
                        squareArtwork = squareArtwork, controlsHeightPx = normalControlsHeightPx,
                        nextArtworkUrl = nextArtworkUrl, artworkCrossfadeProgress = artworkCrossfadeProgress,
                        active = active, artworkModifier = artworkModifier, feedback = feedback,
                        videoContent = videoContent,
                        modifier = if (playerGlass != null) Modifier.appleGlassSource(playerGlass) else Modifier,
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
                        Modifier.align(Alignment.BottomCenter)
                            .then(if (lyricsVisible || queueVisible) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                            .onSizeChanged { if (!lyricsVisible && !queueVisible) normalControlsHeightPx = it.height }
                            .navigationBarsPadding().padding(horizontal = ApplePlayerMetrics.ColumnInset)
                            .padding(bottom = ApplePlayerMetrics.BottomPadding)
                            .then(modernPlayerMeasuredRow("bottomBlock")),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        if (queueVisible && queueContent != null) {
                            Box(Modifier.weight(1f).fillMaxWidth().statusBarsPadding().padding(top = 40.dp)
                                .onGloballyPositioned { menuLayout?.queueBounds = it.boundsInWindow() }) { queueContent() }
                        } else if (lyricsVisible) {
                            AppleLyricsContent(
                                artworkUrl = artwork.albumSquareUrl, title = title, artist = artist, onMore = onMore,
                                modifier = Modifier.weight(1f).statusBarsPadding().padding(top = 40.dp), lyrics = lyrics,
                            )
                            lyricsOffset()
                        } else {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f).clipToBounds().appleButtonGlassSource()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // Marquee updates in place; visibility must not discard the morph endpoint.
                                        key(artworkRequest.youtubeId, title) {
                                            Text(
                                                text = title, style = AppleStyleTypography.playerTitle,
                                                color = AppleStyleColors.Text, maxLines = 1, softWrap = false,
                                                modifier = Modifier.weight(1f, fill = false).playerMorphElement(PlayerMorphPart.Title, expanded = true).clipToBounds().then(modernPlayerMeasuredRow("title")).basicMarquee(iterations = if (active) Int.MAX_VALUE else 0,
                                                    initialDelayMillis = 3000, velocity = 22.dp)
                                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,
                                                        enabled = onTitleClick != null) { onTitleClick?.invoke() },
                                            )
                                        }
                                        if (isExplicit) {
                                            Spacer(Modifier.size(4.dp))
                                            ExplicitBadge()
                                        }
                                    }
                                    Box(Modifier.playerMorphElement(PlayerMorphPart.Artist, expanded = true)) { artist() }
                                }
                                Spacer(Modifier.size(12.dp))
                                AppleIconButton(
                                    if (isDownloaded) AppleIcons.StarFilled else AppleIcons.Star,
                                    stringResource(if (isDownloaded) Res.string.remove_download else Res.string.action_download),
                                    onDownload, selected = isDownloaded, enabled = canDownload,
                                    glass = true, size = 36.dp, glyphSize = 18.dp, tint = Color.White.copy(alpha = 0.9f),
                                )
                                Spacer(Modifier.size(10.dp))
                                AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options), onMore,
                                    modifier = Modifier.navigationPopupSource(),
                                    glass = true, size = 36.dp, glyphSize = 18.dp, tint = Color.White.copy(alpha = 0.9f))
                            }
                            Spacer(Modifier.height(ApplePlayerMetrics.TitleToProgress))
                        }
                        progress()
                        Spacer(Modifier.height(ApplePlayerMetrics.ProgressToTransport))
                        ApplePlayerControls(
                            isPlaying = isPlaying, isLoading = isLoading, canControlPlayback = canControlPlayback,
                            volume = volume, lyricsVisible = lyricsVisible,
                            queueVisible = queueVisible,
                            playPauseModifier = playPauseModifier, onPrevious = onPrevious, onTogglePlay = onTogglePlay,
                            onNext = onNext, onVolumeChange = onVolumeChange, onToggleLyrics = onToggleLyrics,
                            onLyricsMenu = onLyricsMenu, onComments = onComments, onQueue = onQueue,
                        )
                    }
                }
            }
        }
    }
}

/** Used by host-owned transient status overlays outside the main modern subtree. */
@Composable
internal fun ApplePlayerStatusText(text: String, modifier: Modifier = Modifier) {
    AppleStyleTheme {
        Text(text, modifier = modifier, style = AppleStyleTypography.button, color = AppleStyleColors.Text)
    }
}
