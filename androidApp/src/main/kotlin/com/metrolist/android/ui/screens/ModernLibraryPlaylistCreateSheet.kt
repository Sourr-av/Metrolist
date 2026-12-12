package com.metrolist.android.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.metrolist.android.viewmodels.LibraryViewModel
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.android_auto_youtube_playlist
import com.metrolist.shared.generated.resources.local_playlist
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.apple.ApplePlaylistCreateSheet
import org.jetbrains.compose.resources.stringResource

/** The root Library + uses the existing modern sheet and stored-playlist creation path. */
@Composable
internal fun ModernLibraryPlaylistCreateSheet(
    viewModel: LibraryViewModel,
    onDismiss: () -> Unit,
    onCreated: (String) -> Unit,
) {
    val remoteAvailable = remember { GlobalYouTubeRepository.instance.canManagePlaylists() }
    var local by rememberSaveable { mutableStateOf(!remoteAvailable) }
    var name by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val active = remember { mutableStateOf(true) }
    val currentOnCreated by rememberUpdatedState(onCreated)
    DisposableEffect(Unit) {
        active.value = true
        onDispose { active.value = false }
    }
    ApplePlaylistCreateSheet(
        name = name,
        onNameChange = { name = it; failed = false },
        onDismiss = onDismiss,
        onSave = {
            if (!busy && name.isNotBlank()) {
                busy = true
                failed = false
                viewModel.createPlaylist(name.trim(), local) { result ->
                    // Navigation may have removed Library while the request was running.
                    if (active.value) {
                        busy = false
                        result.onSuccess(currentOnCreated).onFailure { failed = true }
                    }
                }
            }
        },
        busy = busy,
        failed = failed,
        covers = emptyList(),
        selectedCover = null,
        onCoverChange = {},
        destination = {
            if (remoteAvailable) {
                Row(Modifier.fillMaxWidth().toggleable(
                    value = local, enabled = !busy, role = Role.Checkbox, onValueChange = { local = it },
                ), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = local, onCheckedChange = null, enabled = !busy)
                    Text(stringResource(Res.string.local_playlist))
                }
            }
            Text(stringResource(if (local) Res.string.local_playlist else Res.string.android_auto_youtube_playlist))
        },
    )
}
