package com.metrolist.shared.ui.apple

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.ui.components.playbackMarquee
import com.metrolist.shared.ui.navigation.AlbumArtworkSource

@Composable
internal fun AppleArtistAlbums(title: String, albums: List<AlbumItem>, browse: (() -> Unit)?, artistId: String,
    onOpen: (AlbumItem, String) -> Unit, menu: (AlbumItem) -> Unit, continuation: (@Composable () -> Unit)?) {
    Column {
        AppleArtistSectionTitle(title, browse)
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            itemsIndexed(albums, key = { index, album -> "${album.id}:$index" }) { index, album ->
                val token = "artist:$artistId:$title:$index"
                val source = AlbumArtworkSource(album, token) { onOpen(album, token) }
                Column(Modifier.width(160.dp).combinedClickable(onClick = source::select, onLongClick = { menu(album) })) {
                    AppleFullArtwork(album.thumbnail, "artist:album:${album.id}",
                        Modifier.size(160.dp).then(source.modifier(8.dp)).clip(RoundedCornerShape(8.dp)))
                    Text(album.title, style = AppleStyleTypography.row, color = Color.White, maxLines = 1, softWrap = false,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp).fillMaxWidth().playbackMarquee().appleButtonGlassSource())
                    listOfNotNull(album.type, album.year).filter(String::isNotBlank).joinToString(" · ").let {
                        Text(it, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.appleButtonGlassSource())
                    }
                }
            }
            if (continuation != null) item { continuation() }
        }
    }
}
