package com.metrolist.shared.ui.apple

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Follow-playback affordance; only presentation changes, not lyric scrolling/selection state. */
@Composable
internal fun AppleLyricsAutoScrollButton(label: String, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    AppleGlassSurface(
        Modifier.widthIn(max = 280.dp).applePressResponse(interactions),
        shape = RoundedCornerShape(50), material = AppleGlassMaterial.InsetAction,
    ) {
        Row(Modifier.heightIn(min = 44.dp)
            .clickable(interactionSource = interactions, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(AppleIcons.ChevronDown, null, Modifier.size(18.dp), tint = Color.White)
            Text(label, style = AppleOverlayTypography.Menu, color = Color.White, maxLines = 2)
        }
    }
}
