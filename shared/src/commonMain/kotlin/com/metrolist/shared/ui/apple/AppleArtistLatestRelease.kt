package com.metrolist.shared.ui.apple

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.ui.components.playbackMarquee
import com.metrolist.shared.ui.navigation.AlbumArtworkSource
import com.metrolist.shared.ui.navigation.navigationPopupSource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleArtistLatestRelease(album: AlbumItem, token: String, saved: Boolean, saving: Boolean, onOpen: () -> Unit,
    menu: () -> Unit, save: (() -> Unit)?, play: (() -> Unit)?) {
    val artworkSource = AlbumArtworkSource(album, token, onOpen)
    Column {
        AppleArtistSectionTitle(stringResource(Res.string.artist_latest_release))
        Row(Modifier.fillMaxWidth().combinedClickable(onClick = artworkSource::select, onLongClick = menu).padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            AppleFullArtwork(album.thumbnail, "artist:latest:${album.id}", Modifier.size(112.dp).then(artworkSource.modifier(8.dp)).clip(RoundedCornerShape(8.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // AlbumItem has a real year, but no month/day release date.
                album.year?.takeIf(String::isNotBlank)?.let { Text(it, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted, modifier = Modifier.appleButtonGlassSource()) }
                Text(album.title, style = AppleStyleTypography.row, color = Color.White, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().playbackMarquee().appleButtonGlassSource())
                Row {
                    if (save != null) AppleIconButton(if (saved) AppleIcons.Checkmark else AppleIcons.Plus,
                        stringResource(if (saved) Res.string.remove_from_library else Res.string.add_to_library), save,
                        enabled = !saving, glass = true, size = 40.dp)
                    if (play != null) AppleIconButton(AppleIcons.Play, stringResource(Res.string.play), play, size = 40.dp)
                    AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options), menu,
                        modifier = Modifier.navigationPopupSource(), size = 40.dp)
                }
            }
        }
    }
}
