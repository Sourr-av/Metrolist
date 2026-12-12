package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
internal fun Modifier.applePressResponse(source: MutableInteractionSource, enabled: Boolean = true): Modifier {
    val pressed by source.collectIsPressedAsState()
    val pressure by animateFloatAsState(if (pressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 650f), label = "glassPressure")
    return graphicsLayer {
        scaleX = 1f + pressure * 0.035f
        scaleY = 1f - pressure * 0.055f
    }.clip(CircleShape).drawWithContent {
        drawContent()
        if (pressure > 0f) {
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.07f * pressure.coerceIn(0f, 1f)), Color.Transparent)))
        }
    }
}
