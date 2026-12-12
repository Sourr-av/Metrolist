package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Default feedback for modern clickables that do not supply their own glass interaction source. */
internal object AppleBouncyIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressureNode(interactionSource)
    override fun hashCode(): Int = 73821
    override fun equals(other: Any?): Boolean = other === this
}

private class PressureNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
    private val pressure = Animatable(0f)
    private var animation: Job? = null
    private var focused by mutableStateOf(false)
    private var hovered by mutableStateOf(false)

    override fun onAttach() {
        coroutineScope.launch {
            pressure.snapTo(0f)
            val presses = mutableSetOf<PressInteraction.Press>()
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> presses.add(interaction)
                    is PressInteraction.Release -> presses.remove(interaction.press)
                    is PressInteraction.Cancel -> presses.remove(interaction.press)
                    is FocusInteraction.Focus -> { focused = true; return@collect }
                    is FocusInteraction.Unfocus -> { focused = false; return@collect }
                    is HoverInteraction.Enter -> { hovered = true; return@collect }
                    is HoverInteraction.Exit -> { hovered = false; return@collect }
                    else -> return@collect
                }
                val velocity = if (interaction is PressInteraction.Release && presses.isEmpty() && pressure.value < 0.6f) {
                    maxOf(26f, pressure.velocity)
                } else pressure.velocity
                animation?.cancel()
                animation = launch {
                    pressure.animateTo(if (presses.isEmpty()) 0f else 1f,
                        spring(dampingRatio = 0.48f, stiffness = 450f),
                        initialVelocity = velocity)
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val p = pressure.value
        // Song/card long presses should enlarge the content without a white wash.
        // Retain non-touch affordances; dedicated glass controls own their own sheen.
        val glow = if (focused || hovered) 0.055f else 0f
        withTransform({ scale(1f + p * 0.10f, 1f + p * 0.06f, center) }) {
            this@draw.drawContent()
            if (glow > 0f) drawRect(Brush.verticalGradient(listOf(
                Color.White.copy(alpha = glow), Color.Transparent,
            )))
        }
    }
}
