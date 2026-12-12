package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.explicit
import com.metrolist.shared.generated.resources.modern_explicit_badge
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.displayName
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
        Column(modifier.background(if (isSelected) AppleStyleColors.Divider else Color.Transparent)) {
            content()
            Box(Modifier.padding(start = 44.dp).fillMaxWidth().height(0.5.dp).background(AppleStyleColors.Divider))
        }
    }
}

@Composable
internal fun AppleCollectionSongRow(
    song: SongItem,
    index: Int?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onShowMenu: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier,
    leadingContent: (@Composable () -> Unit)?,
    trailingContent: (@Composable () -> Unit)?,
    titleTrailingContent: (@Composable () -> Unit)? = null,
) {
    val albumArtists = LocalModernAlbumArtists.current
    val artistNames = song.artists.map { it.displayName }
    val showArtists = artistNames.isNotEmpty() &&
        (albumArtists == null || artistNames.map { it.lowercase() }.toSet() != albumArtists)
    val selecting = LocalModernCollectionSelection.current
    Row(
        modifier.fillMaxWidth().height(if (showArtists) 52.dp else 48.dp).alpha(if (enabled) 1f else 0.38f)
            .currentSongSemantics(isCurrent, isPlaying)
            .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null,
                onClick = onClick, onLongClick = onLongClick)
            .onSecondaryClick(onShowMenu),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) {
            if (leadingContent != null) {
                leadingContent()
            } else if (isCurrent && !selecting) {
                ApplePlayingBars(isPlaying)
            } else if (index != null) {
                Text("${index + 1}", color = AppleStyleColors.Muted, style = AppleStyleTypography.collectionMetadata, modifier = Modifier.appleButtonGlassSource())
            }
        }
        Column(Modifier.weight(1f).appleButtonGlassSource()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(song.title, style = AppleStyleTypography.collectionRow, color = AppleStyleColors.Text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                titleTrailingContent?.invoke()
                if (song.isExplicit) {
                    val label = stringResource(Res.string.explicit)
                    Text(stringResource(Res.string.modern_explicit_badge),
                        style = AppleStyleTypography.collectionMetadata, color = AppleStyleColors.Muted,
                        modifier = Modifier.semantics { contentDescription = label })
                }
            }
            if (showArtists) {
                Text(artistNames.joinToString(", "), style = AppleStyleTypography.collectionMetadata,
                    color = AppleStyleColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (selecting && trailingContent != null) {
            trailingContent()
        } else {
            // Keep caller-owned selection widgets; the normal row uses only the reference's more action.
            AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options), onShowMenu,
                modifier = Modifier.navigationPopupSource(), size = 40.dp, glyphSize = 20.dp)
        }
    }
}

@Composable
private fun ApplePlayingBars(playing: Boolean) {
    val phase = if (playing) {
        val transition = rememberInfiniteTransition(label = "trackEqualizer")
        val value by transition.animateFloat(0f, 1f,
            infiniteRepeatable(tween(580, easing = LinearEasing), RepeatMode.Reverse), label = "bars")
        value
    } else 0.35f
    Canvas(Modifier.size(16.dp)) {
        val heights = floatArrayOf(0.25f + phase * 0.7f, 0.95f - phase * 0.55f, 0.4f + phase * 0.4f)
        heights.forEachIndexed { index, height ->
            drawRoundRect(AppleStyleColors.Text,
                topLeft = Offset(index * size.width / 3f, size.height * (1f - height)),
                size = Size(size.width / 5f, size.height * height), cornerRadius = CornerRadius(size.width / 10f))
        }
    }
}
