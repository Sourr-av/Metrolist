package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.materialSymbol
import org.jetbrains.compose.resources.stringResource

private val ModernSkipIcon by lazy {
    materialSymbol(
        name = "ModernSkip",
        pathData = "M120-240v-480l320 240-320 240Zm360 0v-480l320 240-320 240Z",
    )
}

@Composable
internal fun AppleRoundButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(48.dp).clip(CircleShape)
            .background(Color.White.copy(alpha = if (selected) 0.24f else 0.1f))
            .semantics { this.selected = selected },
    ) {
        Icon(icon, label, tint = Color.White.copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.size(24.dp))
    }
}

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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious, enabled = canControlPlayback, modifier = Modifier.size(72.dp)) {
                Icon(
                    ModernSkipIcon,
                    stringResource(Res.string.previous),
                    tint = Color.White.copy(alpha = if (canControlPlayback) 1f else 0.3f),
                    modifier = Modifier.size(44.dp).graphicsLayer { scaleX = -1f },
                )
            }
            IconButton(onClick = onTogglePlay, modifier = playPauseModifier.size(80.dp)) {
                if (isLoading && canControlPlayback) {
                    ContainedLoadingIndicator(
                        modifier = Modifier.size(48.dp),
                        containerColor = Color.Transparent,
                        indicatorColor = Color.White,
                    )
                } else {
                    Icon(
                        imageVector =
                            when {
                                !canControlPlayback && volume <= 0.01f -> MetrolistIcons.AutoMirrored.Filled.VolumeUp
                                !canControlPlayback -> MetrolistIcons.AutoMirrored.Filled.VolumeOff
                                isPlaying -> MetrolistIcons.Rounded.Pause
                                else -> MetrolistIcons.Rounded.PlayArrow
                            },
                        contentDescription =
                            stringResource(
                                when {
                                    !canControlPlayback && volume <= 0.01f -> Res.string.unmute
                                    !canControlPlayback -> Res.string.mute
                                    isPlaying -> Res.string.pause
                                    else -> Res.string.play
                                },
                            ),
                        tint = Color.White,
                        modifier = Modifier.size(64.dp),
                    )
                }
            }
            IconButton(onClick = onNext, enabled = canControlPlayback, modifier = Modifier.size(72.dp)) {
                Icon(
                    ModernSkipIcon,
                    stringResource(Res.string.next),
                    tint = Color.White.copy(alpha = if (canControlPlayback) 1f else 0.3f),
                    modifier = Modifier.size(44.dp),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(MetrolistIcons.AutoMirrored.Filled.VolumeDown, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(20.dp))
            PlaybackProgressSlider(
                value = volume,
                onValueChange = onVolumeChange,
                onValueChangeFinished = {},
                isPlaying = false,
                modifier = Modifier.weight(1f).semantics { contentDescription = volumeLabel },
                showThumb = false,
                style = SliderStyle.LINEAR,
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White.copy(alpha = 0.7f)),
                trackThicknessDp = 4f,
                animate = false,
            )
            Icon(MetrolistIcons.AutoMirrored.Filled.VolumeUp, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(20.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            val lyricsLabel = stringResource(Res.string.lyrics)
            val lyricsMenuLabel = stringResource(Res.string.more_lyrics_options)
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .background(if (lyricsVisible) Color.White.copy(alpha = 0.2f) else Color.Transparent)
                    .semantics { selected = lyricsVisible }
                    .combinedClickable(
                        role = Role.Button,
                        onClick = onToggleLyrics,
                        onClickLabel = lyricsLabel,
                        onLongClick = onLyricsMenu,
                        onLongClickLabel = lyricsMenuLabel,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MetrolistIcons.Outlined.Lyrics, lyricsLabel, tint = Color.White.copy(alpha = 0.8f))
            }
            IconButton(onClick = onOutput, modifier = Modifier.size(48.dp)) {
                Icon(
                    MetrolistIcons.Outlined.Cast,
                    stringResource(Res.string.output_device),
                    tint = if (isCasting) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.8f),
                )
            }
            IconButton(onClick = onQueue, modifier = Modifier.size(48.dp)) {
                Icon(MetrolistIcons.AutoMirrored.Filled.List, stringResource(Res.string.queue), tint = Color.White.copy(alpha = 0.8f))
            }
        }
    }
}
