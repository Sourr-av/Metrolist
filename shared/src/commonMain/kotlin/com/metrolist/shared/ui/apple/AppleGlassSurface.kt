package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.navigation.navigationPopupSource
import com.metrolist.shared.settings.GlassTuning
import com.metrolist.shared.settings.Settings
import io.github.fletchmckee.liquid.LiquidScope
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.liquid
import io.github.fletchmckee.liquid.rememberLiquidState

/** Wrapper keeps the third-party state out of Android host signatures. */
@Stable
class AppleGlassBackdrop internal constructor(
    internal val state: LiquidState,
    internal val trial: AppleTrialBackdrop?,
) {
    internal val sourceBounds = mutableStateMapOf<Any, Rect>()
    internal val sourceScreenBounds = mutableStateMapOf<Any, Rect>()
}
val LocalAppleGlassBackdrop = staticCompositionLocalOf<AppleGlassBackdrop?> { null }
// Search always uses its own state, even while an outgoing Search page is retained inside
// the main navigation scene. Liquid cannot sample an ancestor using the same LiquidState.
val LocalAppleSearchGlassBackdrop = staticCompositionLocalOf<AppleGlassBackdrop?> { null }

@Composable
fun rememberAppleGlassBackdrop(backdropTrial: Boolean = false): AppleGlassBackdrop {
    val state = rememberLiquidState()
    val trial = if (backdropTrial) rememberAppleTrialBackdrop() else null
    return remember(state, trial) { AppleGlassBackdrop(state, trial) }
}

/** Only scene nodes are sources. Glass controls are sibling effect nodes, never descendants. */
fun Modifier.appleGlassSource(source: AppleGlassBackdrop): Modifier =
    then(AppleGlassSourceBoundsElement(source)).liquefiable(source.state)
        .let { source.trial?.capture(it) ?: it }

private data class AppleGlassSourceBoundsElement(val source: AppleGlassBackdrop) : ModifierNodeElement<AppleGlassSourceBoundsNode>() {
    override fun create() = AppleGlassSourceBoundsNode(source)
    override fun update(node: AppleGlassSourceBoundsNode) { node.updateSource(source) }
    override fun InspectorInfo.inspectableProperties() { name = "appleGlassSourceBounds" }
}

private class AppleGlassSourceBoundsNode(private var source: AppleGlassBackdrop) : Modifier.Node(), GlobalPositionAwareModifierNode {
    fun updateSource(next: AppleGlassBackdrop) {
        if (source === next) return
        source.sourceBounds.remove(this)
        source.sourceScreenBounds.remove(this)
        source = next
    }
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        source.sourceBounds[this] = coordinates.boundsInWindow()
        source.sourceScreenBounds[this] = coordinates.glassBoundsOnScreen()
    }
    override fun onDetach() {
        source.sourceBounds.remove(this)
        source.sourceScreenBounds.remove(this)
    }
}

private fun LayoutCoordinates.glassBoundsOnScreen(): Rect {
    val origin = positionOnScreen()
    return Rect(origin.x, origin.y, origin.x + size.width, origin.y + size.height)
}

internal enum class AppleGlassMaterial { Standard, Menu, Panel, InsetAction, PrimaryInsetAction }

internal fun appleGlassSourceOverlaps(sources: List<Rect>, effect: Rect?): Boolean =
    effect != null && effect.width > 0f && effect.height > 0f &&
        sources.any { it.width > 0f && it.height > 0f && it.overlaps(effect) }

// Liquid 1.1.1 only normalizes CircleShape/RoundedCornerShape; custom Shape types
// otherwise get zero shader corner radii even if their visible outline is a capsule.
internal fun appleLiquidLensShape(shape: Shape): Shape =
    if (shape === AppleContinuousPillShape) RoundedCornerShape(50) else shape

