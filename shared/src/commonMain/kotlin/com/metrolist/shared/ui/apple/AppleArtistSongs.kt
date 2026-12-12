package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.ui.components.currentSongSemantics
import com.metrolist.shared.ui.components.UnavailableSongTaps
import com.metrolist.shared.utils.formatDuration
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.navigation.navigationPopupSource
import com.metrolist.shared.ui.menu.onSecondaryClick
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleArtistSectionTitle(title: String, browse: (() -> Unit)? = null) {
    Text(title + if (browse != null) " ›" else "", style = AppleStyleTypography.title, color = Color.White,
        modifier = Modifier.fillMaxWidth().then(if (browse != null) Modifier.clickable(onClick = browse) else Modifier)
            .padding(horizontal = 20.dp, vertical = 16.dp).appleButtonGlassSource())
}

internal fun artistSongSlotHeight(titleLine: Dp, subtitleLine: Dp): Dp =
    maxOf(52.dp, titleLine + subtitleLine + 10.5.dp) + 14.dp

@Composable
internal fun AppleArtistSongs(
    songs: List<SongItem>, browse: (() -> Unit)?, currentSongId: String?, playing: Boolean,
    visible: ((List<YTItem>) -> Unit)?, click: (SongItem) -> Unit, menu: (SongItem) -> Unit,
    container: @Composable (SongItem, @Composable () -> Unit) -> Unit,
    liked: ((String) -> Boolean)?, like: ((SongItem) -> Unit)?,
) {
    // Two horizontally paged columns; the browse route exposes the complete shelf when available.
    val shown = if (browse != null) songs.take(8) else songs
    LaunchedEffect(shown) { visible?.invoke(shown) }
    Column {
        AppleArtistSectionTitle(stringResource(Res.string.modern_artist_top_songs), browse)
        BoxWithConstraints {
            val columnWidth = (maxWidth - 40.dp) * 0.90f
            val rows = ((shown.size + 1) / 2).coerceAtLeast(1)
            // Every column uses the same row slots. Include scaled SF line heights so larger
            // system text stays aligned too, rather than letting each song size its own row.
            val density = LocalDensity.current
            val rowHeight = with(density) {
                artistSongSlotHeight(AppleStyleTypography.row.lineHeight.toDp(), AppleStyleTypography.caption.lineHeight.toDp())
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                itemsIndexed(shown.chunked(rows)) { _, column ->
                    Column(Modifier.width(columnWidth)) {
                        column.forEach { song -> key(song.id) {
                            // Constrain the swipe host as well as its content. Its action icons
                            // can otherwise impose a larger minimum than this row's own height.
                            Box(Modifier.fillMaxWidth().requiredHeight(rowHeight).clipToBounds()) {
                                container(song) {
                                    AppleArtistSong(song, currentSongId == song.id, playing, { click(song) }, { menu(song) },
                                        liked?.invoke(song.id) == true, like?.let { { it(song) } },
                                        modifier = Modifier.requiredHeight(rowHeight), reserveSubtitle = true)
                                }
                            }
                        } }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppleArtistSong(song: SongItem, current: Boolean, playing: Boolean, click: () -> Unit, menu: (() -> Unit)?,
    liked: Boolean, like: (() -> Unit)?, enabled: Boolean = !song.isUnavailable, showDuration: Boolean = false,
    modifier: Modifier = Modifier, reserveSubtitle: Boolean = false) {
    val explicitLabel = stringResource(Res.string.explicit)
    Row(modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.38f).currentSongSemantics(current, current && playing)
        .combinedClickable(onClick = { if (enabled) click() else if (song.isUnavailable) UnavailableSongTaps.tapped() }, onLongClick = menu)
        .onSecondaryClick(menu).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AsyncImage(song.thumbnail, Modifier.size(52.dp).clip(RoundedCornerShape(5.dp)))
        Column(Modifier.weight(1f).appleButtonGlassSource()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(song.title, style = AppleStyleTypography.row, color = Color.White, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (song.isExplicit) Text(stringResource(Res.string.modern_explicit_badge), color = AppleStyleColors.Muted,
                    maxLines = 1, overflow = TextOverflow.Clip, style = AppleStyleTypography.caption, modifier = Modifier.semantics { contentDescription = explicitLabel })
            }
            val subtitle = if (showDuration) listOfNotNull(
                song.artists.joinToString(", ") { it.name }.takeIf(String::isNotBlank),
                song.duration?.let { formatDuration(it * 1000) },
            ).joinToString(" · ") else song.album?.name ?: song.artists.joinToString(", ") { it.name }
            if (reserveSubtitle || subtitle.isNotBlank()) Text(subtitle.ifBlank { if (reserveSubtitle) " " else "" },
                style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(0.5.dp).background(AppleStyleColors.Divider))
        }
        if (like != null) AppleIconButton(if (liked) AppleIcons.StarFilled else AppleIcons.Star,
            stringResource(if (liked) Res.string.unlike else Res.string.action_like), like, selected = liked, size = 32.dp, glyphSize = 16.dp)
        if (menu != null) AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options), menu,
            modifier = Modifier.navigationPopupSource(), size = 36.dp, glyphSize = 20.dp)
    }
}
