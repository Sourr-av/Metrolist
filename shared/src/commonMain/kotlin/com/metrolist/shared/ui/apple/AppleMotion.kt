package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Modern-only spatial springs. Opacity/color remain critically damped, never flashing. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal object AppleMotion : MotionScheme {
    // Response 0.50s: stiffness = (2π / response)² with unit mass. These are app
    // tuning values, not undocumented Apple Music constants.
    fun playerExpansionSpec(): FiniteAnimationSpec<Dp> =
        spring(dampingRatio = 0.86f, stiffness = 158f, visibilityThreshold = 0.1.dp)

    // Tap/Back starts at rest: do not cross the morph endpoints and re-enter the
    // shared-leaf handoff during a tiny rebound. Gesture settling keeps its own spring.
    fun playerAnchorSpec(): FiniteAnimationSpec<Dp> =
        spring(dampingRatio = 1f, stiffness = 380f, visibilityThreshold = 0.5.dp)

    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.78f, stiffness = 380f)
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.72f, stiffness = 650f)
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.82f, stiffness = 260f)
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 650f)
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 1000f)
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 400f)
}

/** Deform the material and its foreground together; interaction/semantics remain on the button. */
@Composable
fun Modifier.applePressResponse(
    source: MutableInteractionSource,
    enabled: Boolean = true,
    clipContent: Boolean = true,
): Modifier {
    val pressure = remember { Animatable(0f) }
    LaunchedEffect(source, enabled) {
        if (!enabled) {
            pressure.animateTo(0f)
            return@LaunchedEffect
        }
        val presses = mutableSetOf<PressInteraction.Press>()
        var animation: Job? = null
        // A Boolean pressed State can conflate a press/release in the same frame.
        // Collect the events themselves so quick circle taps always reach the spring.
        source.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> presses.add(interaction)
                is PressInteraction.Release -> presses.remove(interaction.press)
                is PressInteraction.Cancel -> presses.remove(interaction.press)
                else -> return@collect
            }
            val velocity = if (interaction is PressInteraction.Release && presses.isEmpty() && pressure.value < 0.6f) {
                maxOf(26f, pressure.velocity)
            } else pressure.velocity
            animation?.cancel()
            animation = launch {
                pressure.animateTo(if (presses.isEmpty()) 0f else 1f,
                    spring(dampingRatio = 0.48f, stiffness = 450f), initialVelocity = velocity)
            }
        }
    }
    return graphicsLayer {
        scaleX = 1f + pressure.value * 0.10f
        scaleY = 1f + pressure.value * 0.06f
    }.then(if (clipContent) Modifier.clip(CircleShape) else Modifier).drawWithContent {
        drawContent()
        if (pressure.value > 0f) {
            val sheen = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f * pressure.value.coerceIn(0f, 1f)), Color.Transparent))
            if (clipContent) drawRect(sheen) else drawCircle(sheen, radius = size.minDimension / 2f)
        }
    }
}
