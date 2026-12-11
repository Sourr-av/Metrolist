@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.metrolist.android.ui.screens

import com.metrolist.android.playback.AudioCacheManager
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.KIND_DOWNLOAD
import com.metrolist.shared.db.entities.toSongItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.BlockedContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest

/** Singles and incomplete album downloads; a complete multi-track album owns its tracks. */
internal fun standaloneDownloads(database: MusicDatabase, cache: AudioCacheManager): Flow<List<SongItem>> =
    database.dao().cachedAudioByKind(KIND_DOWNLOAD).mapLatest { entries ->
        cache.downloadedIds(entries.map { it.songId }).toList()
    }.flatMapLatest { ids ->
        combine(database.dao().downloadedCollectionKeys(ids), database.dao().storedAlbums(),
            database.dao().allStoredSongAlbumMaps(), BlockedContent.version) { keys, albums, maps, _ ->
            val complete = keys.toSet()
            val albumIds = albums.filter { it.album.songCount > 1 && "album:${it.id}" in complete }.mapTo(mutableSetOf()) { it.id }
            val groupedSongs = maps.filter { it.albumId in albumIds }.mapTo(mutableSetOf()) { it.songId }
            Triple(ids, albumIds, groupedSongs)
        }
    }.mapLatest { (ids, albums, grouped) ->
        BlockedContent.filterSongs(database.dao().getSongsByIds(ids)
            .filter { it.id !in grouped && it.song.albumId !in albums }.map { it.toSongItem() })
    }.flowOn(Dispatchers.IO)
