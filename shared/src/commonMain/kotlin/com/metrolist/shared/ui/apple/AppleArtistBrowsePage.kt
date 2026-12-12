package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.model.*
import com.metrolist.shared.state.SongMetadataState
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.menu.onSecondaryClick
import com.metrolist.shared.ui.navigation.navigationPopupSource
import com.metrolist.shared.ui.navigation.rememberAlbumArtworkSource
import com.metrolist.shared.ui.screens.toPlayableSongs
import org.jetbrains.compose.resources.stringResource

/** Full lists reached from an artist: pure black, SF tokens, compact artwork rows and neutral actions. */
@Composable
internal fun AppleArtistBrowsePage(
    page: BrowsePageData, title: String?, isLoading: Boolean, isLoadingMore: Boolean,
    hasMore: Boolean, error: String?, onRetry: () -> Unit, loadMoreError: String?,
    onLoadMore: () -> Unit, onLoadMoreRetry: () -> Unit, onBackClick: (() -> Unit)?,
    onItemClick: (YTItem, List<SongItem>) -> Unit, onItemLongClick: ((YTItem) -> Unit)?,
    contentPadding: PaddingValues, currentSongId: String?, isPlaying: Boolean,
    isItemEnabled: (YTItem) -> Boolean,
    songContainer: @Composable (SongItem, @Composable () -> Unit) -> Unit,
    onPlayAll: (() -> Unit)?, onShuffleAll: (() -> Unit)?,
    isSongLiked: ((String) -> Boolean)?, onLikeSong: ((SongItem) -> Unit)?,
    modifier: Modifier = Modifier,
    headerContent: (@Composable () -> Unit)? = null,
) {
    AppleButtonGlassScope {
        Box(modifier.fillMaxSize()) {
            Box(Modifier.matchParentSize().appleButtonGlassSource().background(Color.Black))
            Column(Modifier.fillMaxSize()) {
                // Opaque chrome has its own layout space: rows never draw through navigation buttons.
                Row(Modifier.fillMaxWidth().background(Color.Black).windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onBackClick != null) AppleRoundButton(AppleIcons.ChevronBack, stringResource(Res.string.back), onBackClick)
                    else Spacer(Modifier.size(40.dp))
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(
                    top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding() + 16.dp)) {
                    item(key = "artist_browse_title") {
                        Text(title.orEmpty().ifBlank { stringResource(Res.string.browse) }, style = AppleStyleTypography.largeTitle,
                            color = Color.White, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 12.dp).appleButtonGlassSource())
                    }
                    if (onPlayAll != null && onShuffleAll != null) item(key = "artist_browse_actions") {
                        AppleArtistBrowseActions(onPlayAll, onShuffleAll)
                    } else if (headerContent != null) item(key = "browse_custom_header") { headerContent() }
                    if (isLoading && page.sections.all { it.items.isEmpty() }) item(key = "artist_browse_loading") {
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            ContainedLoadingIndicator()
                            Text(stringResource(Res.string.loading), style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary, modifier = Modifier.appleButtonGlassSource())
                        }
                    }
                    page.sections.forEachIndexed { sectionIndex, section ->
                        val songs = section.items.toPlayableSongs() // Preserve the existing section queue, not just visible rows.
                        if (section.items.isNotEmpty() && section.title.isNotBlank() &&
                            !section.title.equals(title.orEmpty().ifBlank { page.title.orEmpty() }, ignoreCase = true) &&
                            (page.sections.size > 1 || page.title.isNullOrBlank())) {
                            item(key = "artist_browse_heading:$sectionIndex") { AppleArtistSectionTitle(section.title) }
                        }
                        itemsIndexed(section.items, key = { index, item -> "$sectionIndex:${item.id}:$index" },
                            contentType = { _, item -> item::class }) { _, item ->
                            val enabled = !item.isUnavailable && isItemEnabled(item)
                            val menu = onItemLongClick?.let { callback -> { callback(item) } }
                            val row: @Composable () -> Unit = {
                                Box(Modifier.padding(horizontal = 20.dp)) {
                                    if (item is SongItem) AppleArtistSong(SongMetadataState.apply(item), currentSongId == item.id,
                                        isPlaying, { onItemClick(item, songs) }, menu, isSongLiked?.invoke(item.id) == true,
                                        onLikeSong?.let { callback -> { callback(item) } }, enabled = enabled, showDuration = true)
                                    else AppleArtistBrowseItem(item, enabled, { onItemClick(item, songs) }, menu)
                                }
                            }
                            if (item is SongItem && enabled) songContainer(item, row) else row()
                        }
                    }
                    if (!isLoading && error == null && page.sections.all { it.items.isEmpty() } && !hasMore && !isLoadingMore) {
                        item(key = "artist_browse_empty") { Text(stringResource(Res.string.nothing_to_show),
                            style = AppleStyleTypography.row, color = AppleStyleColors.Secondary, modifier = Modifier.padding(24.dp).appleButtonGlassSource()) }
                    }
                    if (error != null) item(key = "artist_browse_error") {
                        Column(Modifier.padding(20.dp)) {
                            Text(error, style = AppleStyleTypography.row, color = Color.White, modifier = Modifier.appleButtonGlassSource())
                            AppleArtistBrowseRetry(onRetry)
                        }
                    }
                    if (hasMore || isLoadingMore || loadMoreError != null) item(key = "artist_browse_more") {
                        if (hasMore && !isLoading && !isLoadingMore && loadMoreError == null) LaunchedEffect(Unit) { onLoadMore() }
                        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                            if (isLoadingMore) ContainedLoadingIndicator()
                            else if (loadMoreError != null) AppleArtistBrowseRetry(onLoadMoreRetry)
                        }
                    }
                }
            }
        }
    }
}


