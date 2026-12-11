@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.metrolist.android.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.android.playback.AudioCacheManager
import com.metrolist.shared.db.entities.KIND_DOWNLOAD
import com.metrolist.android.ui.component.tabContentTopPadding
import com.metrolist.android.ui.menu.AlbumMenu
import com.metrolist.shared.settings.BlockedContent
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.apple.AppleStyleTheme
import com.metrolist.shared.ui.apple.AppleStyleTypography
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.navigation.navigationPopupSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.flatMapLatest
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Reads Metrolist's durable DOWNLOAD records, never YouTube Music's private storage. */
@Composable
internal fun DownloadedAlbumLibrary(onAlbumClick: (String) -> Unit, bottomInset: androidx.compose.ui.unit.Dp,
    scrollToTopEvents: Flow<Long>, onStandaloneClick: () -> Unit, onDownloadsClick: () -> Unit) {
    val database: MusicDatabase = koinInject()
    val audioCache: AudioCacheManager = koinInject()
    val albums by remember(database, audioCache) {
        // Validate actual files/content URIs, not just rows left behind by removed storage.
        val completedAlbums = database.dao().cachedAudioByKind(KIND_DOWNLOAD)
            .mapLatest { entries -> audioCache.downloadedIds(entries.map { it.songId }).toList() }
            .flatMapLatest { ids -> database.dao().downloadedCollectionKeys(ids) }
        combine(database.dao().storedAlbums(), completedAlbums, BlockedContent.version) { stored, keys, _ ->
            val completed = keys.toSet()
            stored.filter { "album:${it.id}" in completed }.map { value ->
                AlbumItem(id = value.id, title = value.title, thumbnail = value.thumbnailUrl,
                    artists = value.artists.map { ArtistTiny(it.id, it.name, it.thumbnailUrl) },
                    year = value.album.year?.toString(), playlistId = value.album.playlistId,
                    songCount = value.album.songCount, isExplicit = value.album.explicit, isDownloaded = true)
            }.filterNot { BlockedContent.isBlocked(it) }
        }.flowOn(Dispatchers.Default)
    }.collectAsStateWithLifecycle(initialValue = null)
    val standalone by remember(database, audioCache) { standaloneDownloads(database, audioCache) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val grid = rememberLazyGridState()
    LaunchedEffect(scrollToTopEvents) { scrollToTopEvents.collect { grid.scrollToItem(0) } }
    var menu by remember { mutableStateOf<AlbumItem?>(null) }
    AppleStyleTheme {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            LazyVerticalGrid(columns = GridCells.Fixed(2), state = grid,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp,
                    top = tabContentTopPadding() + 16.dp, bottom = bottomInset + 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                item(key = "download_manager", span = { GridItemSpan(maxLineSpan) }) {
                    LibraryDownloadLink(stringResource(Res.string.downloads), null, onDownloadsClick)
                }
                if (albums == null) item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
                if (albums?.isEmpty() == true) item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(Res.string.nothing_to_show), style = AppleStyleTypography.row, color = Color.White)
                    }
                }
                items(albums.orEmpty(), key = { it.id }) { album ->
                    Column(Modifier.navigationPopupSource().combinedClickable(onClick = { onAlbumClick(album.id) }, onLongClick = { menu = album })) {
                        AsyncImage(url = album.thumbnail, contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(6.dp)).background(Color(0xFF202020)))
                        Text(album.title, style = AppleStyleTypography.collectionRow, color = Color.White,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                        Text(album.artists.joinToString { it.name }, style = AppleStyleTypography.caption,
                            color = Color.White.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                item(key = "standalone_downloads", span = { GridItemSpan(maxLineSpan) }) {
                    LibraryDownloadLink(stringResource(Res.string.standalone_downloads),
                        pluralStringResource(Res.plurals.song_count, standalone.size, standalone.size), onStandaloneClick)
                }
            }
            menu?.let { album -> AlbumMenu(album = album, onDismiss = { menu = null }) }
        }
    }
}

@Composable
private fun LibraryDownloadLink(title: String, subtitle: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF171719))
        .clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(MetrolistIcons.Outlined.Download, null, tint = Color.White, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = AppleStyleTypography.button, color = Color.White)
            subtitle?.let { Text(it, style = AppleStyleTypography.caption, color = Color.White.copy(alpha = 0.55f)) }
        }
    }
}
