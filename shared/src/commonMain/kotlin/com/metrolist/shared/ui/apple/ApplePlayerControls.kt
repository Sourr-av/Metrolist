package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_lyrics_options
import com.metrolist.shared.generated.resources.mute
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.output_device
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.unmute
import com.metrolist.shared.generated.resources.volume
import com.metrolist.shared.settings.SliderStyle
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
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
) {
    Box(
        modifier.size(size).clip(CircleShape)
            .background(if (glass) AppleStyleColors.Glass else Color.Transparent)
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = tint.copy(alpha = if (enabled) tint.alpha else 0.35f), modifier = Modifier.size(glyphSize))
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
) = AppleIconButton(icon, label, onClick, modifier, enabled, selected, glass = true, size = 40.dp, glyphSize = 20.dp)
@Composable
internal fun ApplePlayerControls(
    isPlaying: Boolean,
    isLoading: Boolean,
    canControlPlayback: Boolean,
    volume: Float,
    lyricsVisible: Boolean,
    isCasting: Boolean,
    playPauseModifier: Modifier,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleLyrics: () -> Unit,
    onLyricsMenu: () -> Unit,
    onOutput: () -> Unit,
    onQueue: () -> Unit,
) {
    val volumeLabel = stringResource(Res.string.volume)
    Column {
        Row(
            Modifier.fillMaxWidth().height(ApplePlayerMetrics.TransportHeight),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppleIconButton(AppleIcons.Previous, stringResource(Res.string.previous), onPrevious,
                enabled = canControlPlayback, size = 72.dp, glyphSize = 44.dp)
            Box(playPauseModifier.size(80.dp), contentAlignment = Alignment.Center) {
                if (isLoading && canControlPlayback) {
                    ContainedLoadingIndicator(Modifier.size(48.dp), containerColor = Color.Transparent, indicatorColor = AppleStyleColors.Text)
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
                        onClick = onTogglePlay, size = 80.dp, glyphSize = 52.dp,
                    )
                }
            }
            AppleIconButton(AppleIcons.Next, stringResource(Res.string.next), onNext,
                enabled = canControlPlayback, size = 72.dp, glyphSize = 44.dp)
        }
        Spacer(Modifier.height(ApplePlayerMetrics.TransportToVolume))
        Row(Modifier.fillMaxWidth().height(ApplePlayerMetrics.VolumeHeight), verticalAlignment = Alignment.CenterVertically) {
            Icon(AppleIcons.SpeakerLow, null, tint = AppleStyleColors.Muted, modifier = Modifier.size(18.dp))
            Box(Modifier.weight(1f).height(24.dp), contentAlignment = Alignment.Center) {
                PlaybackProgressSlider(
                    value = volume, onValueChange = onVolumeChange, onValueChangeFinished = {}, isPlaying = false,
                    modifier = Modifier.fillMaxWidth().requiredHeight(48.dp).semantics { contentDescription = volumeLabel },
                    showThumb = false, style = SliderStyle.LINEAR,
                    colors = SliderDefaults.colors(
                        thumbColor = AppleStyleColors.Text, activeTrackColor = AppleStyleColors.Secondary,
                        inactiveTrackColor = AppleStyleColors.Divider,
                    ),
                    trackThicknessDp = 4f, animate = false,
                )
            }
            Icon(AppleIcons.SpeakerHigh, null, tint = AppleStyleColors.Muted, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(ApplePlayerMetrics.VolumeToActions))
        Row(Modifier.fillMaxWidth().height(ApplePlayerMetrics.ActionsHeight),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            val lyricsLabel = stringResource(Res.string.lyrics)
            val lyricsMenuLabel = stringResource(Res.string.more_lyrics_options)
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .background(if (lyricsVisible) AppleStyleColors.Glass else Color.Transparent)
                    .semantics { selected = lyricsVisible }
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                        role = Role.Button, onClick = onToggleLyrics, onClickLabel = lyricsLabel,
                        onLongClick = onLyricsMenu, onLongClickLabel = lyricsMenuLabel,
                    ), contentAlignment = Alignment.Center,
            ) { Icon(AppleIcons.Lyrics, lyricsLabel, tint = AppleStyleColors.Secondary) }
            AppleIconButton(AppleIcons.Output, stringResource(Res.string.output_device), onOutput,
                selected = isCasting, tint = if (isCasting) AppleStyleColors.Text else AppleStyleColors.Secondary)
            AppleIconButton(AppleIcons.Queue, stringResource(Res.string.queue), onQueue, tint = AppleStyleColors.Secondary)
        }
    }
}
