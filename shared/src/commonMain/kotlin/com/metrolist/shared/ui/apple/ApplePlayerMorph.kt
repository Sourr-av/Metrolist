package com.metrolist.shared.ui.apple

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned

/** All endpoints use the sheet's local coordinates, before its translation/stretch. */
internal enum class PlayerMorphPart { Artwork, Title, Artist, Play }

internal class PlayerMorphEndpoint {
    var mini by mutableStateOf<Rect?>(null)
    var full by mutableStateOf<Rect?>(null)
    var layer: GraphicsLayer? = null
    var recorded = false
    var fullReady by mutableStateOf(true)
    var miniLayer: GraphicsLayer? = null
    var miniRecorded = false
}

internal class ApplePlayerMorphState(val progress: () -> Float) {
    var coordinates: LayoutCoordinates? = null
    val endpoints = PlayerMorphPart.entries.associateWith { PlayerMorphEndpoint() }
    var backdrop by mutableStateOf<AppleGlassBackdrop?>(null)
    val moving by derivedStateOf(structuralEqualityPolicy()) { progress() > 0f && progress() < 1f }

    // Only secondary chrome/background fades. The shared foreground stays opaque.
    val chromeAlpha: Float get() {
        val p = ((progress() - 0.22f) / 0.78f).coerceIn(0f, 1f)
        return p * p * (3f - 2f * p)
    }

    fun drawSharedElements(scope: ContentDrawScope) = with(scope) {
        if (!moving) return@with
        val p = progress().coerceIn(0f, 1f)
        endpoints.forEach { (part, endpoint) ->
            val start = endpoint.mini ?: return@forEach
            val end = endpoint.full ?: return@forEach
            // Opening can precede the destination's first draw/decode. Keep drawing
            // the live source leaf on the same path instead of losing it for a frame.
            val layer = endpoint.layer?.takeIf { endpoint.recorded && endpoint.fullReady }
                ?: endpoint.miniLayer?.takeIf { endpoint.miniRecorded }
                ?: return@forEach
            if (end.width <= 0f || end.height <= 0f) return@forEach
            val rect = lerp(start, end, p)
            // Text changes font size uniformly, rather than stretching its glyph widths.
            val text = part == PlayerMorphPart.Title || part == PlayerMorphPart.Artist
            val sy = rect.height / layer.size.height.coerceAtLeast(1)
            val sx = if (text) sy else rect.width / layer.size.width.coerceAtLeast(1)
            clipRect(rect.left, rect.top, rect.right, rect.bottom) {
                withTransform({ translate(rect.left, rect.top); scale(sx, sy, Offset.Zero) }) {
                    drawLayer(layer)
                }
            }
        }
    }
}

internal val LocalApplePlayerMorph = staticCompositionLocalOf<ApplePlayerMorphState?> { null }

/** Retain live source/destination leaves, without bitmap readback or a second motion clock. */
@Composable
internal fun Modifier.playerMorphElement(part: PlayerMorphPart, expanded: Boolean, ready: Boolean = true): Modifier {
    val morph = LocalApplePlayerMorph.current ?: return this
    val endpoint = morph.endpoints.getValue(part)
    val layer = rememberGraphicsLayer()
    DisposableEffect(morph, part, expanded, layer) {
        if (expanded) { endpoint.layer = layer; endpoint.recorded = false }
        else { endpoint.miniLayer = layer; endpoint.miniRecorded = false }
        onDispose {
            if (expanded && endpoint.layer === layer) {
                endpoint.layer = null
                endpoint.full = null
                endpoint.recorded = false
                endpoint.fullReady = false
            } else if (!expanded && endpoint.miniLayer === layer) {
                endpoint.mini = null
                endpoint.miniLayer = null
                endpoint.miniRecorded = false
            }
        }
    }
    SideEffect { if (expanded && endpoint.layer === layer) endpoint.fullReady = ready }
    val positioned = onGloballyPositioned { child ->
        val parent = morph.coordinates
        if (parent != null && parent.isAttached && child.isAttached) {
            val rect = Rect(parent.localPositionOf(child, Offset.Zero),
                parent.localPositionOf(child, Offset(child.size.width.toFloat(), child.size.height.toFloat())))
            if (expanded && endpoint.layer === layer) endpoint.full = rect
            else if (!expanded && endpoint.miniLayer === layer) endpoint.mini = rect
        }
    }
    return positioned.drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        if (expanded && endpoint.layer === layer) endpoint.recorded = true
        else if (!expanded && endpoint.miniLayer === layer) endpoint.miniRecorded = true
        if (!expanded || !morph.moving || endpoint.mini == null) drawLayer(layer)
    }
}

/** Fade a retained render layer, not a newly recorded full-player subtree on every frame. */
@Composable
internal fun Modifier.playerMorphChrome(state: ApplePlayerMorphState? = LocalApplePlayerMorph.current): Modifier {
    val morph = state ?: return this
    return graphicsLayer { alpha = morph.chromeAlpha }
}
