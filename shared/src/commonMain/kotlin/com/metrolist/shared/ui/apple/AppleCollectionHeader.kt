package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.minutes
import com.metrolist.shared.generated.resources.modern_collection_summary
import com.metrolist.shared.generated.resources.n_song
import com.metrolist.shared.generated.resources.show_less
import com.metrolist.shared.generated.resources.show_more
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.albumTotalDuration
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Modern album-only framing; playlist defaults and artwork request sizing remain unchanged.
private val AlbumArtworkTitleOverlap = 12.dp

/** Albums retain the full square cover over an extended backdrop; playlists keep their square slot. */
@Composable
internal fun AppleCollectionHeader(
    title: String,
    subtitle: AnnotatedString?,
    metadata: String?,
    onSubtitleClick: (() -> Unit)? = null,
    artwork: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    actions: (@Composable () -> Unit)? = null,
    albumArtworkFraming: Boolean = false,
    artworkBackdrop: (@Composable (Modifier, Dp, Dp) -> Unit)? = null,
    albumArtworkHeight: Dp? = null,
) {
    val background = LocalModernCollectionBackground.current ?: return
    val titleOverlap = if (albumArtworkFraming) AlbumArtworkTitleOverlap else 36.dp
    BoxWithConstraints(modifier.fillMaxWidth().then(if (albumArtworkFraming) Modifier.clipToBounds() else Modifier)) {
        val titleAnchor = albumArtworkHeight ?: maxWidth
        if (albumArtworkFraming) {
            // Start the sharp cover at the navigation buttons' centre, below a reflected top extension.
            val artworkTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                AppleCollectionNavigationPadding + AppleCollectionNavigationButtonSize / 2
            artworkBackdrop?.invoke(Modifier.matchParentSize().appleButtonGlassSource(), titleAnchor - titleOverlap, artworkTop)
            artwork(Modifier.fillMaxWidth().height(maxWidth).align(Alignment.TopCenter).offset(y = artworkTop)
                .appleButtonGlassSource().albumArtworkEdgeFade())
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(-titleOverlap)) {
            if (albumArtworkFraming) {
                Spacer(Modifier.fillMaxWidth().height(titleAnchor))
            } else {
                Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                    artwork(Modifier.fillMaxSize().appleButtonGlassSource())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.12f),
                        0.50f to Color.Transparent,
                        0.80f to background.copy(alpha = 0.75f),
                        1f to background,
                    )))
                }
            }
            val textShadow = Shadow(Color.Black.copy(alpha = 0.65f), blurRadius = 6f)
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = if (albumArtworkFraming) 12.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (albumArtworkFraming) 2.dp else 4.dp),
            ) {
                Text(title, modifier = titleModifier.fillMaxWidth().appleButtonGlassSource(),
                    style = if (albumArtworkFraming) AppleStyleTypography.title.copy(fontSize = 20.sp, lineHeight = 24.sp, shadow = textShadow)
                        else AppleStyleTypography.title,
                    color = AppleStyleColors.Text, textAlign = TextAlign.Center)
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        modifier = (if (onSubtitleClick != null) Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() }, indication = null,
                            onClick = onSubtitleClick,
                        ) else Modifier).appleButtonGlassSource(),
                        style = if (albumArtworkFraming) AppleStyleTypography.collectionSubtitle.copy(fontSize = 14.sp, lineHeight = 18.sp, shadow = textShadow)
                            else AppleStyleTypography.collectionSubtitle,
                        color = AppleStyleColors.Secondary,
                        textAlign = TextAlign.Center,
                    )
                }
                if (!metadata.isNullOrBlank()) {
                    Text(metadata, style = if (albumArtworkFraming) AppleStyleTypography.collectionMetadata.copy(shadow = textShadow)
                            else AppleStyleTypography.collectionMetadata,
                        color = if (albumArtworkFraming) AppleStyleColors.Secondary else AppleStyleColors.Muted,
                        textAlign = TextAlign.Center, modifier = Modifier.appleButtonGlassSource())
                }
                if (actions != null) {
                    Spacer(Modifier.height(if (albumArtworkFraming) 8.dp else 10.dp))
                    actions()
                }
            }
        }
    }
}

@Composable
internal fun appleCollectionDurationText(seconds: Long): String {
    val minutes = (seconds / 60).toInt()
    return pluralStringResource(Res.plurals.minutes, minutes, minutes)
}

@Composable
internal fun appleCollectionSummary(count: String?, duration: String?): String =
    if (count != null && duration != null) stringResource(Res.string.modern_collection_summary, count, duration)
    else count ?: duration.orEmpty()

@Composable
internal fun AppleCollectionFooter(text: String, description: String? = null) {
    if (text.isBlank() && description.isNullOrBlank()) return
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (text.isNotBlank()) {
            Text(text, style = AppleStyleTypography.collectionMetadata, color = AppleStyleColors.Muted, modifier = Modifier.appleButtonGlassSource())
        }
        if (!description.isNullOrBlank()) {
            var expanded by remember(description) { mutableStateOf(false) }
            var overflows by remember(description) { mutableStateOf(false) }
            Text(description, style = AppleStyleTypography.collectionSubtitle, color = AppleStyleColors.Secondary,
                maxLines = if (expanded) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow }, modifier = Modifier.appleButtonGlassSource())
            if (overflows || expanded) {
                Text(stringResource(if (expanded) Res.string.show_less else Res.string.show_more),
                    style = AppleStyleTypography.collectionMetadata, color = AppleStyleColors.Text,
                    modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() },
                        indication = null) { expanded = !expanded }.appleButtonGlassSource())
            }
        }
    }
}

/** Available editorial text belongs before the songs, not after the complete album. */
@Composable
internal fun AppleAlbumDescription(description: String?) {
    if (description.isNullOrBlank()) return
    var expanded by remember(description) { mutableStateOf(false) }
    var overflows by remember(description) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(description, style = AppleStyleTypography.collectionMetadata, color = AppleStyleColors.Secondary,
            maxLines = if (expanded) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow }, modifier = Modifier.appleButtonGlassSource())
        if (overflows || expanded) {
            Text(stringResource(if (expanded) Res.string.show_less else Res.string.show_more),
                style = AppleStyleTypography.collectionMetadata, color = AppleStyleColors.Text,
                modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() },
                    indication = null) { expanded = !expanded }.appleButtonGlassSource())
        }
    }
}

@Composable
internal fun AppleAlbumFooter(album: AlbumItem, songs: List<SongItem>) {
    val count = album.songCount ?: songs.size.takeIf { it > 0 }
    val countLabel = count?.let { pluralStringResource(Res.plurals.n_song, it, it) }
    val duration = albumTotalDuration(album, songs)?.let { appleCollectionDurationText(it) }
    // AlbumItem exposes only a year, not a complete release date. Do not invent a month/day.
    AppleCollectionFooter(listOfNotNull(album.year?.takeIf(String::isNotBlank),
        appleCollectionSummary(countLabel, duration).takeIf(String::isNotBlank)).joinToString("\n"))
}
