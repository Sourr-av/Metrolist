package com.metrolist.shared.ui.apple

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import kotlin.time.TimeSource
import kotlin.time.Duration.Companion.seconds

private class AppleGlassCaptureClock {
    var lastFrame = TimeSource.Monotonic.markNow() - 1.seconds
    var capturePending = false
}

internal data class AppleGlassContrastSample(val bounds: Rect, val width: Int, val height: Int, val luminance: List<Int>)
internal val LocalAppleGlassForeground = staticCompositionLocalOf<Color?> { null }

/** WCAG's crossover for whichever of pure black/white has the greater contrast. */
internal fun appleGlassForegroundForLuminance(luminance: Float): Color =
    if (luminance > 0.17912878f) Color.Black else Color.White

/**
 * A throttled 64px scene thumbnail, not a full-screen readback. Captures background sources
 * only: glass foreground is never fed back into its own sample. No pixels leave memory.
 * Placed inside Liquid's source recorder so the small capture cannot resize/re-enter it.
 */
internal fun Modifier.appleGlassContrastSource(source: AppleGlassBackdrop): Modifier = composed {
    val layer = rememberGraphicsLayer()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val key = remember(source) { Any() }
    val frames = remember(source) { Channel<Rect>(Channel.CONFLATED) }
    var bounds by remember { mutableStateOf<Rect?>(null) }
    val clock = remember { AppleGlassCaptureClock() }
    var sampleTick by remember { mutableIntStateOf(0) }
    DisposableEffect(source, key) {
        onDispose { frames.close(); source.contrastSamples.remove(key) }
    }
    LaunchedEffect(source, key, lifecycle) {
        // Child RenderNodes can move without redrawing their source modifier. Refresh only
        // while a visible consumer overlaps this source, so scrolling cannot leave stale ink.
        launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    delay(250)
                    val rect = bounds
                    if (rect != null && source.contrastConsumers.values.any { it.overlaps(rect) }) sampleTick++
                }
            }
        }
        for (rect in frames) {
            try {
                val pixels = layer.toImageBitmap().toPixelMap()
                val luminance = List(pixels.width * pixels.height) { index ->
                    val background = pixels[index % pixels.width, index / pixels.width].compositeOver(Color.Black)
                    (Color.Black.copy(alpha = 0.12f).compositeOver(background).luminance() * 255).toInt()
                }
                val sample = AppleGlassContrastSample(rect, pixels.width, pixels.height, luminance)
                if (source.contrastSamples[key] != sample) source.contrastSamples[key] = sample
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Protected video/unavailable render targets retain a safe white fallback.
                source.contrastSamples.remove(key)
            } finally {
                clock.capturePending = false
            }
        }
    }
    onGloballyPositioned { bounds = it.boundsInWindow() }.drawWithContent {
        @Suppress("UNUSED_VARIABLE") val refresh = sampleTick // Invalidate draw, not composition.
        drawContent()
        val rect = bounds
        if (rect != null && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) &&
            source.contrastConsumers.values.any { it.overlaps(rect) } && size.width > 0f && size.height > 0f &&
            !clock.capturePending && clock.lastFrame.elapsedNow().inWholeMilliseconds >= 200) {
            clock.lastFrame = TimeSource.Monotonic.markNow()
            val scaleX = 64f / size.width
            val scaleY = 64f / size.height
            layer.record(size = IntSize(64, 64)) {
                scale(scaleX, scaleY, Offset.Zero) {
                    this@drawWithContent.drawContent()
                }
            }
            clock.capturePending = true
            if (frames.trySend(rect).isFailure) clock.capturePending = false
        }
    }
}

@Composable
internal fun appleGlassForeground(source: AppleGlassBackdrop?, rect: Rect?): Color {
    val liveBackdrop = splitBackdropBlurPath.contains("RenderEffect") || splitBackdropBlurPath.startsWith("skia")
    if (!liveBackdrop) return Color.White // Opaque dark fallback material, not the source beneath it.
    val consumerKey = remember(source) { Any() }
    DisposableEffect(source, consumerKey) {
        onDispose { source?.contrastConsumers?.remove(consumerKey) }
    }
    SideEffect {
        if (rect != null && rect.width > 0f && rect.height > 0f) source?.contrastConsumers?.set(consumerKey, rect)
        else source?.contrastConsumers?.remove(consumerKey)
    }
    val sample = if (rect == null) null else source?.contrastSamples?.values
        ?.filter { it.bounds.contains(rect.center) }
        ?.minByOrNull { it.bounds.width * it.bounds.height }
    if (rect == null || sample == null || sample.bounds.width <= 0f || sample.bounds.height <= 0f) return Color.White
    // Sample this control's footprint, not the artwork's overall average colour.
    var luminance = 0f
    for (dy in 1..3) for (dx in 1..3) {
        val x = ((rect.left + rect.width * dx / 4f - sample.bounds.left) / sample.bounds.width * sample.width)
            .toInt().coerceIn(0, sample.width - 1)
        val y = ((rect.top + rect.height * dy / 4f - sample.bounds.top) / sample.bounds.height * sample.height)
            .toInt().coerceIn(0, sample.height - 1)
        luminance += sample.luminance[y * sample.width + x] / 255f
    }
    return appleGlassForegroundForLuminance(luminance / 9f)
}

@Composable
internal fun rememberAppleGlassForeground(source: AppleGlassBackdrop?): Pair<Color, Modifier> {
    var bounds by remember(source) { mutableStateOf<Rect?>(null) }
    return appleGlassForeground(source, bounds) to Modifier.onGloballyPositioned { bounds = it.boundsInWindow() }
}

@Composable
internal fun AppleGlassForeground(source: AppleGlassBackdrop?, modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit) {
    val (foreground, observer) = rememberAppleGlassForeground(source)
    Box(modifier.then(observer)) {
        CompositionLocalProvider(LocalAppleGlassForeground provides foreground, LocalContentColor provides foreground) { content() }
    }
}
