package com.metrolist.shared.ui.apple

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    var miniCorner by mutableStateOf(0.dp)
    var fullCorner by mutableStateOf(0.dp)
}

internal class ApplePlayerMorphState(val progress: () -> Float) {
    private val artworkClip = Path()
    var coordinates: LayoutCoordinates? = null
    val endpoints = PlayerMorphPart.entries.associateWith { PlayerMorphEndpoint() }
    var backdrop by mutableStateOf<AppleGlassBackdrop?>(null)
    val moving by derivedStateOf(structuralEqualityPolicy()) { progress() > 0f && progress() < 1f }

    // Secondary chrome/background fades independently of the shared-leaf handoff.
    val chromeAlpha: Float get() {
        val p = ((progress() - 0.22f) / 0.78f).coerceIn(0f, 1f)
        return p * p * (3f - 2f * p)
    }

    fun drawSharedElements(scope: ContentDrawScope) = with(scope) {
        if (!moving) {
            endpoints.values.forEach { endpoint ->
                endpoint.miniLayer?.alpha = 1f
                endpoint.layer?.alpha = 1f
            }
            return@with
        }
        val p = progress().coerceIn(0f, 1f)
        endpoints.forEach { (part, endpoint) ->
            val start = endpoint.mini ?: return@forEach
            val end = endpoint.full ?: start
            val source = endpoint.miniLayer?.takeIf { endpoint.miniRecorded }
            val destination = endpoint.layer?.takeIf { endpoint.recorded && endpoint.fullReady }
            if (end.width <= 0f || end.height <= 0f) return@forEach
            val rect = lerp(start, end, p)
            val text = part == PlayerMorphPart.Title || part == PlayerMorphPart.Artist
            // At p=0 the overlay must be the actual mini leaf, not a scaled-down
            // destination with different clipping, typography or edge masks.
            fun drawLeaf(layer: GraphicsLayer?, alpha: Float) {
                if (layer == null) return
                layer.alpha = alpha
                if (alpha <= 0f) return
                val sy = rect.height / layer.size.height.coerceAtLeast(1)
                val sx = if (text) sy else rect.width / layer.size.width.coerceAtLeast(1)
                withTransform({ translate(rect.left, rect.top); scale(sx, sy, Offset.Zero) }) {
                    drawLayer(layer)
                }
            }
            val destinationAlpha = if (destination == null) 0f else if (source == null) 1f else p
            val drawLeaves = {
                drawLeaf(source, 1f - destinationAlpha)
                drawLeaf(destination, destinationAlpha)
            }
            if (part == PlayerMorphPart.Artwork) {
                // The recorded images are unclipped. Interpolate the visible radius
                // in sheet pixels, rather than magnifying the mini's baked-in corners.
                val corner = (endpoint.miniCorner.toPx() * (1f - p) + endpoint.fullCorner.toPx() * p)
                    .coerceIn(0f, rect.size.minDimension / 2f)
                artworkClip.reset()
                artworkClip.addRoundRect(RoundRect(rect, CornerRadius(corner)))
                clipPath(artworkClip) { drawLeaves() }
            } else {
                clipRect(rect.left, rect.top, rect.right, rect.bottom) { drawLeaves() }
            }
        }
    }
}

internal val LocalApplePlayerMorph = staticCompositionLocalOf<ApplePlayerMorphState?> { null }

/** Retain live source/destination leaves, without bitmap readback or a second motion clock. */
@Composable
internal fun Modifier.playerMorphElement(
    part: PlayerMorphPart,
    expanded: Boolean,
    ready: Boolean = true,
    cornerRadius: Dp = 0.dp,
): Modifier {
    val morph = LocalApplePlayerMorph.current
        ?: return if (cornerRadius > 0.dp) clip(RoundedCornerShape(cornerRadius)) else this
    val endpoint = morph.endpoints.getValue(part)
    val layer = rememberGraphicsLayer()
    val localClip = remember { Path() }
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
    SideEffect {
        if (expanded && endpoint.layer === layer) {
            endpoint.fullReady = ready
            endpoint.fullCorner = cornerRadius
        } else if (!expanded && endpoint.miniLayer === layer) {
            endpoint.miniCorner = cornerRadius
        }
    }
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
        if (!expanded || !morph.moving || endpoint.mini == null) {
            layer.alpha = 1f
            if (cornerRadius > 0.dp) {
                localClip.reset()
                localClip.addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(cornerRadius.toPx())))
                clipPath(localClip) { drawLayer(layer) }
            } else {
                drawLayer(layer)
            }
        }
    }
}

/** Fade a retained render layer, not a newly recorded full-player subtree on every frame. */
@Composable
internal fun Modifier.playerMorphChrome(state: ApplePlayerMorphState? = LocalApplePlayerMorph.current): Modifier {
    val morph = state ?: return this
    return graphicsLayer { alpha = morph.chromeAlpha }
}
