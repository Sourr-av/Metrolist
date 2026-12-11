package com.metrolist.shared.ui.apple

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.ui.components.images.AsyncImage

@Composable
internal fun AppleArtistRelated(title: String, artists: List<ArtistItem>, browse: (() -> Unit)?,
    onOpen: (ArtistItem) -> Unit, menu: (ArtistItem) -> Unit, continuation: (@Composable () -> Unit)?) {
    Column {
        AppleArtistSectionTitle(title, browse)
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            itemsIndexed(artists, key = { index, artist -> "${artist.id}:$index" }) { _, artist ->
                Column(Modifier.width(132.dp).combinedClickable(onClick = { onOpen(artist) }, onLongClick = { menu(artist) })) {
                    // Existing related-avatar data only; never feeds the main artist hero resolver.
                    AsyncImage(artist.thumbnail, Modifier.size(132.dp).clip(CircleShape))
                    Text(artist.title, style = AppleStyleTypography.row, color = Color.White, maxLines = 2,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                }
            }
            if (continuation != null) item { continuation() }
        }
    }
}
