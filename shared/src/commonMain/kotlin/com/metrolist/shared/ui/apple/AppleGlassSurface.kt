package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp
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
    val Frost = 18.dp
    const val Refraction = 0.10f
    const val Curve = 0.18f
    const val Dispersion = 0.025f
    const val Edge = 0.045f
}

/** Liquid renders the sampled shader material behind unmodified foreground text/icons. */
@Composable
internal fun AppleGlassSurface(modifier: Modifier = Modifier, shape: Shape = AppleContinuousPillShape,
    content: @Composable BoxScope.() -> Unit) {
    val source = LocalAppleGlassBackdrop.current
    val surfaceShape = shape
    // Library provides its own platform fallback. Extra contrast remains important on old
    // Android where frost is unavailable; never substitute an unblurred custom scene copy.
    val hasFrost = splitBackdropBlurPath.contains("RenderEffect") || splitBackdropBlurPath.startsWith("skia")
    Box(modifier.clip(shape)) {
        if (source != null) {
            Box(Modifier.matchParentSize().liquid(source.state) {
                this.shape = surfaceShape
                frost = AppleLiquidGlassStyle.Frost
                refraction = AppleLiquidGlassStyle.Refraction
                curve = AppleLiquidGlassStyle.Curve
                dispersion = AppleLiquidGlassStyle.Dispersion
                edge = AppleLiquidGlassStyle.Edge
                saturation = 1f
                contrast = 1.05f
                tint = Color.Black.copy(alpha = if (hasFrost) 0.40f else 0.86f)
            })
        } else {
            Box(Modifier.matchParentSize().background(Color(0xEE181818)))
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
            Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.015f), Color.Black.copy(alpha = 0.08f)))))
        Box(Modifier.matchParentSize().border(1.dp, Brush.verticalGradient(listOf(
            Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.18f))), shape))
        content()
    }
}
