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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.PopupProperties
import com.metrolist.shared.ui.apple.symbols.SfSymbolVectors
import com.metrolist.shared.ui.components.LocalPopupSession
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.GlassPopupPositionProvider
import com.metrolist.shared.ui.components.Popup
import com.metrolist.shared.ui.components.PopupVisibility
import com.metrolist.shared.ui.components.popupMotion
import com.metrolist.shared.ui.menu.MediaMenuModel
import com.metrolist.shared.ui.navigation.navigationPopupSource

@Composable
internal fun AppleContextMenuSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(AppleContextMenuMetrics.Corner)
    AppleSecondaryTheme {
        val surfaceModifier = if (popupGlassMorphSession() == null)
            modifier.shadow(AppleContextMenuMetrics.Shadow, shape) else modifier
        AppleGlassSurface(surfaceModifier, shape = shape,
            material = AppleGlassMaterial.Menu, crossWindow = true) {
            // Outside the scrolling content so the gutter survives at both scroll edges.
            // The inner contour is concentric with the glass, not just clipped by its rim.
            Box(Modifier.padding(AppleContextMenuMetrics.HighlightInset)
                .clip(RoundedCornerShape(AppleContextMenuMetrics.HighlightCorner))) {
                AppleMenuTouchHighlight(content)
            }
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
    val measuredRegion = LocalApplePlayerMenuLayout.current?.queueBounds
    val seekGap = with(density) { 8.dp.toPx() }
    val playerRegion = measuredRegion?.let { region ->
        region.copy(bottom = (region.bottom - seekGap).coerceAtLeast(region.top + 1f))
    }
    val height = with(density) {
        val available = playerRegion?.height?.toDp() ?: (size.height.toDp() - 96.dp)
        available.coerceAtLeast(1.dp)
    }
    val gap = with(density) { AppleContextMenuMetrics.AnchorGap.roundToPx() }
    val margin = with(density) { AppleContextMenuMetrics.ScreenMargin.roundToPx() }
    val position = remember(gap, margin, playerRegion) {
        object : GlassPopupPositionProvider {
            override val glassRegion: IntRect? = playerRegion?.roundToIntRect()
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
                layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val centred = (anchorBounds.left + anchorBounds.right - popupContentSize.width) / 2
                val x = when {
                    centred < margin -> anchorBounds.left
                    centred + popupContentSize.width > windowSize.width - margin -> anchorBounds.right - popupContentSize.width
                    else -> centred
                }
                val topLimit = maxOf(margin, playerRegion?.top?.toInt() ?: margin)
                val bottomLimit = minOf(windowSize.height - margin, playerRegion?.bottom?.toInt() ?: (windowSize.height - margin))
                val lastTop = (bottomLimit - popupContentSize.height).coerceAtLeast(topLimit)
                val below = anchorBounds.bottom + gap
                // In the player, grow from the tapped control within the measured queue region.
                // Tall menus scroll above seek rather than being clamped against the bottom of the screen.
                val y = if (playerRegion != null) anchorBounds.top else if (below + popupContentSize.height <= bottomLimit) below
                    else anchorBounds.top - gap - popupContentSize.height
                return IntOffset(x.coerceIn(margin, (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)),
                    y.coerceIn(topLimit, lastTop))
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
    Column(Modifier.fillMaxWidth().padding(vertical = if (quick.isEmpty())
        AppleContextMenuMetrics.VerticalInset - AppleContextMenuMetrics.HighlightInset else 0.dp)) {
        if (quick.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = AppleContextMenuMetrics.QuickInset - AppleContextMenuMetrics.HighlightInset), horizontalArrangement = Arrangement.SpaceEvenly) {
                quick.forEach { action ->
                    val thumbDown = action.icon.name.contains("ThumbDown")
                    val icon = if (thumbDown) SfSymbolVectors.HandThumbsup else appleMenuSymbol(action.icon)
                    val interactions = remember { MutableInteractionSource() }
                    val touchKey = remember { Any() }
                    val active = menuRowActive(interactions, touchKey)
                    Column(Modifier.weight(1f).heightIn(min = AppleContextMenuMetrics.IconRowHeight)
                        .appleMenuTouchTarget(touchKey)
                        .clip(RoundedCornerShape(AppleContextMenuMetrics.RowCorner))
                        .background(menuRowFill(active))
                        .semantics { action.selected?.let { selected = it } }
                        .hoverable(interactions)
                        .navigationPopupSource(RoundedCornerShape(AppleContextMenuMetrics.RowCorner), glass = true)
                        .combinedClickable(interactionSource = interactions, indication = null,
                            enabled = action.enabled, role = Role.Button,
                            onClick = action.onClick, onLongClick = action.onLongClick)
                        .padding(horizontal = AppleContextMenuMetrics.QuickSidePadding, vertical = AppleContextMenuMetrics.QuickPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppleContextMenuMetrics.QuickGap, Alignment.CenterVertically)) {
                        Icon(icon, null, Modifier.size(AppleContextMenuMetrics.QuickIconSize).then(if (thumbDown) Modifier.rotate(180f) else Modifier), tint = Color.White)
                        Text(action.title, style = AppleOverlayTypography.MenuCaption, color = Color.White,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
        contextMenuSections(model, actions).forEachIndexed { index, section ->
            if (quick.isNotEmpty() || index > 0) ContextSectionDivider()
            Column(Modifier.fillMaxWidth().padding(vertical = if (quick.isNotEmpty() || index > 0)
                AppleContextMenuMetrics.VerticalInset else 0.dp)) {
                section.forEach { ContextTextAction(it) }
            }
        }
    }
}

@Composable
private fun ContextTextAction(action: PlayerMenuAction) {
    val interactions = remember { MutableInteractionSource() }
    val touchKey = remember { Any() }
    val active = menuRowActive(interactions, touchKey)
    Row(Modifier.fillMaxWidth().heightIn(min = AppleContextMenuMetrics.RowHeight)
        .appleMenuTouchTarget(touchKey)
        .clip(RoundedCornerShape(AppleContextMenuMetrics.RowCorner)).background(menuRowFill(active, action.selected == true))
        .semantics { action.selected?.let { selected = it } }
        .hoverable(interactions)
        .navigationPopupSource(RoundedCornerShape(AppleContextMenuMetrics.RowCorner), glass = true)
        .combinedClickable(interactionSource = interactions, indication = null,
            enabled = action.enabled, role = Role.Button,
            onClick = action.onClick, onLongClick = action.onLongClick)
        .padding(horizontal = AppleContextMenuMetrics.LabelInset - AppleContextMenuMetrics.HighlightInset,
            vertical = AppleContextMenuMetrics.RowPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppleContextMenuMetrics.IconGap)) {
        val thumbDown = action.icon.name.contains("ThumbDown")
        Icon(if (thumbDown) SfSymbolVectors.HandThumbsup else appleMenuSymbol(action.icon), null,
            Modifier.size(AppleContextMenuMetrics.IconSize).then(if (thumbDown) Modifier.rotate(180f) else Modifier),
            tint = Color.White)
        Column(Modifier.weight(1f)) {
            Text(action.title, style = AppleOverlayTypography.Menu, color = Color.White)
            action.description?.takeIf { it.isNotBlank() }?.let { description ->
                Text(description, style = AppleOverlayTypography.MenuCaption,
                    color = Color.White.copy(alpha = 0.55f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ContextSectionDivider() {
    HorizontalDivider(Modifier.padding(horizontal = AppleContextMenuMetrics.SectionInset - AppleContextMenuMetrics.HighlightInset),
        thickness = AppleContextMenuMetrics.DividerThickness, color = Color.White.copy(alpha = 0.12f))
}

/** Keep the requested first command, then reuse the model's actual semantic groups, without adding actions. */
internal fun contextMenuSections(model: MediaMenuModel, actions: List<PlayerMenuAction>): List<List<PlayerMenuAction>> {
    val first = model.topContextActions.filter { it.enabled }.distinct()
    val remaining = actions.filter { it.enabled && it !in first }.distinct().toMutableList()
    val grouped = model.actionGroups.flatten().toSet()
    val leading = remaining.filter { it !in grouped }
    remaining.removeAll(leading.toSet())
    return buildList {
        if (first.isNotEmpty() || leading.isNotEmpty()) add(first + leading)
        model.actionGroups.forEach { group ->
            val shown = remaining.filter { it in group }
            if (shown.isNotEmpty()) {
                add(shown)
                remaining.removeAll(shown.toSet())
            }
        }
        if (remaining.isNotEmpty()) add(remaining.toList())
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
