package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.fletchmckee.liquid.liquid

/** One frosted, edge-to-edge material over the entire scrolling navigation scene. */
@Composable
fun AppleRootGlassHeader(source: AppleGlassBackdrop, topInset: Dp = 0.dp, content: @Composable BoxScope.() -> Unit) {
    var bounds by remember(source) { mutableStateOf<Rect?>(null) }
    val canSample by remember(source) {
        derivedStateOf(structuralEqualityPolicy()) {
            appleGlassSourceOverlaps(source.sourceBounds.values.toList(), bounds)
        }
    }
    val hasRenderEffects = splitBackdropBlurPath.contains("RenderEffect") || splitBackdropBlurPath.startsWith("skia")
    Box(Modifier.fillMaxWidth().onGloballyPositioned { bounds = it.boundsInWindow() }
        .clipToBounds().background(Color.Black)) {
        if (canSample) {
            key(source) {
                // The source starts at the window's top edge. Extending above it records
                // transparent rows, whose blurred alpha exposes the sharp page underneath.
                // Keep only bottom overscan; Liquid's CLAMP blur extends the filled top row.
                Layout(content = {
                    Box(Modifier.liquid(source.state) {
                        shape = RectangleShape
                        frost = 32.dp
                        tint = Color.Black.copy(alpha = if (hasRenderEffects) 0.14f else 0.48f)
                        refraction = 0.18f
                        curve = 0.25f
                        edge = 0f
                        saturation = 1.08f
                        dispersion = 0f
                        contrast = 1f
                    })
                }, modifier = Modifier.matchParentSize()) { measurables, constraints ->
                    val overscan = 40.dp.roundToPx()
                    val material = measurables.single().measure(Constraints.fixed(
                        constraints.maxWidth, constraints.maxHeight + overscan,
                    ))
                    layout(constraints.maxWidth, constraints.maxHeight) { material.place(0, 0) }
                }
            }
        } else {
            Box(Modifier.matchParentSize().background(Color.Black))
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
            Color.White.copy(alpha = 0.045f), Color.White.copy(alpha = 0.015f),
        ))).drawWithContent {
            drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, size.height - 0.25.dp.toPx()),
                Offset(size.width, size.height - 0.25.dp.toPx()), 0.5.dp.toPx())
        })
        // Reserve the status area inside the material, not outside its sampled bounds.
        Box(Modifier.fillMaxWidth().padding(top = topInset), content = content)
    }
}
