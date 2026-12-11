package com.metrolist.shared.ui.apple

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
