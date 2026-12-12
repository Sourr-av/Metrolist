package com.metrolist.android.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.playlist.createStoredLocalPlaylist
import com.metrolist.shared.playlist.createStoredPlaylist
import com.metrolist.shared.playlist.deleteStoredPlaylist
import com.metrolist.shared.playlist.renameStoredPlaylist
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.viewmodels.LibraryViewModel
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val database: MusicDatabase,
) : ViewModel() {
    // The root owns this wrapper even on Home. Do not start the shared model's
    // full remote reconciliation until Library content or a Library action needs it.
    private val sharedViewModelDelegate = lazy { LibraryViewModel(viewModelScope, database) }
    private val sharedViewModel by sharedViewModelDelegate
    val uiState get() = sharedViewModel.uiState
    val presentation get() = sharedViewModel.presentation
    val contentMatchedSongs get() = sharedViewModel.contentMatchedSongs
    val contentSearchHasMore get() = sharedViewModel.contentSearchHasMore

    fun loadMoreContentMatches() = sharedViewModel.loadMoreContentMatches()

    fun setSearchDescending(descending: Boolean) = sharedViewModel.setSearchDescending(descending)

    fun setSearchQuery(query: String) = sharedViewModel.setSearchQuery(query)

    fun setActive(active: Boolean) {
        if (active || sharedViewModelDelegate.isInitialized()) sharedViewModel.setActive(active)
    }

    fun refresh(force: Boolean = true) = sharedViewModel.refresh(force)

    fun refreshAfterHomeLoaded() = sharedViewModel.refreshAfterHomeLoaded()

    fun createPlaylist(
        name: String,
        local: Boolean,
        onResult: (Result<String>) -> Unit,
    ) {
        viewModelScope.launch {
            val result =
                if (local) {
                    createStoredLocalPlaylist(database, name).map { it.id }
                } else {
                    val repository = GlobalYouTubeRepository.instance
                    if (repository.canManagePlaylists()) {
                        createStoredPlaylist(database, repository, name)
                    } else {
                        Result.failure(IllegalStateException())
                    }
                }
            if (result.isSuccess) refresh()
            onResult(result)
        }
    }

    fun renamePlaylist(
        playlist: PlaylistItem,
        name: String,
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val result = renameStoredPlaylist(database, GlobalYouTubeRepository.instance, playlist.id, name)
            if (result.isSuccess) refresh()
            onResult(result)
        }
    }

    fun deletePlaylist(
        playlist: PlaylistItem,
        onResult: (Result<Unit>) -> Unit,
    ) = viewModelScope.launch {
        val result = deleteStoredPlaylist(database, GlobalYouTubeRepository.instance, playlist.id)
        if (result.isSuccess) {
            sharedViewModel.onItemDeleted(playlist)
            refresh(force = true)
        }
        onResult(result)
    }
}
