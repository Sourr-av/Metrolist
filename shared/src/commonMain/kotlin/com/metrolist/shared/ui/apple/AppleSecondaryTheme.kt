package com.metrolist.shared.ui.apple

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Native controls keep their behaviour; modern secondary pages share neutral grouped surfaces. */
@Composable
fun AppleSecondaryTheme(enabled: Boolean = modernCollectionLayoutEnabled(), content: @Composable () -> Unit) {
    if (!enabled) {
        content()
        return
    }
    AppleStyleTheme {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = Color.White, onPrimary = Color.Black, primaryContainer = Color(0xFF303033), onPrimaryContainer = Color.White,
                secondary = Color.White, onSecondary = Color.Black, secondaryContainer = Color(0xFF242426), onSecondaryContainer = Color.White,
                tertiary = Color(0xFFBDBDC3), onTertiary = Color.Black, tertiaryContainer = Color(0xFF29292C), onTertiaryContainer = Color.White,
                background = Color.Black, onBackground = Color.White, surface = Color.Black, onSurface = Color.White,
                surfaceVariant = Color(0xFF242426), onSurfaceVariant = Color(0xFF99999F),
                surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF111113), surfaceContainer = Color(0xFF19191B),
                surfaceContainerHigh = Color(0xFF242426), surfaceContainerHighest = Color(0xFF303033),
                outline = Color(0xFF66666C), outlineVariant = Color(0xFF303033), error = Color(0xFFCCCCD0), onError = Color.Black,
                errorContainer = Color(0xFF303033), onErrorContainer = Color.White,
            ),
            shapes = Shapes(extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp),
                large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(30.dp)),
            content = { CompositionLocalProvider(LocalIndication provides AppleBouncyIndication, content = content) },
        )
    }
}
