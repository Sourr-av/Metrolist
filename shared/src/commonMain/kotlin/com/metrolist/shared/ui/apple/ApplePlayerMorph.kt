package com.metrolist.shared.ui.apple

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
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
}

internal class ApplePlayerMorphState(val progress: () -> Float) {
    var coordinates: LayoutCoordinates? = null
    val endpoints = PlayerMorphPart.entries.associateWith { PlayerMorphEndpoint() }
    var backdrop by mutableStateOf<AppleGlassBackdrop?>(null)
    val moving get() = progress() > 0f && progress() < 1f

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
            val layer = endpoint.layer ?: return@forEach
            if (!endpoint.recorded || end.width <= 0f || end.height <= 0f) return@forEach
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

/** Record the actual full-player leaf, then draw it once in the sheet overlay during a drag. */
@Composable
internal fun Modifier.playerMorphElement(part: PlayerMorphPart, expanded: Boolean): Modifier {
    val morph = LocalApplePlayerMorph.current ?: return this
    val endpoint = morph.endpoints.getValue(part)
    val layer = if (expanded) rememberGraphicsLayer() else null
    DisposableEffect(morph, part, expanded, layer) {
        if (expanded) { endpoint.layer = layer; endpoint.recorded = false }
        onDispose {
            if (expanded && endpoint.layer === layer) {
                endpoint.layer = null
                endpoint.full = null
                endpoint.recorded = false
            } else if (!expanded) endpoint.mini = null
        }
    }
    val positioned = onGloballyPositioned { child ->
        val parent = morph.coordinates
        if (parent != null && parent.isAttached && child.isAttached) {
            val rect = Rect(parent.localPositionOf(child, Offset.Zero),
                parent.localPositionOf(child, Offset(child.size.width.toFloat(), child.size.height.toFloat())))
            if (expanded) endpoint.full = rect else endpoint.mini = rect
        }
    }
    if (layer == null) return positioned
    return positioned.drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        endpoint.recorded = true
        // Recording does not retain a mini-player bitmap/title across track changes.
        if (!morph.moving || endpoint.mini == null) drawLayer(layer)
    }
}

/** Record before fading, so shared leaves are available even at the beginning of the morph. */
@Composable
internal fun Modifier.playerMorphChrome(state: ApplePlayerMorphState? = LocalApplePlayerMorph.current): Modifier {
    val morph = state ?: return this
    val layer = rememberGraphicsLayer()
    return drawWithContent {
        if (morph.progress() <= 0f) {
            // A collapse spring can briefly pass below the mini anchor.
        } else if (morph.moving) {
            layer.record { this@drawWithContent.drawContent() }
            layer.alpha = morph.chromeAlpha
            drawLayer(layer)
        } else drawContent()
    }
}
