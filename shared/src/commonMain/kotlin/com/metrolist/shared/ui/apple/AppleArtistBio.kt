package com.metrolist.shared.ui.apple

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/** Real biography directly below the name/listener block; no menu or separate sheet required. */
@Composable
internal fun AppleArtistBio(artistId: String, description: String, reclaimedHeaderSpace: Dp = 0.dp) {
    var expanded by remember(artistId, description) { mutableStateOf(false) }
    var overflows by remember(artistId, description) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 10.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(description, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary,
            textAlign = TextAlign.Center, maxLines = if (expanded) Int.MAX_VALUE else 3,
            minLines = if (expanded) 1 else 3,
            overflow = TextOverflow.Ellipsis, onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow }, modifier = Modifier.appleButtonGlassSource())
        // A short bio can lend its unused expansion-action space to the header above.
        // The overall header/bio footprint stays constant, so actions and songs do not jump.
        val actionSpace = if (overflows || expanded) 32.dp
            else 32.dp - reclaimedHeaderSpace.coerceIn(0.dp, 24.dp)
        Box(Modifier.heightIn(min = actionSpace)) {
            if (overflows || expanded) Text(stringResource(if (expanded) Res.string.show_less else Res.string.show_more),
                style = AppleStyleTypography.caption, color = Color.White,
                modifier = Modifier.clickable { expanded = !expanded }.padding(horizontal = 12.dp, vertical = 8.dp).appleButtonGlassSource())
        }
    }
}
