package com.metrolist.shared.ui.apple

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import com.metrolist.shared.ui.components.LocalPopupSession
import com.metrolist.shared.ui.components.PopupSession
import kotlin.math.abs
import kotlin.math.roundToInt

// Consumption is scoped to a session, not a Boolean: a nested popup owns a new morph.
private val LocalConsumedGlassPopup = staticCompositionLocalOf<PopupSession?> { null }

@Composable
internal fun popupGlassMorphSession(): PopupSession? {
    val session = LocalPopupSession.current ?: return null
    val motionScale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    val consumed = LocalConsumedGlassPopup.current
    return session.takeIf { it.glassMorph && it.origin != null && consumed !== it && motionScale > 0f }
}

/** Live lens geometry changes; foreground is measured once at its destination size, never scaled. */
@Composable
internal fun ApplePopupGlassMorph(
    modifier: Modifier,
    session: PopupSession,
    targetShape: () -> Shape,
    material: @Composable (() -> Shape) -> Unit,
    propagateMinConstraints: Boolean,
    content: @Composable BoxScope.() -> Unit,
) {
    val origin = session.origin ?: return
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val windowSize = LocalWindowInfo.current.containerSize
    var windowBounds by remember(session) { mutableStateOf<Rect?>(null) }
    var destination by remember(session) { mutableStateOf<Rect?>(null) }
    var targetSize by remember(session) { mutableStateOf(IntSize.Zero) }
    val canMatch = windowBounds?.let { window ->
        val source = origin.screenBounds
        val target = destination
        val pinnedX = target != null && (abs(source.left - target.left) <= 2f || abs(source.right - target.right) <= 2f)
        val pinnedY = target != null && (abs(source.top - target.top) <= 2f || abs(source.bottom - target.bottom) <= 2f)
        source.left >= window.left - 1f && source.top >= window.top - 1f &&
            source.right <= window.right + 1f && source.bottom <= window.bottom + 1f && pinnedX && pinnedY
    } == true
    fun corner(shape: Shape, size: Size): Float {
        val outline = appleLiquidLensShape(shape).createOutline(size, direction, density)
        return if (outline is Outline.Rounded) outline.roundRect.topLeftCornerRadius.x else 0f
    }
    fun radius(): Float {
        val p = session.glassProgress.value.coerceIn(0f, 1f)
        val start = if (canMatch) corner(origin.shape, origin.screenBounds.size)
            else corner(targetShape(), Size(targetSize.width.toFloat(), targetSize.height.toFloat()))
        val end = corner(targetShape(), Size(targetSize.width.toFloat(), targetSize.height.toFloat()))
        return start + (end - start) * p
    }
    fun frame(): Rect {
        val end = Rect(0f, 0f, targetSize.width.toFloat(), targetSize.height.toFloat())
        val bounds = destination ?: return end
        val start = if (canMatch) origin.screenBounds.translate(-bounds.left, -bounds.top)
            else Rect(end.width * 0.04f, end.height * 0.04f, end.width * 0.96f, end.height * 0.96f)
        // Keep spring overshoot for geometry, but never allow negative lens dimensions.
        val p = session.glassProgress.value.coerceAtLeast(0f)
        val width = (start.width + (end.width - start.width) * p).coerceAtLeast(1f)
        val height = (start.height + (end.height - start.height) * p).coerceAtLeast(1f)
        fun edge(startLow: Float, startHigh: Float, endLow: Float, endHigh: Float, length: Float): Float = when {
            // An anchored popup keeps these edges fixed even during spring overshoot.
            canMatch && abs(startLow - endLow) <= 2f -> endLow
            canMatch && abs(startHigh - endHigh) <= 2f -> endHigh - length
            // Only screen/region clamping (or a bounded-dialog fallback) may shift an edge.
            else -> startLow + (endLow - startLow) * p
        }
        val left = edge(start.left, start.right, end.left, end.right, width)
        val top = edge(start.top, start.bottom, end.top, end.bottom, height)
        return Rect(left, top, left + width, top + height)
    }
    val animatedShape: () -> Shape = { with(density) { RoundedCornerShape(radius().toDp()) } }
    DisposableEffect(session, origin.source, canMatch) {
        session.glassTargetAttached.value = true
        if (canMatch) origin.source.morphOwner = session
        onDispose {
            session.glassTargetAttached.value = false
            if (origin.source.morphOwner === session) origin.source.morphOwner = null
        }
    }
    CompositionLocalProvider(LocalConsumedGlassPopup provides session, LocalContentColor provides Color.White) {
        Layout(modifier = modifier.onGloballyPositioned {
            val topLeft = it.positionOnScreen()
            val windowTopLeft = topLeft - it.positionInWindow()
            windowBounds = Rect(windowTopLeft.x, windowTopLeft.y,
                windowTopLeft.x + windowSize.width, windowTopLeft.y + windowSize.height)
            destination = Rect(topLeft.x, topLeft.y, topLeft.x + it.size.width, topLeft.y + it.size.height)
        }, content = {
            Box(Modifier.graphicsLayer {
                alpha = if (destination == null) 0f else ((session.glassProgress.value - 0.35f) / 0.65f).coerceIn(0f, 1f)
            }.drawWithContent {
                val current = frame()
                val path = Path().apply { addRoundRect(RoundRect(current, CornerRadius(radius()))) }
                clipPath(path) { this@drawWithContent.drawContent() }
            }, propagateMinConstraints = propagateMinConstraints, content = content)
            // Do not flash the destination before its window coordinates are known. Bounded
            // dialog windows use a local materialization instead of a clipped off-window flight.
            Box(Modifier.graphicsLayer {
                alpha = if (destination == null) 0f else if (canMatch) 1f else session.alpha.value.coerceIn(0f, 1f)
            }) { material(animatedShape) }
        }) { measurables, constraints ->
            val foreground = measurables[0].measure(constraints)
            targetSize = IntSize(foreground.width, foreground.height)
            val current = frame()
            val width = current.width.roundToInt().coerceAtLeast(1)
            val height = current.height.roundToInt().coerceAtLeast(1)
            val lens = measurables[1].measure(Constraints.fixed(width, height))
            layout(foreground.width, foreground.height) {
                lens.place(current.left.roundToInt(), current.top.roundToInt())
                // Labels stay at their final positions; the anchored lens reveals them in place.
                foreground.place(0, 0, zIndex = 1f)
            }
        }
    }
}