internal object AppleLiquidGlassStyle {
    // Original clear-lens preset. User tuning is persisted and shared by all glass scenes.
    val Frost get() = Settings.shared.liquidGlassFrost.coerceIn(0f, 40f).dp
    val Corner get() = Settings.shared.liquidGlassCorner.coerceIn(0f, 60f).dp
    val Shape get() = RoundedCornerShape(Corner)
    val Refraction get() = Settings.shared.liquidGlassRefraction.coerceIn(0f, 1f)
    val Curve get() = Settings.shared.liquidGlassCurve.coerceIn(0f, 1f)
    val Dispersion get() = Settings.shared.liquidGlassDispersion.coerceIn(0f, 1f)
    val Edge get() = Settings.shared.liquidGlassEdge.coerceIn(0f, 1f)
    val Saturation get() = Settings.shared.liquidGlassSaturation.coerceIn(0f, 2f)
    val OutlineWidth = 0.5.dp
    val OutlineColor = Color.White.copy(alpha = 0.16f)
    val Tint = Color.Black.copy(alpha = 0.12f)
    val Fallback = Color(0xEE181818)
    val Sheen = Brush.verticalGradient(listOf(
        Color.White.copy(alpha = 0.04f), Color.Transparent, Color.Black.copy(alpha = 0.025f),
    ))
}

/** Paint only the material, before foreground content; never blur/tint the glyphs. */
internal fun Modifier.appleGlassFinish(shape: Shape): Modifier =
    background(AppleLiquidGlassStyle.Sheen)
        .border(AppleLiquidGlassStyle.OutlineWidth, AppleLiquidGlassStyle.OutlineColor, shape)

// Button material uses a page-local scene, never the enclosing navigation/dock source.
// A source may contain effects for OTHER states, but must never contain its own effects.
internal val LocalAppleButtonGlassBackdrop = staticCompositionLocalOf<AppleGlassBackdrop?> { null }

@Composable
internal fun AppleButtonGlassScope(content: @Composable () -> Unit) {
    val scene = rememberAppleGlassBackdrop()
    CompositionLocalProvider(LocalAppleButtonGlassBackdrop provides scene, content = content)
}

/** Capture artwork or passive content including text, never an ancestor of same-scene glass effects. */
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
    tint = if (hasRenderEffects) AppleLiquidGlassStyle.Tint else AppleLiquidGlassStyle.Fallback
}

