package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.settings
import com.metrolist.shared.generated.resources.statistics
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleProfileMenuContent(
    onStatistics: (() -> Unit)?,
    onSettings: () -> Unit,
    initialFocusRequester: FocusRequester?,
) {
    Column(Modifier.fillMaxWidth().padding(2.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        if (onStatistics != null) {
            AppleProfileMenuRow(stringResource(Res.string.statistics), MetrolistIcons.Filled.SsidChart,
                onStatistics, initialFocusRequester)
        }
        AppleProfileMenuRow(stringResource(Res.string.settings), MetrolistIcons.Outlined.Settings,
            onSettings, initialFocusRequester.takeIf { onStatistics == null })
    }
}

@Composable
private fun AppleProfileMenuRow(title: String, icon: ImageVector, onClick: () -> Unit, focus: FocusRequester?) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val focused by interactions.collectIsFocusedAsState()
    Row(Modifier.fillMaxWidth().heightIn(min = 32.dp)
        .then(focus?.let { Modifier.focusRequester(it) } ?: Modifier)
        .clip(RoundedCornerShape(10.dp)).background(if (pressed || hovered || focused) Color.White.copy(alpha = 0.12f) else Color.Transparent)
        .hoverable(interactions)
        .clickable(interactionSource = interactions, indication = null, role = Role.Button, onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, null, Modifier.size(16.dp), tint = Color.White)
        Text(title, style = AppleOverlayTypography.Text, color = Color.White)
    }
}
