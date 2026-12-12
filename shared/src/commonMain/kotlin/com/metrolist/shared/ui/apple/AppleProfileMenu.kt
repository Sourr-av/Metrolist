package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
    Column(Modifier.fillMaxWidth().padding(vertical = AppleContextMenuMetrics.VerticalInset - AppleContextMenuMetrics.HighlightInset), verticalArrangement = Arrangement.spacedBy(0.dp)) {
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
    val touchKey = remember { Any() }
    val active = menuRowActive(interactions, touchKey)
    Row(Modifier.fillMaxWidth().heightIn(min = AppleContextMenuMetrics.RowHeight)
        .appleMenuTouchTarget(touchKey)
        .then(focus?.let { Modifier.focusRequester(it) } ?: Modifier)
        .clip(RoundedCornerShape(AppleContextMenuMetrics.RowCorner)).background(menuRowFill(active))
        .hoverable(interactions)
        .clickable(interactionSource = interactions, indication = null, role = Role.Button, onClick = onClick)
        .padding(horizontal = AppleContextMenuMetrics.LabelInset - AppleContextMenuMetrics.HighlightInset,
            vertical = AppleContextMenuMetrics.RowPadding),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppleContextMenuMetrics.IconGap)) {
        Icon(appleMenuSymbol(icon), null, Modifier.size(AppleContextMenuMetrics.IconSize), tint = Color.White)
        Text(title, style = AppleOverlayTypography.Menu, color = Color.White, modifier = Modifier.weight(1f))
    }
}
