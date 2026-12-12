package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import io.github.fletchmckee.liquid.liquid

/**
 * A dedicated sibling of the navigation-content source, never an effect on its own ancestor.
 * Two bounded diffusion layers fade to the untouched scrolling content; foreground stays sharp.
 * The host reserves a 24dp transparent tail, without changing title/account positions.
 */
@Composable
fun AppleRootGlassHeader(source: AppleGlassBackdrop, content: @Composable BoxScope.() -> Unit) {
    var bounds by remember(source) { mutableStateOf<Rect?>(null) }
    val sourceBounds = source.sourceBounds.values.toList()
    val canSample = appleGlassSourceOverlaps(sourceBounds, bounds)
    val hasRenderEffects = splitBackdropBlurPath.contains("RenderEffect") || splitBackdropBlurPath.startsWith("skia")
    Box(Modifier.fillMaxWidth().onGloballyPositioned { bounds = it.boundsInWindow() }) {
        if (canSample) {
            key(source, sourceBounds) {
                Box(Modifier.matchParentSize().headerDiffusionMask(strong = true).liquid(source.state) {
                    appleLiquidMaterial(RectangleShape)
                    frost = 28.dp
                    tint = Color.Black.copy(alpha = if (hasRenderEffects) 0.24f else 0.72f)
                    refraction = 0.08f
                    edge = 0f
                })
                Box(Modifier.matchParentSize().headerDiffusionMask(strong = false).liquid(source.state) {
                    appleLiquidMaterial(RectangleShape)
                    frost = 6.dp
                    tint = Color.Black.copy(alpha = if (hasRenderEffects) 0.08f else 0.24f)
                    // The lower band bends the real artwork, rather than painting a divider.
                    refraction = AppleLiquidGlassStyle.Refraction
                    curve = AppleLiquidGlassStyle.Curve
                    edge = AppleLiquidGlassStyle.Edge
                })
            }
        } else {
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.85f),
                0.55f to Color.Black.copy(alpha = 0.55f),
                1f to Color.Transparent,
            )))
        }
        content()
    }
}

private fun Modifier.headerDiffusionMask(strong: Boolean): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val mask = if (strong) Brush.verticalGradient(
            0f to Color.White, 0.35f to Color.White, 0.72f to Color.White.copy(alpha = 0.5f), 1f to Color.Transparent,
        ) else Brush.verticalGradient(
            0f to Color.Transparent, 0.45f to Color.White.copy(alpha = 0.2f),
            0.75f to Color.White.copy(alpha = 0.75f), 1f to Color.Transparent,
        )
        drawRect(mask, blendMode = BlendMode.DstIn)
    }
