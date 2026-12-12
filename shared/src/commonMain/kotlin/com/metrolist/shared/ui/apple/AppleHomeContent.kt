package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.model.*
import com.metrolist.shared.ui.components.currentSongSemantics
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.navigation.navigationPopupSource
import com.metrolist.shared.ui.screens.*
import org.jetbrains.compose.resources.stringResource

/** Supplied only by the modern phone host; retained pages keep the same renderer. */
val LocalAppleHomeLayout = staticCompositionLocalOf { false }

@Composable
internal fun AppleHomeTheme(enabled: Boolean, content: @Composable () -> Unit) {
    if (enabled) AppleStyleTheme(content) else content()
}

/** Present real, already-filtered shelves only. Speed-dial shortcuts are not editorial content. */
internal fun appleHomeShelfOrder(shelves: List<HomeShelf>, recentSearchesTitle: String): List<HomeShelf> {
    val content = shelves.filter { it.items.isNotEmpty() && it.style != HomeShelfStyle.SPEED_DIAL }
    val (listenAgain, recommendations) = content.partition {
        it.key == "keep_listening" || it.browseId?.startsWith("FEmusic_listen_again") == true
    }
    // Match the localized heading, including shelves whose context is in the subtitle.
    val (searches, other) = recommendations.partition { shelf ->
        listOfNotNull(shelf.title, shelf.headerTitle, shelf.label).any {
            it.trim().equals(recentSearchesTitle.trim(), ignoreCase = true)
        }
    }
    val featured = other.firstOrNull { shelf -> shelf.items.any { it is AlbumItem || it is PlaylistItem } }
    return searches + listOfNotNull(featured) + other.filter { it !== featured } + listenAgain
}

internal fun LazyListScope.appleHomeShelves(
    shelves: List<HomeShelf>, onItemClick: (YTItem) -> Unit, onVideoItemClick: (YTItem) -> Unit,
    onItemLongClick: ((YTItem) -> Unit)?, onShelfClick: ((HomeShelf) -> Unit)?,
    currentSongId: State<String?>, isPlaying: State<Boolean>, isItemEnabled: (YTItem) -> Boolean,
    recentSearchesTitle: String,
) {
    val ordered = appleHomeShelfOrder(shelves, recentSearchesTitle)
    itemsIndexed(ordered, key = { _, shelf -> shelf.key }, contentType = { index, shelf ->
        when {
            index == 0 -> "apple_home_featured_shelf"
            shelf.items.all { it is SongItem } -> "apple_home_song_shelf"
            else -> "apple_home_card_shelf"
        }
    }) { index, shelf ->
        val songShelf = index != 0 && shelf.items.all { it is SongItem }
        Column(Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
            shelf.label?.takeIf { it.isNotBlank() && it != (shelf.headerTitle ?: shelf.title) }?.let { label ->
                Text(label, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary,
                    modifier = Modifier.padding(horizontal = 20.dp).padding(top = 16.dp))
            }
            AppleArtistSectionTitle(shelf.headerTitle ?: shelf.title,
                onShelfClick?.takeIf { shelf.style != HomeShelfStyle.MOOD_AND_GENRES }?.let { { it(shelf) } })
            val onOpen: (YTItem) -> Unit = { item ->
                if (shelf.items.isVideoShelf()) onVideoItemClick(item) else onItemClick(item)
            }
            if (songShelf) {
                // Four aligned song rows per horizontal page, like the reference's song shelves.
                BoxWithConstraints {
                    val width = (maxWidth - 40.dp) * 0.92f
                    val pages = remember(shelf.items) { shelf.items.chunked(4) }
                    val pageKeys = remember(pages) { pages.appleLazyItemKeys { it.first().librarySearchKey() } }
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        itemsIndexed(pages, key = { page, _ -> pageKeys[page] }, contentType = { _, _ -> "song_page" }) { _, page ->
                            Column(Modifier.width(width)) {
                                page.forEach { item -> key(item.id) {
                                    AppleHomeSong(item as SongItem, currentSongId.value == item.id,
                                        isPlaying.value, isItemEnabled(item) && !item.isUnavailable,
                                        { onOpen(item) }, onItemLongClick?.let { { it(item) } })
                                } }
                            }
                        }
                    }
                }
            } else {
                BoxWithConstraints {
                    val featured = index == 0
                    val width = if (featured) (maxWidth - 52.dp).coerceAtMost(340.dp) else 156.dp
                    val itemKeys = remember(shelf.items) { shelf.items.appleLazyItemKeys { it.librarySearchKey() } }
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(shelf.items, key = { position, _ -> itemKeys[position] }, contentType = { _, item -> item.librarySearchKey().substringBefore(':') }) { _, item ->
                            AppleHomeCard(item, width, featured, isItemEnabled(item) && !item.isUnavailable,
                                { onOpen(item) }, onItemLongClick?.let { { it(item) } })
                        }
                    }
                }
            }
        }
    }
}

private fun homeSubtitle(item: YTItem): String? = when (item) {
    is SongItem -> item.artists.joinToString { it.name }
    is AlbumItem -> item.artists.joinToString { it.name }
    is PlaylistItem -> item.author ?: item.subtitle
    is PodcastItem -> item.author
    else -> null
}?.takeIf { it.isNotBlank() }

@Composable
private fun AppleHomeCard(item: YTItem, width: androidx.compose.ui.unit.Dp, featured: Boolean,
    enabled: Boolean, click: () -> Unit, menu: (() -> Unit)?) {
    Column(Modifier.width(width).alpha(if (enabled) 1f else 0.4f)
        .clip(RoundedCornerShape(if (featured) 16.dp else 6.dp))
        .then(if (featured) Modifier.background(Color(0xFF202020)) else Modifier)
        .navigationPopupSource().combinedClickable(enabled = enabled, onClick = click, onLongClick = menu)
        .padding(if (featured) 16.dp else 0.dp)) {
        AsyncImage(url = item.thumbnail, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                .clip(if (item is ArtistItem) CircleShape else RoundedCornerShape(6.dp)).background(Color(0xFF292929)))
        Spacer(Modifier.height(10.dp))
        Text(item.title, style = if (featured) AppleStyleTypography.title else AppleStyleTypography.collectionRow,
            color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
        homeSubtitle(item)?.let {
            Text(it, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (featured && item is PlaylistItem) item.description?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = AppleStyleTypography.collectionSubtitle, color = AppleStyleColors.Secondary,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun AppleHomeSong(song: SongItem, current: Boolean, playing: Boolean, enabled: Boolean,
    click: () -> Unit, menu: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().currentSongSemantics(current, playing)
        .combinedClickable(enabled = enabled, onClick = click, onLongClick = menu)
        .alpha(if (enabled) 1f else 0.4f).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF292929))) {
            AsyncImage(url = song.thumbnail, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            if (current) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                Icon(if (playing) AppleIcons.Pause else AppleIcons.Play, null, Modifier.size(20.dp), tint = Color.White)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, style = AppleStyleTypography.collectionRow, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(homeSubtitle(song).orEmpty(), style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(0.5.dp).background(AppleStyleColors.Divider))
        }
        if (menu != null) AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options), menu,
            modifier = Modifier.navigationPopupSource(), enabled = enabled, size = 36.dp, glyphSize = 18.dp)
    }
}
