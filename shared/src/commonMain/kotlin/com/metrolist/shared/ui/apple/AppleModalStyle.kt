package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ModalShape = RoundedCornerShape(32.dp)
private val ModalColors = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.White,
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
    Box(modifier.shadow(18.dp, ModalShape).clip(ModalShape).background(Brush.verticalGradient(listOf(
        Color(0xFA28282A), Color(0xFC1A1A1C),
    ))).border(1.dp, Color.White.copy(alpha = 0.28f), ModalShape)) {
        CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
    }
}

@Composable
internal fun AppleAlertContent(
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)?,
    icon: (@Composable () -> Unit)?,
    title: (@Composable () -> Unit)?,
    text: (@Composable () -> Unit)?,
) {
    AppleModalSurface(Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(max = 640.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start) {
            if (icon != null) Box(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) { icon() }
            if (title != null) Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(top = 6.dp)) {
                ProvideTextStyle(MaterialTheme.typography.titleMedium, title)
            }
            if (text != null) {
                Box(Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 8.dp)) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium, text)
                    }
                }
            }
            val largeText = LocalDensity.current.fontScale >= 1.4f
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                if (largeText || maxWidth < 260.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppleModalAction(primary = true, modifier = Modifier.fillMaxWidth(), content = confirmButton)
                        if (dismissButton != null) AppleModalAction(primary = false,
                            modifier = Modifier.fillMaxWidth(), content = dismissButton)
                    }
                } else {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (dismissButton != null) AppleModalAction(primary = false,
                            modifier = Modifier.weight(1f).fillMaxHeight(), content = dismissButton)
                        AppleModalAction(primary = true, modifier = Modifier.weight(1f).fillMaxHeight(), content = confirmButton)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleModalAction(primary: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    val fill = if (primary) MaterialTheme.colorScheme.primary else Color(0xFF363638)
    // Propagate the full pill bounds through caller-owned action slots, including disabled buttons.
    MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = Color.White, onPrimary = Color.Black,
        secondaryContainer = Color.Transparent, onSecondaryContainer = Color.White)) {
        Box(modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(50)).background(fill),
            propagateMinConstraints = true, contentAlignment = Alignment.Center) { content() }
    }
}
