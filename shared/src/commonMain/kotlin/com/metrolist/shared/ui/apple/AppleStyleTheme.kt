package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily

// Replace only this font family when the licensed Inter resources are available.
object AppleStyleTypography {
    val fontFamily: FontFamily = FontFamily.Default
}

internal val LocalModernLyrics = staticCompositionLocalOf { false }

@Composable
fun AppleStyleTheme(content: @Composable () -> Unit) {
    val typography = remember { Typography(fontFamily = AppleStyleTypography.fontFamily) }
    MaterialTheme(typography = typography, content = content)
}

// Shared by the artwork and its fade. Set PausedArtworkScale to 1f to disable shrinking.
internal object AppleStyleMotion {
    const val PausedArtworkScale = 0.9f
    val PausedArtworkCornerRadius = 28.dp
    val ArtworkSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
}

internal fun appleBackgroundColor(tint: Color): Color = lerp(tint.copy(alpha = 1f), Color.Black, 0.8f)
