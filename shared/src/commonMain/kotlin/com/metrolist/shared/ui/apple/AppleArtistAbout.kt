package com.metrolist.shared.ui.apple

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.utils.monthlyAudienceText
import com.metrolist.shared.utils.parseAudienceCount
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleArtistAbout(artist: ArtistItem, description: String?, openAbout: (() -> Unit)?) {
    var expanded by remember(artist.id, description) { mutableStateOf(false) }
    var overflows by remember(artist.id, description) { mutableStateOf(false) }
    val subscriberCount = parseAudienceCount(artist.subscribers)
    val monthly = monthlyAudienceText(artist.monthlyListeners, stringResource(Res.string.monthly_audience_short))
    val views = parseAudienceCount(artist.viewCount)
    if (description.isNullOrBlank() && subscriberCount == null && monthly == null && views == null && openAbout == null) return
    Column(Modifier.padding(bottom = 28.dp)) {
        AppleArtistSectionTitle(stringResource(Res.string.about), openAbout)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!description.isNullOrBlank()) {
                Text(description, style = AppleStyleTypography.row, color = AppleStyleColors.Secondary,
                    maxLines = if (expanded) Int.MAX_VALUE else 4, overflow = TextOverflow.Ellipsis,
                    onTextLayout = { overflows = it.hasVisualOverflow }, modifier = Modifier.appleButtonGlassSource())
                if (expanded || overflows) Text(stringResource(if (expanded) Res.string.show_less else Res.string.show_more),
                    style = AppleStyleTypography.button, color = Color.White,
                    modifier = Modifier.clickable { expanded = !expanded }.padding(vertical = 6.dp).appleButtonGlassSource())
            }
            subscriberCount?.let { count ->
                Text(count.withLabel { stringResource(Res.string.artist_subscriber_count, it) }, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary, modifier = Modifier.appleButtonGlassSource())
            }
            monthly?.let { Text(it, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary, modifier = Modifier.appleButtonGlassSource()) }
            views?.let { count -> Text(count.withLabel { "${stringResource(Res.string.views)}: $it" }, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary, modifier = Modifier.appleButtonGlassSource()) }
        }
    }
}
