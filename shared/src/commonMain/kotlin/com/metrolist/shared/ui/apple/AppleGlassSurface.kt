package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp
import io.github.fletchmckee.liquid.LiquidScope
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.liquid
import io.github.fletchmckee.liquid.rememberLiquidState

/** Wrapper keeps the third-party state out of Android host signatures. */
@Stable
class AppleGlassBackdrop internal constructor(internal val state: LiquidState)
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
fun Modifier.appleGlassSource(source: AppleGlassBackdrop): Modifier = liquefiable(source.state)

internal object AppleLiquidGlassStyle {
    // User's Liquid demo preset with a light readability frost.
    val Frost = 4.dp
    val Corner = 30.dp
    val Shape = RoundedCornerShape(Corner)
    const val Refraction = 0.25f
    const val Curve = 0.25f
    const val Dispersion = 0f
    const val Edge = 0.10f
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
    shape = surfaceShape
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
    content: @Composable BoxScope.() -> Unit) {
    val source = LocalAppleGlassBackdrop.current
    val surfaceShape = shape
    Box(modifier.clip(shape)) {
        if (source != null) {
            Box(Modifier.matchParentSize().liquid(source.state) {
                appleLiquidMaterial(surfaceShape)
            })
        } else {
            Box(Modifier.matchParentSize().background(Color(0xEE181818)))
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
            Color.White.copy(alpha = 0.04f), Color.Transparent, Color.Black.copy(alpha = 0.025f)))))
        Box(Modifier.matchParentSize().border(1.dp, Brush.verticalGradient(listOf(
            Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.025f), Color.White.copy(alpha = 0.09f))), shape))
        content()
    }
}
