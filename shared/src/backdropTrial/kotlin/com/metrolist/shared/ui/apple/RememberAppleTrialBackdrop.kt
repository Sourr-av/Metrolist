/*
 * Button lens and directional stretch adapted from Kyant0's Backdrop 2.0.2 catalog LiquidButton.
 * Copyright 2025 Kyant. Licensed under the Apache License, Version 2.0.
 * See androidApp/src/backdropTrial/assets/licenses/backdrop-catalog for license and attribution.
 */
package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.isRuntimeShaderSupported
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

@Composable
internal fun rememberAppleTrialBackdrop(): AppleTrialBackdrop? {
    // Keep older Android versions and non-trial hosts on the existing Liquid/fallback path.
    if (!AppleBackdropTrial.enabled || !isRuntimeShaderSupported()) return null
    val backdrop = rememberLayerBackdrop()
    return remember(backdrop) { KyantTrialBackdrop(backdrop) }
}

private class KyantTrialBackdrop(private val backdrop: LayerBackdrop) : AppleTrialBackdrop {
    override fun capture(modifier: Modifier): Modifier = modifier.layerBackdrop(backdrop)

    override fun effect(modifier: Modifier, shape: () -> Shape): Modifier = modifier.drawBackdrop(
        backdrop = backdrop,
        shape = { appleLiquidLensShape(shape()) },
        effects = {
            vibrancy()
            blur(2.dp.toPx())
            lens(12.dp.toPx(), 24.dp.toPx())
        },
        shadow = null,
        onDrawSurface = { drawRect(Color.Black.copy(alpha = 0.12f)) },
    )

    @Composable
    override fun pressResponse(source: MutableInteractionSource, enabled: Boolean): Modifier {
        val pressure = remember(source) { Animatable(0f) }
        var position by remember(source) { mutableStateOf(Offset.Unspecified) }
        var origin by remember(source) { mutableStateOf(Offset.Unspecified) }
        LaunchedEffect(source, enabled) {
            pressure.snapTo(0f)
            position = Offset.Unspecified
            origin = Offset.Unspecified
            if (!enabled) return@LaunchedEffect
            val presses = mutableSetOf<PressInteraction.Press>()
            var animation: Job? = null
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        presses.add(interaction)
                        origin = interaction.pressPosition
                        position = interaction.pressPosition
                    }
                    is PressInteraction.Release -> presses.remove(interaction.press)
                    is PressInteraction.Cancel -> presses.remove(interaction.press)
                    else -> return@collect
                }
                // Preserve visible feedback even when down/up occur in the same frame.
                val velocity = if (interaction is PressInteraction.Release && presses.isEmpty() && pressure.value < 0.6f) {
                    maxOf(12f, pressure.velocity)
                } else pressure.velocity
                animation?.cancel()
                animation = launch {
                    pressure.animateTo(if (presses.isEmpty()) 0f else 1f,
                        spring(dampingRatio = 0.5f, stiffness = 300f), initialVelocity = velocity)
                }
            }
        }
        return Modifier
            .graphicsLayer {
                if (size.minDimension <= 0f) return@graphicsLayer
                val progress = if (enabled) pressure.value.coerceIn(0f, 1.25f) else 0f
                val drag = if (position.isSpecified && origin.isSpecified) position - origin else Offset.Zero
                val scale = 1f + 4.dp.toPx() / size.height * progress
                val maxOffset = size.minDimension
                translationX = maxOffset * tanh(0.05f * drag.x / maxOffset) * progress
                translationY = maxOffset * tanh(0.05f * drag.y / maxOffset) * progress
                val angle = atan2(drag.y, drag.x)
                val dragScale = 4.dp.toPx() / size.height * progress
                scaleX = scale + dragScale * abs(cos(angle) * drag.x / size.maxDimension).coerceAtMost(1f)
                scaleY = scale + dragScale * abs(sin(angle) * drag.y / size.maxDimension).coerceAtMost(1f)
                shape = CircleShape
                clip = true
            }
            .drawWithContent {
                drawContent()
                val progress = if (enabled) pressure.value.coerceIn(0f, 1f) else 0f
                if (progress > 0f && size.minDimension > 0f) {
                    drawRect(Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.18f * progress), Color.Transparent),
                        center = if (position.isSpecified) position else center,
                        radius = size.maxDimension,
                    ))
                }
            }
            .pointerInput(source, enabled) {
                if (!enabled) return@pointerInput
                // Observe motion only. combinedClickable still owns slop, cancellation, long press and semantics.
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.firstOrNull { it.pressed }?.let { position = it.position }
                    }
                }
            }
    }
}
