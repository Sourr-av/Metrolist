package com.metrolist.shared.ui.apple

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button as MaterialButton
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.TextButton as MaterialTextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

/** Keep Material accessibility/keyboard/click behavior; animate the entire modern button. */
@Composable
fun ApplePressIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable () -> Unit) {
    val source = remember { MutableInteractionSource() }
    MaterialIconButton(onClick = onClick, modifier = modifier.applePressResponse(source, enabled),
        enabled = enabled, interactionSource = source, content = content)
}

@Composable
internal fun ApplePressTextButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(), content: @Composable RowScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    MaterialTextButton(onClick = onClick, modifier = modifier.applePressResponse(source, enabled),
        enabled = enabled, interactionSource = source, colors = colors, content = content)
}

@Composable
internal fun ApplePressButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape = CircleShape, content: @Composable RowScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    MaterialButton(onClick = onClick, modifier = modifier.applePressResponse(source, enabled),
        enabled = enabled, interactionSource = source, shape = shape, content = content)
}
