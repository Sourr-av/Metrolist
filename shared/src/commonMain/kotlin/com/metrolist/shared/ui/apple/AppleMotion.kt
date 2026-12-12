package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer

/** Modern-only spatial springs. Opacity/color remain critically damped, never flashing. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal object AppleMotion : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.78f, stiffness = 380f)
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.72f, stiffness = 650f)
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.82f, stiffness = 260f)
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 650f)
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 1000f)
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 400f)
}

/** Deform the material and its foreground together; interaction/semantics remain on the button. */
@Composable
fun Modifier.applePressResponse(source: MutableInteractionSource, enabled: Boolean = true): Modifier {
    val pressed by source.collectIsPressedAsState()
    val pressure = remember { Animatable(0f) }
    var wasDown by remember { mutableStateOf(false) }
    LaunchedEffect(pressed, enabled) {
        val down = pressed && enabled
        val release = wasDown && !down
        wasDown = down
        // A short tap must still produce a visible, continuous spring impulse.
        pressure.animateTo(if (down) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f),
            initialVelocity = if (release && enabled && pressure.value < 0.5f) 24f else pressure.velocity)
    }
    return graphicsLayer {
        scaleX = 1f + pressure.value * 0.045f
        scaleY = 1f - pressure.value * 0.075f
    }.clip(CircleShape).drawWithContent {
        drawContent()
        if (pressure.value > 0f) {
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.07f * pressure.value.coerceIn(0f, 1f)), Color.Transparent)))
        }
    }
}
