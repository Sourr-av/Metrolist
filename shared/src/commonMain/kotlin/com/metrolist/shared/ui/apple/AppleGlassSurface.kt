package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

class AppleGlassBackdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)
    internal var recording = false
    internal var ready = false
}
val LocalAppleGlassBackdrop = staticCompositionLocalOf<AppleGlassBackdrop?> { null }
@Composable
fun rememberAppleGlassBackdrop(): AppleGlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { AppleGlassBackdrop(layer) }
}

/** Record scene pixels only. The recursion guard excludes glass sampling during transition captures. */
fun Modifier.appleGlassSource(source: AppleGlassBackdrop): Modifier =
    onGloballyPositioned { source.origin = it.positionInRoot() }.drawWithContent {
        source.recording = true
        try { source.layer.record { this@drawWithContent.drawContent() } }
        finally { source.recording = false }
        source.ready = true
        drawLayer(source.layer)
    }

/** Actual scene sampling/blur lives behind, never on, the foreground text and icons. */
@Composable
internal fun AppleGlassSurface(modifier: Modifier = Modifier, shape: Shape = AppleContinuousPillShape,
    content: @Composable BoxScope.() -> Unit) {
    val source = LocalAppleGlassBackdrop.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val blur = with(LocalDensity.current) { 24.dp.toPx() }
    val hardwareBlur = splitBackdropBlurPath.contains("RenderEffect") || splitBackdropBlurPath.startsWith("skia")
    Box(modifier.onGloballyPositioned { origin = it.positionInRoot() }.clip(shape)) {
        if (source != null && hardwareBlur) {
            Box(Modifier.matchParentSize().splitBackdropBlur(blur).drawWithContent {
                if (source.ready && !source.recording) {
                    // Mild lens magnification, not a claim of Apple's optical/refraction shader.
                    val offset = source.origin - origin
                    val magnification = 1.025f
                    withTransform({ scale(magnification, magnification, pivot = center) }) {
                        translate(offset.x, offset.y + 1.5.dp.toPx()) { drawLayer(source.layer) }
                    }
                }
            })
        }
        Box(Modifier.matchParentSize().background(if (hardwareBlur && source != null) Color.Black.copy(alpha = 0.58f) else Color(0xEE181818)))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
            Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.025f), Color.Black.copy(alpha = 0.10f)))))
        Box(Modifier.matchParentSize().border(1.dp, Brush.verticalGradient(listOf(
            Color.White.copy(alpha = 0.46f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.22f))), shape))
        content()
    }
}
