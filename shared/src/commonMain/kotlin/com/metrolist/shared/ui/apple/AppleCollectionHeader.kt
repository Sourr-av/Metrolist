package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.n_song
import com.metrolist.shared.generated.resources.show_less
import com.metrolist.shared.generated.resources.show_more
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.albumTotalDuration
import com.metrolist.shared.ui.components.ExpandableText
import com.metrolist.shared.ui.components.totalDurationText
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Presentation slots only: the existing screen still supplies artwork, links and actions. */
@Composable
internal fun AppleCollectionHeader(
    title: String,
    subtitle: AnnotatedString?,
    metadata: String?,
    onSubtitleClick: (() -> Unit)? = null,
    description: String?,
    artwork: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    actions: (@Composable () -> Unit)? = null,
) {
    val background = LocalModernCollectionBackground.current ?: return
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            artwork(Modifier.fillMaxSize())
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.12f),
                        0.5f to Color.Transparent,
                        0.8f to background.copy(alpha = 0.75f),
                        1f to background,
                    ),
                ),
            )
        }
        // Pull the title into the fading artwork while retaining natural height for large text.
        Column(
            Modifier.fillMaxWidth().offset(y = (-36).dp).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                title,
                modifier = titleModifier.fillMaxWidth(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    modifier = if (onSubtitleClick != null) Modifier.clickable(onClick = onSubtitleClick) else Modifier,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                )
            }
            if (!metadata.isNullOrBlank()) {
                Text(
                    metadata,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (actions != null) {
                Spacer(Modifier.height(4.dp))
                actions()
            }
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                ExpandableText(
                    text = description,
                    collapsedMaxLines = 3,
                    showMoreText = stringResource(Res.string.show_more),
                    showLessText = stringResource(Res.string.show_less),
                )
            }
        }
    }
}

@Composable
internal fun AppleCollectionFooter(text: String) {
    if (text.isBlank()) return
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun AppleAlbumFooter(album: AlbumItem, songs: List<SongItem>) {
    val count = album.songCount ?: songs.size.takeIf { it > 0 }
    val countLabel = count?.let { pluralStringResource(Res.plurals.n_song, it, it) }
    val duration = albumTotalDuration(album, songs)?.let { totalDurationText(it) }
    val releaseInfo = listOfNotNull(album.type, album.year).filter(String::isNotBlank).joinToString(" · ")
    AppleCollectionFooter(
        listOfNotNull(
            listOfNotNull(countLabel, duration).joinToString(" · ").takeIf(String::isNotBlank),
            releaseInfo.takeIf(String::isNotBlank),
        ).joinToString("\n"),
    )
}
