package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.PlayerMenuActionIcon
import com.metrolist.shared.ui.menu.ExpressiveMediaMenuHeader
import com.metrolist.shared.ui.menu.MediaMenuModel
import com.metrolist.shared.ui.navigation.navigationPopupSource

@Composable
internal fun AppleMediaMenuContent(model: MediaMenuModel) {
    if (model.contextActions != null || model.artistId != null) {
        AppleSecondaryTheme { AppleMenuTouchHighlight { AppleContextMenuContent(model) } }
        return
    }
    AppleSecondaryTheme {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ExpressiveMediaMenuHeader(title = model.title, subtitle = model.subtitle, subtitleLinks = model.subtitleLinks,
                thumbnail = model.thumbnail, thumbnailAspectRatio = model.thumbnailAspectRatio,
                fallbackIcon = model.fallbackIcon?.let(::appleMenuSymbol), isExplicit = model.isExplicit, artistId = model.artistId,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
            model.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted, modifier = Modifier.padding(horizontal = 24.dp))
            }
            val groups = listOf(model.headerActions, model.primaryActions) + model.actionGroups
            groups.filter { it.isNotEmpty() }.forEach { AppleMenuActionGroup(it, Modifier.padding(horizontal = 16.dp)) }
        }
    }
}

@Composable
internal fun AppleMenuActionGroup(actions: List<PlayerMenuAction>, modifier: Modifier = Modifier) {
    if (actions.isEmpty()) return
    AppleSecondaryTheme {
        Column(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF242426))) {
            actions.forEachIndexed { index, action ->
                Column(Modifier.fillMaxWidth().alpha(if (action.enabled) 1f else 0.4f)
                    .navigationPopupSource(RoundedCornerShape(16.dp))
                    .semantics { action.selected?.let { selected = it } }
                    .combinedClickable(enabled = action.enabled, role = Role.Button,
                        onClick = action.onClick, onLongClick = action.onLongClick)
                    .padding(horizontal = 18.dp, vertical = 15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(action.title, style = AppleStyleTypography.row, color = Color.White)
                            action.description?.let { Text(it, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted,
                                modifier = Modifier.padding(top = 3.dp)) }
                        }
                        if (action.selected == true) Icon(AppleIcons.Checkmark, null, Modifier.size(16.dp), tint = Color.White)
                        PlayerMenuActionIcon(action.copy(icon = appleMenuSymbol(action.icon)), Modifier.size(22.dp))
                    }
                }
                if (index < actions.lastIndex) HorizontalDivider(Modifier.padding(start = 18.dp), color = Color.White.copy(alpha = 0.09f))
            }
        }
    }
}
