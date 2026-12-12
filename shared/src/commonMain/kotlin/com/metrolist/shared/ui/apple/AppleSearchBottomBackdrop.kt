package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import io.github.fletchmckee.liquid.liquid

/** Passive sibling of the Search source. Never captures or blurs the floating controls. */
@Composable
internal fun AppleSearchBottomBackdrop(source: AppleGlassBackdrop, modifier: Modifier = Modifier) {
    var bounds by remember(source) { mutableStateOf<Rect?>(null) }
    val canSample by remember(source) {
        derivedStateOf { appleGlassSourceOverlaps(source.sourceBounds.values.toList(), bounds) }
    }
    Box(modifier.onGloballyPositioned { bounds = it.boundsInWindow() }
        .clipToBounds().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            // Keep the top seamless; full frost/readability is reached before the player.
            drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.25f to Color.Black, 1f to Color.Black),
                blendMode = BlendMode.DstIn)
        }) {
        if (canSample) Box(Modifier.fillMaxSize().liquid(source.state) {
            shape = RectangleShape
            frost = 28.dp
            tint = Color.Black.copy(alpha = 0.20f)
            refraction = 0f
            curve = 0f
            edge = 0f
            dispersion = 0f
            saturation = 0.85f
            contrast = 0.9f
        })
        // Also provides readable degradation on devices without runtime blur support.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
            Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.72f),
        ))))
    }
}