/** Left-aligned two-button group, with equal 20dp layout gaps above and below for song lists. */
@Composable
private fun AppleArtistBrowseActions(play: () -> Unit, shuffle: () -> Unit) {
    // Title bottom 12 + action top 8 = 20; action bottom 13 + song-row top 7 = 20.
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start),
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.width(132.dp).height(40.dp).clip(AppleContinuousPillShape)
            .background(AppleStyleColors.Text)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = play),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(AppleIcons.Play, null, Modifier.size(16.dp), tint = Color.Black)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(Res.string.play), style = AppleStyleTypography.button, color = Color.Black, maxLines = 1)
        }
        AppleRoundButton(AppleIcons.Shuffle, stringResource(Res.string.shuffle), shuffle)
    }
}

@Composable
private fun AppleArtistBrowseRetry(onRetry: () -> Unit) {
    Text(stringResource(Res.string.retry), style = AppleStyleTypography.button, color = Color.White,
        modifier = Modifier.clickable(onClick = onRetry).padding(vertical = 12.dp).appleButtonGlassSource())
}

@Composable
private fun AppleArtistBrowseItem(item: YTItem, enabled: Boolean, click: () -> Unit, menu: (() -> Unit)?) {
    val source = rememberAlbumArtworkSource(item, click)
    Row(Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.38f)
        .combinedClickable(onClick = { if (enabled) { source?.select() ?: click() } }, onLongClick = menu)
        .onSecondaryClick(menu).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val artModifier = Modifier.size(52.dp).then(source?.modifier(6.dp) ?: Modifier)
            .clip(if (item is ArtistItem) CircleShape else RoundedCornerShape(6.dp))
        if (item is AlbumItem) AppleFullArtwork(item.thumbnail, "artist:browse:${item.id}", artModifier)
        else if (item is ArtistItem) AppleArtistProfileImage(item, artModifier)
        else AsyncImage(item.thumbnail, artModifier)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.title, style = AppleStyleTypography.row, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.appleButtonGlassSource())
            val subtitle = when (item) {
                is AlbumItem -> (item.artists.map { it.name } + listOfNotNull(item.type, item.year)).joinToString(" · ")
                is ArtistItem -> item.monthlyListeners
                is PlaylistItem -> item.author ?: item.subtitle
                is PodcastItem -> item.author
                is EpisodeItem -> item.subtitle ?: item.author?.name
                is BrowseItem -> item.subtitle
                else -> null
            }
            if (!subtitle.isNullOrBlank()) Text(subtitle, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.appleButtonGlassSource())
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(AppleStyleColors.Divider))
        }
        if (menu != null) AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options), menu,
            modifier = Modifier.navigationPopupSource(), size = 36.dp, glyphSize = 20.dp)
    }
}
