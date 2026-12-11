package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.dp
import io.github.fletchmckee.liquid.LiquidScope
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.liquid
import io.github.fletchmckee.liquid.rememberLiquidState

/** Wrapper keeps the third-party state out of Android host signatures. */
@Stable
class AppleGlassBackdrop internal constructor(internal val state: LiquidState) {
    internal val sourceBounds = mutableStateMapOf<Any, Rect>()
}
val LocalAppleGlassBackdrop = staticCompositionLocalOf<AppleGlassBackdrop?> { null }
// Search always uses its own state, even while an outgoing Search page is retained inside
// the main navigation scene. Liquid cannot sample an ancestor using the same LiquidState.
val LocalAppleSearchGlassBackdrop = staticCompositionLocalOf<AppleGlassBackdrop?> { null }

@Composable
fun rememberAppleGlassBackdrop(): AppleGlassBackdrop {
    val state = rememberLiquidState()
    return remember(state) { AppleGlassBackdrop(state) }
}

/** Only scene nodes are sources. Glass controls are sibling effect nodes, never descendants. */
fun Modifier.appleGlassSource(source: AppleGlassBackdrop): Modifier =
    then(AppleGlassSourceBoundsElement(source)).liquefiable(source.state)

private data class AppleGlassSourceBoundsElement(val source: AppleGlassBackdrop) : ModifierNodeElement<AppleGlassSourceBoundsNode>() {
    override fun create() = AppleGlassSourceBoundsNode(source)
    override fun update(node: AppleGlassSourceBoundsNode) { node.updateSource(source) }
    override fun InspectorInfo.inspectableProperties() { name = "appleGlassSourceBounds" }
}

private class AppleGlassSourceBoundsNode(private var source: AppleGlassBackdrop) : Modifier.Node(), GlobalPositionAwareModifierNode {
    fun updateSource(next: AppleGlassBackdrop) {
        if (source === next) return
        source.sourceBounds.remove(this)
        source = next
    }
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        source.sourceBounds[this] = coordinates.boundsInWindow()
    }
    override fun onDetach() { source.sourceBounds.remove(this) }
}

internal fun appleGlassSourceOverlaps(sources: List<Rect>, effect: Rect?): Boolean =
    effect != null && effect.width > 0f && effect.height > 0f &&
        sources.any { it.width > 0f && it.height > 0f && it.overlaps(effect) }

// Liquid 1.1.1 only normalizes CircleShape/RoundedCornerShape; custom Shape types
// otherwise get zero shader corner radii even if their visible outline is a capsule.
internal fun appleLiquidLensShape(shape: Shape): Shape =
    if (shape === AppleContinuousPillShape) RoundedCornerShape(50) else shape

internal object AppleLiquidGlassStyle {
    // User's Liquid demo preset with a light readability frost.
    val Frost = 4.dp
    val Corner = 30.dp
    val Shape = RoundedCornerShape(Corner)
    const val Refraction = 0.25f
    const val Curve = 0.25f
    const val Dispersion = 0f
    // Disable the broad shader rim. Draw one controlled hairline instead.
    const val Edge = 0f
    val OutlineWidth = 0.5.dp
    val OutlineColor = Color.White.copy(alpha = 0.16f)
    const val Saturation = 1f
}

// Button material uses a page-local scene, never the enclosing navigation/dock source.
// A source may contain effects for OTHER states, but must never contain its own effects.
internal val LocalAppleButtonGlassBackdrop = staticCompositionLocalOf<AppleGlassBackdrop?> { null }

@Composable
internal fun AppleButtonGlassScope(content: @Composable () -> Unit) {
    val scene = rememberAppleGlassBackdrop()
    CompositionLocalProvider(LocalAppleButtonGlassBackdrop provides scene, content = content)
}

/** Apply only to background/artwork leaves, never to a container holding buttons. */
@Composable
internal fun Modifier.appleButtonGlassSource(): Modifier {
    val scene = LocalAppleButtonGlassBackdrop.current
    return if (scene != null) appleGlassSource(scene) else this
}

internal fun LiquidScope.appleLiquidMaterial(surfaceShape: Shape) {
    shape = appleLiquidLensShape(surfaceShape)
    frost = AppleLiquidGlassStyle.Frost
    refraction = AppleLiquidGlassStyle.Refraction
    curve = AppleLiquidGlassStyle.Curve
    dispersion = AppleLiquidGlassStyle.Dispersion
    edge = AppleLiquidGlassStyle.Edge
    saturation = AppleLiquidGlassStyle.Saturation
    contrast = 1f
    val hasRenderEffects = splitBackdropBlurPath.contains("RenderEffect") || splitBackdropBlurPath.startsWith("skia")
    tint = Color.Black.copy(alpha = if (hasRenderEffects) 0.12f else 0.86f)
}

/** Liquid renders the sampled shader material behind unmodified foreground text/icons. */
@Composable
internal fun AppleGlassSurface(modifier: Modifier = Modifier, shape: Shape = AppleLiquidGlassStyle.Shape,
    sceneKey: Any? = null,
    content: @Composable BoxScope.() -> Unit) {
    val source = LocalAppleGlassBackdrop.current
    val surfaceShape = shape
    var effectBounds by remember(source) { mutableStateOf<Rect?>(null) }
    val sourceBounds = source?.sourceBounds?.values?.toList().orEmpty()
    val canSample = appleGlassSourceOverlaps(sourceBounds, effectBounds)
    Box(modifier.onGloballyPositioned { effectBounds = it.boundsInWindow() }.clip(shape)) {
        if (source != null && canSample) {
            // Liquid can retain its last recorded layer when no source overlaps. Do not
            // retain that effect node across invalid geometry, viewport or track changes.
            key(source, sourceBounds, sceneKey) {
                Box(Modifier.matchParentSize().liquid(source.state) {
                    appleLiquidMaterial(surfaceShape)
                })
            }
        } else {
            Box(Modifier.matchParentSize().background(Color(0xEE181818)))
        }
        Box(Modifier.matchParentSize().border(AppleLiquidGlassStyle.OutlineWidth,
            AppleLiquidGlassStyle.OutlineColor, shape))
        content()
    }
}
