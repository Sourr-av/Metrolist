package com.metrolist.shared.ui.apple

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.toSize

/** Observes touch without taking clicks, long presses or scrolling away from the existing controls. */
internal class AppleMenuTouchHighlightState {
    var tracking by mutableStateOf(false)
        private set
    var activeKey by mutableStateOf<Any?>(null)
        private set
    var root: LayoutCoordinates? = null
    val targets = mutableMapOf<Any, LayoutCoordinates>()

    fun move(position: Offset) {
        tracking = true
        val container = root?.takeIf { it.isAttached }
        activeKey = if (container == null || !Rect(Offset.Zero, container.size.toSize()).contains(position)) null
        else targets.entries.firstOrNull { (_, row) ->
            row.isAttached && container.localBoundingBoxOf(row, clipBounds = true).contains(position)
        }?.key
    }

    fun clear() {
        tracking = false
        activeKey = null
    }
}

internal val LocalAppleMenuTouchHighlight = staticCompositionLocalOf<AppleMenuTouchHighlightState?> { null }

/** Place outside the scroll container so hit testing uses the visible menu viewport. */
@Composable
internal fun AppleMenuTouchHighlight(content: @Composable () -> Unit) {
    val state = remember { AppleMenuTouchHighlightState() }
    Box(Modifier.onGloballyPositioned { state.root = it }.pointerInput(state) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true, pass = PointerEventPass.Initial)
            state.move(down.position)
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    val pointer = event.changes.firstOrNull { it.id == down.id }
                    // Do not transfer a gesture to a second finger, and never activate a row here.
                    if (pointer == null || !pointer.pressed || event.changes.count { it.pressed } > 1) break
                    state.move(pointer.position)
                } while (true)
            } finally {
                state.clear()
            }
        }
    }) {
        CompositionLocalProvider(LocalAppleMenuTouchHighlight provides state, content = content)
    }
}

@Composable
internal fun Modifier.appleMenuTouchTarget(key: Any): Modifier {
    val state = LocalAppleMenuTouchHighlight.current ?: return this
    DisposableEffect(state, key) {
        onDispose { state.targets.remove(key) }
    }
    return onGloballyPositioned { state.targets[key] = it }
}
