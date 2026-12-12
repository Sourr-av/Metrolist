package com.metrolist.shared.ui.components

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import kotlin.math.abs
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.metrolist.shared.ui.navigation.LocalNavigationContainerState
import com.metrolist.shared.ui.navigation.NavigationPopupOrigin
import com.metrolist.shared.ui.navigation.blockInput
import com.metrolist.shared.ui.navigation.resetPopupSource
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.window.Dialog as PlatformDialog
import androidx.compose.ui.window.Popup as PlatformPopup

internal class PopupSession {
    val state = PopupTransitionState()
    val alpha = Animatable(0f)
    val scale = Animatable(0.95f)
    val glassProgress = Animatable(0f)
    val glassTargetAttached = mutableStateOf(false)
    var glassMorph = false
    var anchorToSource = false
    val sheetVisible = mutableStateOf(false)
    var origin: NavigationPopupOrigin? = null
}

internal val LocalPopupSession = staticCompositionLocalOf<PopupSession?> { null }

@Composable
internal fun popupSheetVisibility(
    visible: Boolean,
    sheetVisible: Boolean,
): Boolean {
    val session = LocalPopupSession.current ?: return visible
    val requested = visible && session.state.targetVisible
    SideEffect { session.sheetVisible.value = requested || sheetVisible }
    DisposableEffect(session.sheetVisible) {
        onDispose { session.sheetVisible.value = false }
    }
    return requested
}

@Composable
private fun rememberPopupSession(visible: Boolean): PopupSession {
    val session = remember { PopupSession() }
    val containers = LocalNavigationContainerState.current
    val modern = com.metrolist.shared.ui.apple.modernCollectionLayoutEnabled()
    if (session.state.request(visible) && visible) {
        session.origin = containers?.takePopupSource()
        session.anchorToSource = modern && session.origin != null
        session.glassMorph = modern && session.origin?.glass == true
    }
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(visible) {
        session.state.animate {
            coroutineScope {
                launch { session.alpha.animateTo(if (visible) 1f else 0f, effects) }
                launch { session.scale.animateTo(if (visible) 1f else 0.95f, spatial) }
                // App-tuned underdamped geometry spring, not an Apple private constant.
                if (session.glassMorph) launch {
                    session.glassProgress.animateTo(if (visible) 1f else 0f,
                        spring(dampingRatio = 0.68f, stiffness = 380f))
                }
            }
        }
    }
    DisposableEffect(session) {
        onDispose { session.state.dispose() }
    }
    return session
}

/** Standalone dialogs share the same source/session contract as PopupVisibility callers. */
@Composable
internal fun PopupSessionScope(content: @Composable () -> Unit) {
    val session = LocalPopupSession.current ?: rememberPopupSession(true)
    CompositionLocalProvider(LocalPopupSession provides session, content = content)
}

@Composable
fun PopupVisibility(
    visible: Boolean,
    onHidden: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val session = rememberPopupSession(visible)
    val hidden = rememberUpdatedState(onHidden)
    var requested by remember { mutableStateOf(false) }
    LaunchedEffect(visible, session.state.retained, session.sheetVisible.value) {
        if (visible) requested = true
        if (requested && !visible && !session.state.retained && !session.sheetVisible.value) {
            requested = false
            hidden.value?.invoke()
        }
    }
    if (visible || session.state.retained || session.sheetVisible.value) {
        CompositionLocalProvider(LocalPopupSession provides session, content = content)
    }
}

@Composable
fun Modifier.popupMotion(interactive: Boolean = true, scaleContent: Boolean = true): Modifier {
    val session = LocalPopupSession.current ?: rememberPopupSession(true)
    var bounds by remember(session) { mutableStateOf<Rect?>(null) }
    val measured = if (session.anchorToSource) onGloballyPositioned {
        val topLeft = it.positionOnScreen()
        bounds = Rect(topLeft.x, topLeft.y, topLeft.x + it.size.width, topLeft.y + it.size.height)
    } else this
    return measured.graphicsLayer {
        val morphing = session.glassMorph && session.glassTargetAttached.value
        val source = session.origin?.screenBounds
        val target = bounds
        // Plain triggers share the menu's placement rule; their scale-in must also keep
        // that corner fixed instead of nudging an otherwise correctly placed rectangle.
        transformOrigin = if (session.anchorToSource && source != null && target != null) TransformOrigin(
            if (abs(source.left - target.left) <= abs(source.right - target.right)) 0f else 1f,
            if (abs(source.top - target.top) <= abs(source.bottom - target.bottom)) 0f else 1f,
        ) else TransformOrigin.Center
        alpha = if (session.anchorToSource && target == null) 0f
            else if (morphing) 1f else session.alpha.value.coerceIn(0f, 1f)
        scaleX = if (morphing || (session.anchorToSource && !scaleContent)) 1f else session.scale.value
        scaleY = scaleX
    }.blockInput(!session.state.acceptsInput || !interactive)
}