/** Liquid renders the sampled shader material behind unmodified foreground text/icons. */
@Composable
internal fun AppleGlassSurface(modifier: Modifier = Modifier, shape: Shape = AppleLiquidGlassStyle.Shape,
    sceneKey: Any? = null,
    shapeProvider: (() -> Shape)? = null,
    material: AppleGlassMaterial = AppleGlassMaterial.Standard,
    glassTuning: GlassTuning? = null,
    crossWindow: Boolean = false,
    propagateMinConstraints: Boolean = false,
    backdropTrial: Boolean = false,
    content: @Composable BoxScope.() -> Unit) {
    val morphSession = popupGlassMorphSession()
    if (morphSession != null) {
        ApplePopupGlassMorph(modifier, morphSession, shapeProvider ?: { shape },
            material = { animatedShape ->
                AppleGlassSurface(Modifier.fillMaxSize(), shape = shape, sceneKey = sceneKey,
                    shapeProvider = animatedShape, material = material, glassTuning = glassTuning,
                    crossWindow = crossWindow, backdropTrial = backdropTrial, content = {})
            }, propagateMinConstraints = propagateMinConstraints, content = content)
        return
    }
    val source = LocalAppleGlassBackdrop.current
    val density = LocalDensity.current
    // Liquid takes a radius, not Gaussian sigma: sigmaPx = 0.57735 * radiusPx + 0.5.
    val menuFrost = with(density) { ((Settings.shared.menuGlassFrost.coerceIn(0f, 40f).dp.toPx() - 0.5f).coerceAtLeast(0f) / 0.57735f).toDp() }
    val surfaceShape = shape
    var effectBounds by remember(source) { mutableStateOf<Rect?>(null) }
    val canSample by remember(source, crossWindow) {
        derivedStateOf(structuralEqualityPolicy()) { appleGlassSourceOverlaps(
            (if (crossWindow) source?.sourceScreenBounds else source?.sourceBounds)?.values?.toList().orEmpty(), effectBounds) }
    }
    Box(modifier.navigationPopupSource(shape, glass = true).onGloballyPositioned {
        effectBounds = if (crossWindow) it.glassBoundsOnScreen() else it.boundsInWindow()
    }.graphicsLayer {
        this.shape = shapeProvider?.invoke() ?: surfaceShape
        clip = true
    }, propagateMinConstraints = propagateMinConstraints) {
        if (source != null && canSample) {
            // Liquid can retain its last recorded layer when no source overlaps. Do not
            // retain that effect node while overlap is invalid or across track changes.
            key(source, sceneKey) {
                val trial = source.trial.takeIf { backdropTrial }
                Box(Modifier.matchParentSize().then(if (trial != null)
                    trial.effect(Modifier) { shapeProvider?.invoke() ?: surfaceShape }
                else Modifier.liquid(source.state) {
                    appleLiquidMaterial(shapeProvider?.invoke() ?: surfaceShape)
                    if (material == AppleGlassMaterial.Menu) {
                        // Independent text-heavy menu preset, adjustable without changing controls/dialogs.
                        val settings = Settings.shared
                        frost = menuFrost
                        refraction = settings.menuGlassRefraction.coerceIn(0f, 1f)
                        curve = settings.menuGlassCurve.coerceIn(0f, 1f)
                        edge = settings.menuGlassEdge.coerceIn(0f, 1f)
                        dispersion = settings.menuGlassDispersion.coerceIn(0f, 1f)
                        saturation = settings.menuGlassSaturation.coerceIn(0f, 2f)
                        contrast = settings.menuGlassContrast.coerceIn(0f, 2f)
                        val hasEffects = splitBackdropBlurPath.contains("RenderEffect") || splitBackdropBlurPath.startsWith("skia")
                        tint = if (hasEffects) Color.Black.copy(alpha = settings.menuGlassTint.coerceIn(0f, 1f)) else AppleLiquidGlassStyle.Fallback
                    } else if (material != AppleGlassMaterial.Standard) {
                        val inset = material != AppleGlassMaterial.Panel
                        frost = if (inset) 8.dp else 24.dp
                        refraction = if (inset) 0.10f else 0.18f
                        curve = if (inset) 0.12f else 0.32f
                        edge = if (inset) 0.30f else 0.16f
                        dispersion = 0f
                        val hasEffects = splitBackdropBlurPath.contains("RenderEffect") || splitBackdropBlurPath.startsWith("skia")
                        tint = if (hasEffects) when (material) {
                            AppleGlassMaterial.InsetAction -> Color.Black.copy(alpha = 0.32f)
                            AppleGlassMaterial.PrimaryInsetAction -> Color.White.copy(alpha = 0.08f)
                            else -> Color.Black.copy(alpha = 0.24f)
                        } else AppleLiquidGlassStyle.Fallback
                    }
                    glassTuning?.let { tuning ->
                        frost = tuning.frost.coerceIn(0f, 40f).dp
                        refraction = tuning.refraction.coerceIn(0f, 1f)
                        curve = tuning.curve.coerceIn(0f, 1f)
                        edge = tuning.edge.coerceIn(0f, 1f)
                        saturation = tuning.saturation.coerceIn(0f, 2f)
                        contrast = tuning.contrast.coerceIn(0f, 2f)
                        dispersion = tuning.dispersion.coerceIn(0f, 1f)
                        val hasEffects = splitBackdropBlurPath.contains("RenderEffect") || splitBackdropBlurPath.startsWith("skia")
                        tint = if (hasEffects) {
                            (if (material == AppleGlassMaterial.PrimaryInsetAction) Color.White else Color.Black)
                                .copy(alpha = tuning.tint.coerceIn(0f, 1f))
                        } else AppleLiquidGlassStyle.Fallback
                    }
                }))
            }
        } else {
            Box(Modifier.matchParentSize().background(AppleLiquidGlassStyle.Fallback))
        }
        Box(Modifier.matchParentSize().then(if (shapeProvider == null) Modifier.appleGlassFinish(shape) else
            Modifier.background(AppleLiquidGlassStyle.Sheen).drawWithContent {
                drawContent()
                drawOutline(shapeProvider().createOutline(size, layoutDirection, this),
                    AppleLiquidGlassStyle.OutlineColor, style = Stroke(AppleLiquidGlassStyle.OutlineWidth.toPx()))
            }))
        if (material == AppleGlassMaterial.InsetAction || material == AppleGlassMaterial.PrimaryInsetAction) {
            // A dark upper inner edge and lower highlight recess the action without an opaque fill.
            Box(Modifier.matchParentSize().border(1.dp, Brush.verticalGradient(listOf(
                Color.Black.copy(alpha = 0.48f), Color.Transparent, Color.White.copy(alpha = 0.30f),
            )), shape))
        }
        CompositionLocalProvider(LocalContentColor provides Color.White) { content() }
    }
}
