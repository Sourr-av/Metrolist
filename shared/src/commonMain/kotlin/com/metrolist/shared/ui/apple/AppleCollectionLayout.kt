package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.add_to_library
import com.metrolist.shared.generated.resources.go_back
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.remove_from_library
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.navigation.navigationPopupSource
import com.metrolist.shared.ui.theme.rememberArtworkSeedColor
import com.metrolist.shared.utils.isDesktop
import org.jetbrains.compose.resources.stringResource

// Scoped to opted-in collection screens: never changes the player, menus or legacy rows globally.
internal val LocalModernCollectionBackground = staticCompositionLocalOf<Color?> { null }
private val LocalModernCollectionSearch = staticCompositionLocalOf { false }
internal val LocalModernTrackNumber = staticCompositionLocalOf<Int?> { null }

@Composable
fun modernCollectionLayoutEnabled(): Boolean = Settings.shared.modernLayout && !isDesktop && !LocalIsTv.current

@Composable
internal fun AppleCollectionLayout(
    enabled: Boolean,
    artworkUrl: String?,
    searchOpen: Boolean = false,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        content()
        return
    }
    val tint = rememberArtworkSeedColor(artworkUrl) ?: Color(0xFF34343C)
    val background = appleBackgroundColor(tint)
    val accent = lerp(tint, Color.White, 0.65f)
    AppleStyleTheme {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme.copy(
                background = background,
                surface = background,
                onBackground = Color.White,
                onSurface = Color.White,
                onSurfaceVariant = Color.White.copy(alpha = 0.62f),
                primary = accent,
                onPrimary = background,
                primaryContainer = Color.White.copy(alpha = 0.16f),
                onPrimaryContainer = Color.White,
                surfaceContainer = Color.Transparent,
                surfaceContainerHigh = background,
                secondaryContainer = background,
                onSecondaryContainer = Color.White,
                outlineVariant = Color.White.copy(alpha = 0.12f),
            ),
        ) {
            CompositionLocalProvider(
                LocalModernCollectionBackground provides background,
                LocalModernCollectionSearch provides searchOpen,
            ) {
                Box(Modifier.fillMaxSize().background(background)) { content() }
            }
        }
    }
}

@Composable
internal fun AppleCollectionNavigation(
    onBackClick: (() -> Unit)?,
    onMoreOptions: (() -> Unit)?,
    selectionControls: (@Composable () -> Unit)?,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        if (selectionControls != null) {
            Column(Modifier.fillMaxSize()) {
                selectionControls()
                Box(Modifier.weight(1f)) { content() }
            }
        } else {
            val searchPadding = if (LocalModernCollectionSearch.current) Modifier.statusBarsPadding().padding(top = 72.dp) else Modifier
            Box(Modifier.fillMaxSize().then(searchPadding)) { content() }
            // Hosts with an external selection toolbar pass no back callback while selecting.
            if (onBackClick != null) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppleRoundButton(AppleIcons.ChevronBack, stringResource(Res.string.go_back), onBackClick)
                    if (onMoreOptions != null) {
                        AppleRoundButton(
                            AppleIcons.More,
                            stringResource(Res.string.more_options),
                            onMoreOptions,
                            modifier = Modifier.navigationPopupSource(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppleCollectionActions(
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    playLabel: String,
    shuffleLabel: String,
    showPlayback: Boolean,
    isFavorite: Boolean,
    onFavorite: (() -> Unit)?,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showPlayback) {
            // Screenshot 3 (right): Shuffle, Play, then the library control.
            listOf(
                Triple(AppleIcons.Shuffle, shuffleLabel, onShuffle),
                Triple(AppleIcons.Play, playLabel, onPlayAll),
            ).forEach { (icon, label, action) ->
                Button(
                    onClick = action,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (icon == AppleIcons.Play) Color.White else Color.White.copy(alpha = 0.12f),
                        contentColor = if (icon == AppleIcons.Play) Color.Black else Color.White,
                    ),
                ) {
                    Icon(icon, null, Modifier.size(20.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(label, style = AppleStyleTypography.button, maxLines = 1)
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (onFavorite != null) {
            AppleRoundButton(
                if (isFavorite) AppleIcons.Checkmark else AppleIcons.Plus,
                stringResource(if (isFavorite) Res.string.remove_from_library else Res.string.add_to_library),
                onFavorite,
                selected = isFavorite,
            )
        }
    }
}
