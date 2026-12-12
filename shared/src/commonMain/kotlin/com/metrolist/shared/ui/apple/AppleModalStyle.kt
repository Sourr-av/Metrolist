@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.apple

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.shared.settings.GlassTuning
import com.metrolist.shared.ui.components.LocalGlassDialogAction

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
        val body = AppleOverlayTypography.Text
        val title = AppleOverlayTypography.Title
        val typography = MaterialTheme.typography.copy(
            displayLarge = title, displayMedium = title, displaySmall = title,
            headlineLarge = title, headlineMedium = title, headlineSmall = title,
            titleLarge = title, titleMedium = title, titleSmall = title,
            bodyLarge = body, bodyMedium = body, bodySmall = body,
            labelLarge = body, labelMedium = body, labelSmall = body,
            displayLargeEmphasized = title, displayMediumEmphasized = title, displaySmallEmphasized = title,
            headlineLargeEmphasized = title, headlineMediumEmphasized = title, headlineSmallEmphasized = title,
            titleLargeEmphasized = title, titleMediumEmphasized = title, titleSmallEmphasized = title,
            bodyLargeEmphasized = body, bodyMediumEmphasized = body, bodySmallEmphasized = body,
            labelLargeEmphasized = body, labelMediumEmphasized = body, labelSmallEmphasized = body,
        )
        MaterialTheme(colorScheme = ModalColors, typography = typography) {
            ProvideTextStyle(body, content)
        }
    }
}

/** Panel and action effects sample the page independently, never their own foreground or one another. */
@Composable
internal fun AppleModalSurface(modifier: Modifier = Modifier, glassTuning: GlassTuning? = null,
    content: @Composable () -> Unit) {
    val shape = glassTuning?.let { RoundedCornerShape(it.corner.coerceIn(0f, 60f).dp) } ?: ModalShape
    val surfaceModifier = if (popupGlassMorphSession() == null) modifier.shadow(12.dp, shape) else modifier
    AppleGlassSurface(surfaceModifier, shape = shape,
        material = AppleGlassMaterial.Panel, glassTuning = glassTuning, crossWindow = true) { content() }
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
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.Start) {
            if (icon != null) Box(Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) { icon() }
            if (title != null) Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(top = 2.dp)) {
                ProvideTextStyle(MaterialTheme.typography.titleMedium, title)
            }
            if (text != null) {
                Box(Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 4.dp)) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium, text)
                    }
                }
            }
            val largeText = LocalDensity.current.fontScale >= 1.4f
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                if (largeText || maxWidth < 260.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppleModalAction(primary = true, modifier = Modifier.fillMaxWidth(), content = confirmButton)
                        if (dismissButton != null) AppleModalAction(primary = false,
                            modifier = Modifier.fillMaxWidth(), content = dismissButton)
                    }
                } else {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
    // Caller-owned buttons remain the input targets; transparent containers expose the inset glass.
    MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = Color.White, onPrimary = Color.White,
        secondary = Color.Transparent, onSecondary = Color.White,
        secondaryContainer = Color.Transparent, onSecondaryContainer = Color.White)) {
        AppleGlassSurface(modifier.heightIn(min = 44.dp), shape = RoundedCornerShape(50), crossWindow = true,
            material = if (primary) AppleGlassMaterial.PrimaryInsetAction else AppleGlassMaterial.InsetAction,
            propagateMinConstraints = true) {
            Box(Modifier.fillMaxWidth(), propagateMinConstraints = true, contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalGlassDialogAction provides true) {
                    ProvideTextStyle(AppleOverlayTypography.Text, content)
                }
            }
        }
    }
}
