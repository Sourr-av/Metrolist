package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.comments
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_lyrics_options
import com.metrolist.shared.generated.resources.mute
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.unmute
import com.metrolist.shared.generated.resources.volume
import com.metrolist.shared.ui.navigation.navigationPopupSource
import com.metrolist.shared.settings.SliderStyle
import com.metrolist.shared.ui.components.sliders.PlaybackProgressSlider
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    glass: Boolean = false,
    size: Dp = 48.dp,
    glyphSize: Dp = 24.dp,
    tint: Color = AppleStyleColors.Text,
    glassFill: Color = AppleStyleGlass.PlayerFill,
    glyphWidth: Dp = glyphSize,
    glyphHeight: Dp = glyphSize,
    glyphModifier: Modifier = Modifier,
    clipContent: Boolean = true,
) {
    val interactions = remember { MutableInteractionSource() }
    val foreground = if (glass) Color.White.copy(alpha = tint.alpha) else tint
    Box(
        modifier.size(size)
            .then(if (!glass) Modifier.navigationPopupSource(CircleShape) else Modifier)
            .applePressResponse(interactions, enabled, clipContent = glass || clipContent)
            .then(if (glass) Modifier.appleGlass(CircleShape, glassFill) else if (clipContent) Modifier.clip(CircleShape) else Modifier)
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = foreground.copy(alpha = if (enabled) foreground.alpha else 0.35f), modifier = Modifier.size(glyphWidth, glyphHeight).then(glyphModifier))
    }
}

