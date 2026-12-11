package com.metrolist.shared.ui.apple

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Scoped to artist content (including host-supplied continuation/swipe content), never menus or other screens.
private val ArtistNeutralScheme = darkColorScheme(
    primary = Color.White, onPrimary = Color.Black,
    primaryContainer = Color(0xFF242424), onPrimaryContainer = Color.White,
    inversePrimary = Color(0xFF444444),
    secondary = Color(0xFFCCCCCC), onSecondary = Color.Black,
    secondaryContainer = Color(0xFF242424), onSecondaryContainer = Color.White,
    tertiary = Color(0xFFBBBBBB), onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF242424), onTertiaryContainer = Color.White,
    background = Color.Black, onBackground = Color.White,
    surface = Color.Black, onSurface = Color.White,
    surfaceVariant = Color(0xFF181818), onSurfaceVariant = Color(0xFFBBBBBB),
    surfaceTint = Color.White,
    inverseSurface = Color(0xFFDDDDDD), inverseOnSurface = Color.Black,
    outline = Color(0xFF555555), outlineVariant = Color(0xFF333333),
    error = Color.White, onError = Color.Black,
    errorContainer = Color(0xFF242424), onErrorContainer = Color.White,
    surfaceBright = Color(0xFF333333), surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF101010),
    surfaceContainer = Color(0xFF181818), surfaceContainerHigh = Color(0xFF242424),
    surfaceContainerHighest = Color(0xFF303030),
)

@Composable
internal fun AppleArtistNeutralTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = ArtistNeutralScheme, content = content)
