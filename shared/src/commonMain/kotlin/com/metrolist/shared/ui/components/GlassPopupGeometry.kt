package com.metrolist.shared.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.window.PopupPositionProvider

/** Optional placement boundary, e.g. a player's queue region above its seekbar. */
internal interface GlassPopupPositionProvider : PopupPositionProvider {
    val glassRegion: IntRect?
}

/** Share a corner's two edges with the source; flip growth direction before shifting it. */
internal fun anchoredGlassPopupOffset(source: IntRect, size: IntSize, region: IntRect): IntOffset {
    fun axis(start: Int, end: Int, length: Int, low: Int, high: Int): Int {
        val after = high - start
        val before = end - low
        val position = when {
            after >= length -> start
            before >= length -> end - length
            after >= before -> start
            else -> end - length
        }
        return position.coerceIn(low, (high - length).coerceAtLeast(low))
    }
    return IntOffset(axis(source.left, source.right, size.width, region.left, region.right),
        axis(source.top, source.bottom, size.height, region.top, region.bottom))
}

/** Full-window dialog content uses the same anchored placement as sourced popups. */
@Composable
internal fun GlassAnchoredDialogHost(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val session = LocalPopupSession.current
    val origin = session?.takeIf { it.anchorToSource }?.origin
    var screenOrigin by remember { mutableStateOf<Offset?>(null) }
    Layout(modifier = modifier.onGloballyPositioned { screenOrigin = it.positionOnScreen() },
        content = { Box { content() } }) { measurables, constraints ->
        val child = measurables.single().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val topLeft = screenOrigin
        val position = if (origin != null && topLeft != null) anchoredGlassPopupOffset(
            origin.screenBounds.translate(-topLeft.x, -topLeft.y).roundToIntRect(),
            IntSize(child.width, child.height), IntRect(0, 0, width, height))
        else IntOffset((width - child.width) / 2, (height - child.height) / 2)
        layout(width, height) { child.place(position.x, position.y) }
    }
}