@Composable
internal fun Modifier.popupWindowBounds(
    windowSize: IntSize,
    onDismissRequest: () -> Unit,
    dismissOnClickOutside: Boolean = true,
    positionProvider: PopupPositionProvider? = null,
): Modifier {
    val origin = LocalPopupSession.current?.origin ?: return this
    val anchored = LocalPopupSession.current?.anchorToSource == true
    val margin = with(LocalDensity.current) { 16.dp.roundToPx() }
    var contentBounds by remember { mutableStateOf(Rect.Zero) }
    val acceptsInput = LocalPopupSession.current?.state?.acceptsInput != false
    return blockInput(!acceptsInput)
        .resetPopupSource(LocalNavigationContainerState.current)
        .pointerInput(dismissOnClickOutside, onDismissRequest) {
            detectTapGestures { position ->
                if (dismissOnClickOutside && !contentBounds.contains(position)) onDismissRequest()
            }
        }.layout { measurable, constraints ->
            val width = constraints.constrainWidth(windowSize.width)
            val height = constraints.constrainHeight(windowSize.height)
            val anchor = origin.windowBounds.roundToIntRect()
            // Do not move a valid source merely to add the usual floating-menu margin.
            val safeRegion = IntRect(minOf(margin, anchor.left.coerceAtLeast(0)),
                minOf(margin, anchor.top.coerceAtLeast(0)),
                maxOf(width - margin, anchor.right.coerceAtMost(width)),
                maxOf(height - margin, anchor.bottom.coerceAtMost(height)))
            val requestedRegion = (positionProvider as? GlassPopupPositionProvider)?.glassRegion
            val region = if (requestedRegion == null) safeRegion else IntRect(
                maxOf(safeRegion.left, requestedRegion.left), maxOf(safeRegion.top, requestedRegion.top),
                minOf(safeRegion.right, requestedRegion.right).coerceAtLeast(maxOf(safeRegion.left, requestedRegion.left)),
                minOf(safeRegion.bottom, requestedRegion.bottom).coerceAtLeast(maxOf(safeRegion.top, requestedRegion.top)))
            // Let tall menus scroll in the larger quadrant instead of sliding the anchor.
            val anchoredWidth = maxOf(region.right - anchor.left, anchor.right - region.left)
                .coerceIn(1, region.width.coerceAtLeast(1))
            val anchoredHeight = maxOf(region.bottom - anchor.top, anchor.bottom - region.top)
                .coerceIn(1, region.height.coerceAtLeast(1))
            val child = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0,
                maxWidth = if (anchored) anchoredWidth else width,
                maxHeight = if (anchored) anchoredHeight else height))
            val offset = if (anchored) anchoredGlassPopupOffset(origin.windowBounds.roundToIntRect(),
                IntSize(child.width, child.height), region) else
                positionProvider?.calculatePosition(
                    origin.windowBounds.roundToIntRect(),
                    IntSize(width, height),
                    layoutDirection,
                    IntSize(child.width, child.height),
                ) ?: IntOffset((width - child.width) / 2, (height - child.height) / 2)
            contentBounds = Rect(offset.toOffset(), IntSize(child.width, child.height).toSize())
            layout(width, height) { child.place(offset) }
        }
}

@Composable
fun <T : Any> PopupContent(
    value: T?,
    content: @Composable (T) -> Unit,
) {
    var retained by remember { mutableStateOf(value) }
    if (value != null) retained = value
    PopupVisibility(value != null) { retained?.let { content(it) } }
}

@Composable
fun Dialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val session = LocalPopupSession.current ?: rememberPopupSession(true)
    PlatformDialog(onDismissRequest, properties) {
        CompositionLocalProvider(LocalDensity provides density, LocalPopupSession provides session) {
            // A fullscreen window must not scale a separately anchored dialog panel.
            Box(Modifier.popupMotion(scaleContent = false)) { content() }
        }
    }
}

@Composable
internal fun Popup(
    popupPositionProvider: PopupPositionProvider,
    onDismissRequest: () -> Unit,
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable () -> Unit,
) {
    if (LocalPopupSession.current == null) {
        PopupSessionScope { Popup(popupPositionProvider, onDismissRequest, properties, content) }
        return
    }
    val windowSize = LocalWindowInfo.current.containerSize
    val sourced = LocalPopupSession.current?.origin != null
    val position =
        if (sourced) {
            remember {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize,
                    ) = IntOffset.Zero
                }
            }
        } else {
            popupPositionProvider
        }
    PlatformPopup(position, onDismissRequest, properties = properties) {
        Box(Modifier.popupWindowBounds(windowSize, onDismissRequest, properties.dismissOnClickOutside, popupPositionProvider)) { content() }
    }
}
