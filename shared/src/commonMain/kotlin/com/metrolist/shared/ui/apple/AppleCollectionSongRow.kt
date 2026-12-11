package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.isPodcast
import com.metrolist.shared.ui.components.ArtistSubtitle
import com.metrolist.shared.ui.components.EpisodePlayedIndicator
import com.metrolist.shared.ui.components.ItemStatusBadges
import com.metrolist.shared.ui.components.ListItemTitle
import com.metrolist.shared.ui.components.MetadataLink
import com.metrolist.shared.ui.components.currentSongSemantics
import com.metrolist.shared.ui.menu.onSecondaryClick
import com.metrolist.shared.ui.navigation.navigationPopupSource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleCollectionTrackContainer(
    index: Int,
    isSelected: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalModernTrackNumber provides index) {
        Column(modifier.background(if (isSelected) Color.White.copy(alpha = 0.12f) else Color.Transparent)) {
            content()
            HorizontalDivider(Modifier.padding(start = 44.dp), thickness = 0.5.dp, color = Color.White.copy(alpha = 0.12f))
        }
    }
}

@Composable
internal fun AppleCollectionSongRow(
    song: SongItem,
    index: Int?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDownloaded: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onShowMenu: () -> Unit,
    onLongClick: (() -> Unit)?,
    onArtistClick: ((String) -> Unit)?,
    onAlbumClick: ((String) -> Unit)?,
    clickableMetadata: Boolean,
    showAlbum: Boolean,
    modifier: Modifier,
    leadingContent: (@Composable () -> Unit)?,
    trailingContent: (@Composable () -> Unit)?,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).alpha(if (enabled) 1f else 0.38f)
            .currentSongSemantics(isCurrent, isPlaying)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .onSecondaryClick(onShowMenu).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) {
            if (leadingContent != null) {
                leadingContent()
            } else if (index != null) {
                Text(
                    "${index + 1}",
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    style = AppleStyleTypography.row,
                )
            }
        }
        Column(Modifier.weight(1f)) {
            ListItemTitle(
                text = song.title,
                isExplicit = false,
                style = AppleStyleTypography.row,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemStatusBadges(song, isDownloaded)
                ArtistSubtitle(
                    artists = song.artists,
                    onArtistClick = onArtistClick,
                    modifier = Modifier.weight(1f, fill = false),
                    clickable = clickableMetadata,
                    style = AppleStyleTypography.caption,
                )
            }
            if (showAlbum && song.album != null) {
                MetadataLink(
                    text = song.album.name,
                    id = song.album.id,
                    onClick = onAlbumClick,
                    enabled = clickableMetadata,
                    style = AppleStyleTypography.caption,
                )
            }
            if (song.isPodcast) EpisodePlayedIndicator(song.id, song.duration)
        }
        if (trailingContent != null) {
            trailingContent()
        } else {
            IconButton(onClick = onShowMenu, modifier = Modifier.navigationPopupSource()) {
                Icon(AppleIcons.More, stringResource(Res.string.more_options), tint = Color.White)
            }
        }
    }
}