@Composable
internal fun AppleRoundButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
) = AppleIconButton(icon, label, onClick, modifier, enabled, selected, glass = true, size = 40.dp, glyphSize = 20.dp, glassFill = AppleStyleGlass.ArtworkFill)
@Composable
internal fun ApplePlayerControls(
    isPlaying: Boolean,
    isLoading: Boolean,
    canControlPlayback: Boolean,
    volume: Float,
    lyricsVisible: Boolean,
    playPauseModifier: Modifier,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleLyrics: () -> Unit,
    onLyricsMenu: () -> Unit,
    onComments: () -> Unit,
    onQueue: () -> Unit,
    queueVisible: Boolean = false,
) {
    val volumeLabel = stringResource(Res.string.volume)
    Column {
        Box(Modifier.fillMaxWidth().height(ApplePlayerMetrics.TransportHeight)
            .then(modernPlayerMeasuredRow("transport")), contentAlignment = Alignment.Center) {
            Row(
                Modifier.fillMaxWidth().playerControlSidePadding(0.26f, 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppleIconButton(AppleIcons.Previous, stringResource(Res.string.previous), onPrevious,
                    enabled = canControlPlayback, size = 48.dp, glyphWidth = 46.dp, glyphHeight = 28.dp,
                    tint = Color.White.copy(alpha = 0.88f))
                Box(playPauseModifier.size(48.dp), contentAlignment = Alignment.Center) {
                    if (isLoading && canControlPlayback) {
                        CircularProgressIndicator(Modifier.size(28.dp), color = AppleStyleColors.Text, strokeWidth = 2.dp)
                    } else {
                        AppleIconButton(
                            icon = when {
                                !canControlPlayback && volume <= 0.01f -> AppleIcons.SpeakerHigh
                                !canControlPlayback -> AppleIcons.SpeakerMuted
                                isPlaying -> AppleIcons.Pause
                                else -> AppleIcons.Play
                            },
                            label = stringResource(when {
                                !canControlPlayback && volume <= 0.01f -> Res.string.unmute
                                !canControlPlayback -> Res.string.mute
                                isPlaying -> Res.string.pause
                                else -> Res.string.play
                            }),
                            onClick = onTogglePlay, size = 48.dp, glyphWidth = 36.dp, glyphHeight = 44.dp, tint = Color.White,
                            clipContent = false,
                            glyphModifier = Modifier.playerMorphElement(PlayerMorphPart.Play, expanded = true),
                        )
                    }
                }
                AppleIconButton(AppleIcons.Next, stringResource(Res.string.next), onNext,
                    enabled = canControlPlayback, size = 48.dp, glyphWidth = 46.dp, glyphHeight = 28.dp,
                    tint = Color.White.copy(alpha = 0.88f))
            }
        }
        Spacer(Modifier.height(ApplePlayerMetrics.TransportToVolume))
        // Correct the small observed ink overhang relative to the seek bar's rendered ends.
        // Keep this inside the existing column; the taller slider touch target is unchanged.
        Row(Modifier.fillMaxWidth().height(ApplePlayerMetrics.VolumeHeight).padding(horizontal = 2.dp)
            .then(modernPlayerMeasuredRow("volume")), verticalAlignment = Alignment.CenterVertically) {
            Icon(AppleIcons.VolumeLow, null, tint = AppleStyleColors.Muted, modifier = Modifier.size(24.dp).clipToBounds())
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
                PlaybackProgressSlider(
                    value = volume, onValueChange = onVolumeChange, onValueChangeFinished = {}, isPlaying = false,
                    modifier = Modifier.fillMaxWidth().requiredHeight(48.dp).semantics { contentDescription = volumeLabel },
                    showThumb = false, style = SliderStyle.LINEAR,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White.copy(alpha = 0.9f), activeTrackColor = Color.White.copy(alpha = 0.9f),
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                    ),
                    trackThicknessDp = 4f, animate = false, edgeAlignedTrack = true,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(AppleIcons.VolumeHigh, null, tint = AppleStyleColors.Muted, modifier = Modifier.size(24.dp).clipToBounds())
        }
        Spacer(Modifier.height(ApplePlayerMetrics.VolumeToActions))
        Box(Modifier.fillMaxWidth().height(ApplePlayerMetrics.ActionsHeight)
            .then(modernPlayerMeasuredRow("utilities")), contentAlignment = Alignment.Center) {
            Row(Modifier.fillMaxWidth().playerControlSidePadding(0.24f, 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val lyricsLabel = stringResource(Res.string.lyrics)
                val lyricsMenuLabel = stringResource(Res.string.more_lyrics_options)
                val lyricsInteractions = remember { MutableInteractionSource() }
                Box(
                    Modifier.size(40.dp).applePressResponse(lyricsInteractions)
                        .background(if (lyricsVisible) Color.White.copy(alpha = 0.16f) else Color.Transparent, CircleShape)
                        .semantics { selected = lyricsVisible }
                        .combinedClickable(
                            interactionSource = lyricsInteractions, indication = null,
                            role = Role.Button, onClick = onToggleLyrics, onClickLabel = lyricsLabel,
                            onLongClick = onLyricsMenu, onLongClickLabel = lyricsMenuLabel,
                        ), contentAlignment = Alignment.Center,
                ) { Icon(AppleIcons.Lyrics, lyricsLabel,
                    tint = Color.White.copy(alpha = if (lyricsVisible) 1f else 0.6f), modifier = Modifier.size(22.dp)) }
                AppleIconButton(AppleIcons.Comments, stringResource(Res.string.comments), onComments,
                    size = 40.dp, glyphSize = 22.dp, tint = Color.White.copy(alpha = 0.6f))
                AppleIconButton(AppleIcons.Queue, stringResource(Res.string.queue), onQueue,
                    selected = queueVisible, size = 40.dp, glyphSize = 22.dp,
                    tint = Color.White.copy(alpha = if (queueVisible) 1f else 0.6f))
            }
        }
    }
}

/** Keep the same proportional centres without subcomposing the controls during measurement. */
private fun Modifier.playerControlSidePadding(fraction: Float, halfButtonWidth: Dp): Modifier =
    layout { measurable, constraints ->
        val screenWidth = constraints.maxWidth.toDp() + ApplePlayerMetrics.ColumnInset * 2
        val gap = (screenWidth * fraction - ApplePlayerMetrics.ColumnInset - halfButtonWidth)
            .coerceAtLeast(0.dp).roundToPx()
        val child = measurable.measure(constraints.offset(horizontal = -gap * 2))
        layout(constraints.constrainWidth(child.width + gap * 2), child.height) {
            child.placeRelative(gap, 0)
        }
    }
