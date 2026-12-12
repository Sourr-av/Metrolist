package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.metrolist.shared.ui.apple.symbols.SfSymbolVectors
import com.metrolist.shared.ui.components.LocalPopupSession
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.Popup
import com.metrolist.shared.ui.components.PopupVisibility
import com.metrolist.shared.ui.components.popupMotion
import com.metrolist.shared.ui.menu.MediaMenuModel
import com.metrolist.shared.ui.navigation.navigationPopupSource

@Composable
internal fun AppleContextMenuSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    AppleSecondaryTheme {
        Box(modifier.shadow(8.dp, shape).clip(shape).background(Color(0xF02B2B2D))
            .border(0.5.dp, Color.White.copy(alpha = 0.17f), shape)) { content() }
    }
}

/** Compact, non-dimming popup. The existing popup session supplies the real tapped-control bounds. */
@Composable
fun AppleMediaContextMenu(model: MediaMenuModel, expanded: Boolean, onDismiss: () -> Unit) {
    if (LocalPopupSession.current != null) {
        if (expanded) MediaContextPopup(model, onDismiss)
    } else {
        PopupVisibility(expanded) { MediaContextPopup(model, onDismiss) }
    }
}

@Composable
private fun MediaContextPopup(model: MediaMenuModel, onDismiss: () -> Unit) {
    val density = LocalDensity.current
    val size = LocalWindowInfo.current.containerSize
    val width = with(density) { (size.width.toDp() - 16.dp).coerceAtMost(248.dp) }
    val height = with(density) { (size.height.toDp() - 96.dp).coerceAtLeast(48.dp) }
    val gap = with(density) { 6.dp.roundToPx() }
    val position = remember(gap) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
                layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val x = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.right - popupContentSize.width else anchorBounds.left
                val below = anchorBounds.bottom + gap
                val y = if (below + popupContentSize.height <= windowSize.height - gap) below
                    else anchorBounds.top - gap - popupContentSize.height
                return IntOffset(x.coerceIn(gap, (windowSize.width - popupContentSize.width - gap).coerceAtLeast(gap)),
                    y.coerceIn(gap, (windowSize.height - popupContentSize.height - gap).coerceAtLeast(gap)))
            }
        }
    }
    Popup(position, onDismiss, properties = PopupProperties(focusable = true)) {
        AppleContextMenuSurface(Modifier.width(width).heightIn(max = height).popupMotion()) {
            Column(Modifier.verticalScroll(rememberScrollState())) { AppleContextMenuContent(model) }
        }
    }
}

@Composable
internal fun AppleContextMenuContent(model: MediaMenuModel) {
    val quick = model.quickActions
    val actions = model.contextActions ?: (model.headerActions + model.primaryActions + model.actionGroups.flatten())
        .filterNot { candidate -> quick.any { it.title == candidate.title && it.icon == candidate.icon } }
    Column(Modifier.fillMaxWidth().padding(4.dp)) {
        if (quick.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                quick.forEach { action ->
                    val thumbDown = action.icon.name.contains("ThumbDown")
                    val icon = if (thumbDown) SfSymbolVectors.HandThumbsup else appleMenuSymbol(action.icon)
                    Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (action.selected == true) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                        .alpha(if (action.enabled) 1f else 0.4f)
                        .semantics { action.selected?.let { selected = it } }
                        .navigationPopupSource(RoundedCornerShape(10.dp))
                        .combinedClickable(enabled = action.enabled, role = Role.Button,
                            onClick = action.onClick, onLongClick = action.onLongClick), contentAlignment = Alignment.Center) {
                        Icon(icon, action.title, Modifier.size(22.dp).then(if (thumbDown) Modifier.rotate(180f) else Modifier), tint = Color.White)
                    }
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        }
        actions.forEach { action -> ContextTextAction(action) }
    }
}

@Composable
private fun ContextTextAction(action: PlayerMenuAction) {
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
        .alpha(if (action.enabled) 1f else 0.4f)
        .semantics { action.selected?.let { selected = it } }
        .navigationPopupSource(RoundedCornerShape(10.dp))
        .combinedClickable(enabled = action.enabled, role = Role.Button,
            onClick = action.onClick, onLongClick = action.onLongClick).padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart) {
        Text(action.title, style = AppleStyleTypography.button, color = Color.White)
    }
}
