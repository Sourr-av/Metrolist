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
import androidx.compose.ui.geometry.Offset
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

/** Sibling of the scrolling source. The title anchor keeps full diffusion below the lettering. */
@Composable
fun AppleRootGlassHeader(source: AppleGlassBackdrop, content: @Composable BoxScope.(Modifier) -> Unit) {
    var bounds by remember(source) { mutableStateOf<Rect?>(null) }
    var titleBottom by remember(source) { mutableStateOf<Float?>(null) }
    val titleAnchor = Modifier.onGloballyPositioned { titleBottom = it.boundsInWindow().bottom }
    val diffusionBottom = { titleBottom?.let { it - (bounds?.top ?: 0f) } }
    val sourceBounds = source.sourceBounds.values.toList()
    val canSample = appleGlassSourceOverlaps(sourceBounds, bounds)
    val hasRenderEffects = splitBackdropBlurPath.contains("RenderEffect") || splitBackdropBlurPath.startsWith("skia")
    Box(Modifier.fillMaxWidth().onGloballyPositioned { bounds = it.boundsInWindow() }) {
        if (canSample) {
            key(source) {
                Box(Modifier.matchParentSize().headerDiffusionMask(strong = true, titleBottom = diffusionBottom).liquid(source.state) {
                    appleLiquidMaterial(RectangleShape)
                    frost = 32.dp
                    tint = Color.Black.copy(alpha = if (hasRenderEffects) 0.12f else 0.48f)
                    refraction = 0.08f
                    edge = 0f
                })
                Box(Modifier.matchParentSize().headerDiffusionMask(strong = false, titleBottom = diffusionBottom).liquid(source.state) {
                    shape = RectangleShape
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
            // No opaque fallback strip while the source is being attached/repositioned.
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
                Color.Black.copy(alpha = 0.24f), Color.Black.copy(alpha = 0.06f),
            ))))
        }
        Box(Modifier.matchParentSize().drawWithContent {
            drawLine(Brush.horizontalGradient(listOf(
                Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.18f),
            )), Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx())
        })
        content(titleAnchor)
    }
}

private fun Modifier.headerDiffusionMask(strong: Boolean, titleBottom: () -> Float?): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val height = size.height.coerceAtLeast(1f)
        // Full-strength diffusion continues immediately below the measured title, then
        // gives way to the clear bottom lens. Neither region has rounded side cutouts.
        val solidEnd = ((titleBottom() ?: (height - 40.dp.toPx())) + 12.dp.toPx()).coerceIn(0f, height)
        val fadeEnd = (height - 8.dp.toPx()).coerceAtLeast(solidEnd)
        val a = solidEnd / height
        val b = fadeEnd / height
        val mask = if (strong) Brush.verticalGradient(
            0f to Color.White, a to Color.White, b to Color.Transparent, 1f to Color.Transparent,
        ) else Brush.verticalGradient(
            0f to Color.Transparent, a to Color.Transparent, b to Color.White, 1f to Color.White,
        )
        drawRect(mask, blendMode = BlendMode.DstIn)
    }
