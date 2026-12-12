package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ModalShape = RoundedCornerShape(32.dp)
private val ModalColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    secondary = Color.White,
    onSecondary = Color.Black,
    surface = Color(0xFF202022),
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFBDBDC2),
    surfaceContainer = Color(0xFF303033),
    surfaceContainerLow = Color(0xFF242426),
    surfaceContainerHigh = Color(0xFF38383A),
    outline = Color(0xFF747478),
)

@Composable
internal fun AppleModalTheme(enabled: Boolean, content: @Composable () -> Unit) {
    if (!enabled) {
        content()
        return
    }
    AppleStyleTheme {
        MaterialTheme(colorScheme = ModalColors, content = content)
    }
}

/** Dialogs have a separate window: never sample a retained page layer in window-local coordinates. */
@Composable
internal fun AppleModalSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.clip(ModalShape).background(Brush.verticalGradient(listOf(
        Color(0xF53B3B3E), Color(0xFA202022),
    ))).border(0.5.dp, Color.White.copy(alpha = 0.22f), ModalShape)) {
        CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppleAlertContent(
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)?,
    icon: (@Composable () -> Unit)?,
    title: (@Composable () -> Unit)?,
    text: (@Composable () -> Unit)?,
) {
    AppleModalSurface(Modifier.widthIn(max = 400.dp).fillMaxWidth().heightIn(max = 640.dp)) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            icon?.invoke()
            if (title != null) ProvideTextStyle(MaterialTheme.typography.titleLarge, title)
            if (text != null) {
                Box(Modifier.weight(1f, fill = false).fillMaxWidth()) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium, text)
                    }
                }
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (dismissButton != null) AppleModalAction(dismissButton)
                AppleModalAction(confirmButton)
            }
        }
    }
}

@Composable
private fun AppleModalAction(content: @Composable () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.10f))) { content() }
}
