package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import io.github.fletchmckee.liquid.liquid

/**
 * A dedicated sibling of the navigation-content source, never an effect on its own ancestor.
 * Two bounded diffusion layers fade to the untouched scrolling content; foreground stays sharp.
 * The lower 24dp is a clear, explicitly edged lens; title/account positions stay unchanged.
 */
@Composable
fun AppleRootGlassHeader(source: AppleGlassBackdrop, content: @Composable BoxScope.() -> Unit) {
    var bounds by remember(source) { mutableStateOf<Rect?>(null) }
    val sourceBounds = source.sourceBounds.values.toList()
    val canSample = appleGlassSourceOverlaps(sourceBounds, bounds)
    val hasRenderEffects = splitBackdropBlurPath.contains("RenderEffect") || splitBackdropBlurPath.startsWith("skia")
    val lensShape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
    Box(Modifier.fillMaxWidth().onGloballyPositioned { bounds = it.boundsInWindow() }.clip(lensShape)) {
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
                    // The requested clear-lens preset applies at the actual bottom boundary.
                    shape = lensShape
                    frost = 0.dp
                    refraction = 0.25f
                    curve = 0.25f
                    edge = 0.10f
                    saturation = 1f
                    dispersion = 0f
                    contrast = 1f
                    tint = Color.Black.copy(alpha = if (hasRenderEffects) 0.08f else 0.24f)
                })
            }
        } else {
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.85f),
                0.55f to Color.Black.copy(alpha = 0.55f),
                1f to Color.Transparent,
            )))
        }
        Box(Modifier.matchParentSize().drawWithContent {
            val outline = lensShape.createOutline(size, layoutDirection, this)
            clipRect(top = (size.height - 31.dp.toPx()).coerceAtLeast(0f)) {
                drawOutline(outline, Brush.horizontalGradient(listOf(
                    Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.18f),
                )), style = Stroke(1.dp.toPx()))
            }
        })
        content()
    }
}

private fun Modifier.headerDiffusionMask(strong: Boolean): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val mask = if (strong) Brush.verticalGradient(
            0f to Color.White, 0.35f to Color.White, 0.72f to Color.White.copy(alpha = 0.5f), 1f to Color.Transparent,
        ) else Brush.verticalGradient(
            0f to Color.Transparent, 0.4f to Color.White.copy(alpha = 0.15f),
            0.7f to Color.White, 1f to Color.White,
        )
        drawRect(mask, blendMode = BlendMode.DstIn)
    }
