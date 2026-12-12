package com.metrolist.shared.ui.apple

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.model.*
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.components.playbackMarquee
import com.metrolist.shared.ui.navigation.AlbumArtworkSource
import com.metrolist.shared.ui.navigation.navigationPopupSource
import org.jetbrains.compose.resources.stringResource

/** Preserve supplied video, library and mixed shelves rather than silently dropping legacy routes. */
@Composable
internal fun AppleArtistOtherShelf(title: String, items: List<YTItem>, browse: (() -> Unit)?, artistId: String,
    visible: ((List<YTItem>) -> Unit)?, onOpen: (YTItem) -> Unit, openAlbum: ((AlbumItem, String) -> Unit)?,
    menu: (YTItem) -> Unit, songContainer: @Composable (SongItem, @Composable () -> Unit) -> Unit,
    continuation: (@Composable () -> Unit)?) {
    LaunchedEffect(items) { visible?.invoke(items) }
    Column {
        AppleArtistSectionTitle(title, browse)
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            itemsIndexed(items, key = { index, item -> "${item.id}:$index" }) { index, item ->
                val token = "artist:$artistId:$title:$index"
                val albumSource = (item as? AlbumItem)?.let { album -> AlbumArtworkSource(album, token) {
                    openAlbum?.invoke(album, token) ?: onOpen(album)
                } }
                val card: @Composable () -> Unit = {
                    Column(Modifier.width(160.dp).combinedClickable(onClick = { albumSource?.select() ?: onOpen(item) }, onLongClick = { menu(item) })) {
                        val artModifier = Modifier.size(160.dp).then(albumSource?.modifier(8.dp) ?: Modifier).clip(RoundedCornerShape(8.dp))
                        if (item is AlbumItem) AppleFullArtwork(item.thumbnail, "artist:mixed:${item.id}", artModifier)
                        else if (item is ArtistItem) AppleArtistProfileImage(item, artModifier)
                        else AsyncImage(item.thumbnail, artModifier)
                        Text(item.title, style = AppleStyleTypography.row, color = Color.White, maxLines = 1, softWrap = false,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp).fillMaxWidth().playbackMarquee().appleButtonGlassSource())
                        AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options), { menu(item) },
                            modifier = Modifier.navigationPopupSource(), size = 36.dp, glyphSize = 20.dp)
                    }
                }
                if (item is SongItem) songContainer(item, card) else card()
            }
            if (continuation != null) item { continuation() }
        }
    }
}
