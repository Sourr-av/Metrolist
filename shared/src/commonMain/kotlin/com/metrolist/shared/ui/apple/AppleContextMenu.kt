package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val shape = RoundedCornerShape(AppleContextMenuMetrics.Corner)
    AppleSecondaryTheme {
        AppleGlassSurface(modifier.shadow(16.dp, shape), shape = shape,
            material = AppleGlassMaterial.Menu, crossWindow = true) {
            AppleMenuTouchHighlight(content)
        }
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
    val width = with(density) { (size.width.toDp() - AppleContextMenuMetrics.ScreenMargin * 2).coerceIn(1.dp, AppleContextMenuMetrics.Width) }
    val height = with(density) { (size.height.toDp() - 96.dp).coerceAtLeast(48.dp) }
    val gap = with(density) { AppleContextMenuMetrics.AnchorGap.roundToPx() }
    val margin = with(density) { AppleContextMenuMetrics.ScreenMargin.roundToPx() }
    val position = remember(gap, margin) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
                layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val centred = (anchorBounds.left + anchorBounds.right - popupContentSize.width) / 2
                val x = when {
                    centred < margin -> anchorBounds.left
                    centred + popupContentSize.width > windowSize.width - margin -> anchorBounds.right - popupContentSize.width
                    else -> centred
                }
                val below = anchorBounds.bottom + gap
                val y = if (below + popupContentSize.height <= windowSize.height - margin) below
                    else anchorBounds.top - gap - popupContentSize.height
                return IntOffset(x.coerceIn(margin, (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)),
                    y.coerceIn(margin, (windowSize.height - popupContentSize.height - margin).coerceAtLeast(margin)))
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
    val quick = model.quickActions.filter { it.enabled }
    val actions = (model.contextActions ?: (model.headerActions + model.primaryActions + model.actionGroups.flatten())
        .filterNot { candidate -> quick.any { it.title == candidate.title && it.icon == candidate.icon } })
        .filter { it.enabled }
    Column(Modifier.fillMaxWidth().padding(vertical = AppleContextMenuMetrics.VerticalInset)) {
        if (quick.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                quick.forEach { action ->
                    val thumbDown = action.icon.name.contains("ThumbDown")
                    val icon = if (thumbDown) SfSymbolVectors.HandThumbsup else appleMenuSymbol(action.icon)
                    val interactions = remember { MutableInteractionSource() }
                    val touchKey = remember { Any() }
                    val active = menuRowActive(interactions, touchKey)
                    Box(Modifier.weight(1f).heightIn(min = AppleContextMenuMetrics.IconRowHeight)
                        .appleMenuTouchTarget(touchKey)
                        .clip(RoundedCornerShape(AppleContextMenuMetrics.RowCorner))
                        .background(menuRowFill(active, action.selected == true))
                        .semantics { action.selected?.let { selected = it } }
                        .hoverable(interactions)
                        .navigationPopupSource(RoundedCornerShape(AppleContextMenuMetrics.RowCorner))
                        .combinedClickable(interactionSource = interactions, indication = null,
                            enabled = action.enabled, role = Role.Button,
                            onClick = action.onClick, onLongClick = action.onLongClick),
                        contentAlignment = Alignment.Center) {
                        Icon(icon, action.title, Modifier.size(18.dp).then(if (thumbDown) Modifier.rotate(180f) else Modifier), tint = Color.White)
                    }
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        }
        // Song Credits is the first text command, immediately after the quick icon strip.
        model.topContextActions.filter { it.enabled }.forEach { ContextTextAction(it) }
        actions.forEach { action -> ContextTextAction(action) }
    }
}

@Composable
private fun ContextTextAction(action: PlayerMenuAction) {
    val interactions = remember { MutableInteractionSource() }
    val touchKey = remember { Any() }
    val active = menuRowActive(interactions, touchKey)
    Box(Modifier.fillMaxWidth().heightIn(min = AppleContextMenuMetrics.RowHeight)
        .appleMenuTouchTarget(touchKey)
        .clip(RoundedCornerShape(AppleContextMenuMetrics.RowCorner)).background(menuRowFill(active, action.selected == true))
        .semantics { action.selected?.let { selected = it } }
        .hoverable(interactions)
        .navigationPopupSource(RoundedCornerShape(AppleContextMenuMetrics.RowCorner))
        .combinedClickable(interactionSource = interactions, indication = null,
            enabled = action.enabled, role = Role.Button,
            onClick = action.onClick, onLongClick = action.onLongClick)
        .padding(horizontal = AppleContextMenuMetrics.LabelInset, vertical = AppleContextMenuMetrics.RowPadding),
        contentAlignment = Alignment.CenterStart) {
        Text(action.title, style = AppleOverlayTypography.Menu, color = Color.White)
    }
}

/** One panel, with plain state fills above it; never another Liquid node for a row. */
@Composable
internal fun menuRowActive(interactions: MutableInteractionSource, touchKey: Any): Boolean {
    val pressed by interactions.collectIsPressedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val focused by interactions.collectIsFocusedAsState()
    val touch = LocalAppleMenuTouchHighlight.current
    return if (touch?.tracking == true) touch.activeKey === touchKey else pressed || hovered || focused
}

internal fun menuRowFill(active: Boolean, selected: Boolean = false): Color = when {
    active -> Color.White.copy(alpha = 0.16f)
    selected -> Color.White.copy(alpha = 0.10f)
    else -> Color.Transparent
}
