package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.ui.components.rememberModalSheetState
import com.metrolist.shared.ui.components.ModalBottomSheet
import com.metrolist.shared.ui.components.PlaylistChoice
import com.metrolist.shared.ui.components.PlaylistCoverImage
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ApplePlaylistChooser(playlists: List<PlaylistChoice>, membership: Set<String>, onDismiss: () -> Unit,
    onChoose: (String) -> Unit, selected: Set<String>, completed: Set<String>, failedIds: Set<String>,
    disabled: Set<String>, onAdd: () -> Unit, onCreate: (() -> Unit)?, busy: Boolean, failed: Boolean,
    onCancel: (() -> Unit)?, statusContent: @Composable () -> Unit, modifier: Modifier) {
    AppleSecondaryTheme {
        var query by remember { mutableStateOf("") }
        Column(modifier.fillMaxWidth().fillMaxHeight(0.88f).padding(horizontal = 20.dp)) {
            Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.add_to_playlist), style = AppleStyleTypography.button, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 56.dp))
                ApplePressIconButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(AppleIcons.Close, stringResource(Res.string.close))
                }
            }
            OutlinedTextField(query, { query = it }, singleLine = true, shape = CircleShape,
                placeholder = { Text(stringResource(Res.string.replay_find_playlists)) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
            statusContent()
            if (failed) Text(stringResource(Res.string.playlist_update_failed), color = AppleStyleColors.Muted)
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
                if (onCreate != null) item {
                    Row(Modifier.fillMaxWidth().clickable(enabled = !busy, onClick = onCreate).padding(vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF29292C)), contentAlignment = Alignment.Center) {
                            Icon(AppleIcons.Plus, null, tint = Color.White)
                        }
                        Text(stringResource(Res.string.create_playlist), style = AppleStyleTypography.row)
                    }
                }
                item { Text(stringResource(Res.string.playlists), style = AppleStyleTypography.title, modifier = Modifier.padding(vertical = 16.dp)) }
                items(playlists.filter { it.title.contains(query, ignoreCase = true) }, key = { it.id }) { playlist ->
                    val enabled = !busy && playlist.id !in completed && playlist.id !in disabled
                    Row(Modifier.fillMaxWidth().clickable(enabled = enabled) { onChoose(playlist.id) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        PlaylistCoverImage(playlist.artwork, Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)))
                        Column(Modifier.weight(1f)) {
                            Text(playlist.title, style = AppleStyleTypography.row, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val subtitle = when (playlist.id) {
                                in failedIds -> stringResource(Res.string.playlist_update_failed)
                                in completed -> stringResource(Res.string.done)
                                in membership -> stringResource(Res.string.already_in_playlist_name, playlist.title)
                                else -> playlist.songCount?.let { pluralStringResource(Res.plurals.song_count, it, it) } ?: playlist.author
                            }
                            subtitle?.let { Text(it, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted) }
                        }
                        Checkbox(checked = playlist.id in selected, onCheckedChange = null, enabled = enabled)
                    }
                }
            }
            if (busy) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).size(24.dp), color = Color.White, strokeWidth = 2.dp)
            ApplePressButton(onClick = onAdd, enabled = !busy && selected.any { it !in completed }, shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) { Text(stringResource(Res.string.add)) }
            if (busy && onCancel != null) ApplePressTextButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) { Text(stringResource(Res.string.cancel)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplePlaylistCreateSheet(name: String, onNameChange: (String) -> Unit, onDismiss: () -> Unit, onSave: () -> Unit,
    busy: Boolean, failed: Boolean, covers: List<String>, selectedCover: String?, onCoverChange: (String) -> Unit,
    title: String? = null, destination: @Composable () -> Unit) {
    AppleSecondaryTheme {
        ModalBottomSheet(onDismissRequest = { if (!busy) onDismiss() },
            sheetState = rememberModalSheetState(confirmValueChange = { !busy || it != SheetValue.Hidden })) {
            Column(Modifier.fillMaxWidth().fillMaxHeight(0.88f).imePadding(), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    ApplePressIconButton(onClick = onDismiss, enabled = !busy) { Icon(AppleIcons.Close, stringResource(Res.string.cancel)) }
                    Text(title ?: stringResource(Res.string.create_playlist), style = AppleStyleTypography.button, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    ApplePressIconButton(onClick = onSave, enabled = name.isNotBlank() && !busy) { Icon(AppleIcons.Checkmark, stringResource(Res.string.save)) }
                }
                if (covers.isNotEmpty()) LazyRow(contentPadding = PaddingValues(horizontal = 32.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(covers.distinct()) { cover ->
                        Column(Modifier.width(210.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            PlaylistCoverImage(cover, Modifier.size(210.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled = !busy) { onCoverChange(cover) })
                            if (cover == selectedCover) Icon(AppleIcons.Checkmark, stringResource(Res.string.done), Modifier.padding(top = 12.dp).size(18.dp))
                        }
                    }
                } else Box(Modifier.padding(horizontal = 48.dp).fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF242426)), contentAlignment = Alignment.Center) { Icon(AppleIcons.Queue, null, Modifier.size(64.dp)) }
                OutlinedTextField(name, onNameChange, singleLine = true, enabled = !busy,
                    placeholder = { Text(stringResource(Res.string.playlist_name)) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    textStyle = AppleStyleTypography.title.copy(textAlign = TextAlign.Center))
                Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    destination()
                    if (busy) CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                    if (failed) Text(stringResource(Res.string.playlist_update_failed), color = AppleStyleColors.Muted)
                }
            }
        }
    }
}
