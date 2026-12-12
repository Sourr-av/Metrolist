package com.metrolist.shared.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.metrolist.shared.settings.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.ui.apple.*
import com.metrolist.shared.ui.components.ExplicitBadge
import com.metrolist.shared.ui.components.currentSongSemantics
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.SongStatusIcons
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.navigationPopupSource
import org.jetbrains.compose.resources.stringResource

/** Set only inside the modern portrait player, not legacy queue sheets/desktop/TV. */
internal val LocalAppleQueueInline = staticCompositionLocalOf { false }

@Composable
internal fun AppleQueueHeader(state: QueueScreenState, onEvent: (QueueEvent) -> Unit) {
    val track = state.tracks.firstOrNull { it.entryKey == state.currentEntryKey }
    var options by remember { mutableStateOf(false) }
    if (track != null) Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(url = track.thumbnailUrl, modifier = Modifier.size(60.dp).playerMorphElement(PlayerMorphPart.Artwork, expanded = true, cornerRadius = 6.dp), contentDescription = null)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).appleButtonGlassSource()) {
            Text(track.title, modifier = Modifier.playerMorphElement(PlayerMorphPart.Title, expanded = true), style = AppleStyleTypography.miniTitle, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, modifier = Modifier.playerMorphElement(PlayerMorphPart.Artist, expanded = true), style = AppleStyleTypography.collectionSubtitle, color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        AppleIconButton(if (track.isLiked) AppleIcons.StarFilled else AppleIcons.Star,
            stringResource(if (track.isLiked) Res.string.unlike else Res.string.action_like),
            { onEvent(QueueEvent.ToggleTrackLike(track.entryKey)) }, glass = true, size = 36.dp, glyphSize = 18.dp)
        Spacer(Modifier.width(8.dp))
        AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options),
            { onEvent(QueueEvent.OpenTrackMenu(track.entryKey)) }, modifier = Modifier.navigationPopupSource(),
            glass = true, size = 36.dp, glyphSize = 18.dp)
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            // Keep secondary queue operations available from the title, without another overflow button.
            Text(state.playlist?.name ?: stringResource(Res.string.queue), style = AppleStyleTypography.title,
                color = Color.White, modifier = Modifier.fillMaxWidth().appleButtonGlassSource()
                    .combinedClickable(onClick = { options = true }, onLongClick = { options = true }),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            DropdownMenu(expanded = options, onDismissRequest = { options = false }) {
                DropdownMenuItem(text = { Text(stringResource(if (Settings.shared.isQueueLocked) Res.string.unlock_queue else Res.string.lock_queue)) },
                    onClick = { options = false; Settings.shared.isQueueLocked = !Settings.shared.isQueueLocked })
                DropdownMenuItem(text = { Text(stringResource(Res.string.select_all)) },
                    onClick = { options = false; onEvent(QueueEvent.SelectAll) })
                state.chips.forEach { chip ->
                    DropdownMenuItem(text = { Text(chip.title) }, enabled = state.canControlPlayback,
                        onClick = { options = false; onEvent(QueueEvent.SelectChip(chip.id)) })
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            AppleIconButton(AppleIcons.Shuffle, stringResource(Res.string.shuffle),
                { onEvent(QueueEvent.ToggleShuffle) }, enabled = state.canControlPlayback,
                selected = state.isShuffleOn, glass = true, size = 32.dp, glyphSize = 16.dp,
                tint = Color.White.copy(alpha = if (state.isShuffleOn) 1f else 0.6f))
            AppleIconButton(if (state.repeatMode == 1) AppleIcons.RepeatOne else AppleIcons.Repeat,
                stringResource(when (state.repeatMode) {
                    1 -> Res.string.repeat_mode_one; 2 -> Res.string.repeat_mode_all; else -> Res.string.repeat_mode_off
                }), { onEvent(QueueEvent.CycleRepeat) }, enabled = state.canControlPlayback,
                selected = state.repeatMode != 0, glass = true, size = 32.dp, glyphSize = 16.dp,
                tint = Color.White.copy(alpha = if (state.repeatMode != 0) 1f else 0.6f))
            AppleIconButton(MetrolistIcons.Outlined.Bedtime, stringResource(Res.string.sleep_timer),
                { onEvent(QueueEvent.ToggleSleepTimer) }, enabled = state.canControlPlayback,
                glass = true, size = 32.dp, glyphSize = 16.dp)
        }
    }
}

@Composable
internal fun AppleQueueTrackRow(track: QueueTrack, current: Boolean, playing: Boolean, selected: Boolean,
    reorderable: Boolean, onEvent: (QueueEvent) -> Unit, onClick: () -> Unit,
    modifier: Modifier, dragHandleModifier: Modifier) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
        .background(if (selected || current) Color.White.copy(alpha = 0.08f) else Color.Transparent)
        .currentSongSemantics(current, playing).semantics { this.selected = selected }
        .navigationPopupSource(RoundedCornerShape(6.dp))
        .combinedClickable(onClick = onClick, onLongClick = { onEvent(QueueEvent.OpenTrackMenu(track.entryKey)) })
        .padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(url = track.thumbnailUrl, modifier = Modifier.size(46.dp).clip(RoundedCornerShape(5.dp)), contentDescription = null)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).appleButtonGlassSource()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(track.title, style = AppleStyleTypography.collectionRow, color = Color.White,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (track.isExplicit) { Spacer(Modifier.width(4.dp)); ExplicitBadge() }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (track.isDownloaded) {
                    Icon(SongStatusIcons.Downloaded, stringResource(Res.string.filter_downloaded),
                        tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(10.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(track.artist, style = AppleStyleTypography.caption, color = Color.White.copy(alpha = 0.6f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (selected) Icon(AppleIcons.Checkmark, null, tint = Color.White, modifier = Modifier.size(20.dp))
        if (track.canRemove) Icon(MetrolistIcons.Filled.DragHandle,
            stringResource(if (reorderable) Res.string.queue_move_hint else Res.string.lock_queue),
            modifier = Modifier.size(40.dp).then(dragHandleModifier).padding(10.dp),
            tint = Color.White.copy(alpha = if (reorderable) 0.35f else 0.15f))
        else AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options),
            { onEvent(QueueEvent.OpenTrackMenu(track.entryKey)) }, size = 36.dp, glyphSize = 18.dp)
    }
}
