package com.metrolist.shared.ui.apple

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.ui.components.CrossfadeArtwork
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleLyricsContent(
    artworkUrl: String?,
    title: String,
    artist: @Composable () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    lyrics: @Composable () -> Unit,
) {
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CrossfadeArtwork(
                currentUrl = artworkUrl,
                nextUrl = null,
                progress = { 0f },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).playerMorphElement(PlayerMorphPart.Artwork, expanded = true).clip(RoundedCornerShape(10.dp)),
            )
            Column(Modifier.weight(1f).appleButtonGlassSource()) {
                Text(
                    text = title,
                    modifier = Modifier.playerMorphElement(PlayerMorphPart.Title, expanded = true),
                    style = AppleStyleTypography.subtitle,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(Modifier.playerMorphElement(PlayerMorphPart.Artist, expanded = true)) { artist() }
            }
            AppleIconButton(
                icon = AppleIcons.More,
                label = stringResource(Res.string.more_options),
                onClick = onMore,
                glass = true, size = 36.dp, glyphSize = 18.dp, tint = Color.White.copy(alpha = 0.9f),
            )
        }
        CompositionLocalProvider(LocalModernLyrics provides true) {
            Column(Modifier.fillMaxSize().appleButtonGlassSource()) { lyrics() }
        }
    }
}
