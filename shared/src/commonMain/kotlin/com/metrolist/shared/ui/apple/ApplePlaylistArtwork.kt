package com.metrolist.shared.ui.apple

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Keep local covers/collages, but never inherit a themed placeholder surface. */
@Composable
internal fun ApplePlaylistArtwork(
    playlist: PlaylistItem?,
    cover: DrawableResource?,
    fallbackIcon: ImageVector?,
    modifier: Modifier,
) {
    val custom = playlist?.customThumbnail?.takeIf(String::isNotBlank)
    val tiles = playlist?.artworkThumbnails.orEmpty().take(4)
    Box(modifier.background(AppleStyleColors.NeutralTint), contentAlignment = Alignment.Center) {
        when {
            custom != null -> AppleFullArtwork(custom, "playlist:${playlist?.id}", Modifier.fillMaxSize())
            cover != null -> Image(painterResource(cover), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            playlist?.isLocal == true && tiles.isNotEmpty() -> {
                Column(Modifier.fillMaxSize()) {
                    tiles.chunked(2).forEachIndexed { rowIndex, row ->
                        Row(Modifier.fillMaxWidth().weight(1f)) {
                            row.forEachIndexed { index, url ->
                                AppleFullArtwork(url, "playlist:${playlist.id}:tile:$rowIndex:$index",
                                    Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    }
                }
            }
            !playlist?.thumbnail.isNullOrBlank() -> AppleFullArtwork(playlist?.thumbnail, "playlist:${playlist?.id}", Modifier.fillMaxSize())
            else -> Icon(fallbackIcon ?: MetrolistIcons.Outlined.MusicNote, null,
                Modifier.size(64.dp), tint = AppleStyleColors.Muted)
        }
    }
}
