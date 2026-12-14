@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.metrolist.shared.ui.apple

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.Screen
import org.jetbrains.compose.resources.stringResource

// Glyph sizing is independent of artwork size and the larger touch targets.
internal val AppleDockIconSize = 24.dp

fun modernNavigationDockHeight(density: Density): Dp = with(density) {
    maxOf(48.dp, 18.75.sp.toDp() + 16.25.sp.toDp() + 8.dp)
}

fun modernDockSideInset(density: Density): Dp = 12.dp + modernNavigationDockHeight(density) + 8.dp

internal fun modernDockLeftDestination(route: Screen?): Screen = when (route) {
    Screen.Home, is Screen.Album, is Screen.Artist -> Screen.Library
    else -> Screen.Home
}

/** Sibling of the morphing player sheet: side circles must not be clipped to the centre pill. */
@Composable
fun AppleNavigationDock(
    route: Screen?, hasMedia: Boolean, onNavigate: (Screen) -> Unit,
    onRecognize: () -> Unit, modifier: Modifier = Modifier, searchLayout: Boolean = false, enabled: Boolean = true,
) {
    val leftInteractions = remember { MutableInteractionSource() }
    val searchInteractions = remember { MutableInteractionSource() }
    val diameter = modernNavigationDockHeight(LocalDensity.current)
    val destination = modernDockLeftDestination(route)
    val recognizeLabel = stringResource(Res.string.recognize_music)
    AppleStyleTheme {
        if (searchLayout) {
            if (!hasMedia) AppleDockIdlePlayer(modifier.padding(horizontal = 12.dp))
            return@AppleStyleTheme
        }
        Row(modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppleGlassSurface(Modifier.size(diameter).appleDockPressResponse(leftInteractions, enabled = enabled)
                .combinedClickable(enabled = enabled, interactionSource = leftInteractions, indication = null, role = Role.Button, onClick = { onNavigate(destination) }), shape = CircleShape, backdropTrial = true) {
              Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(if (destination == Screen.Library) AppleChromeIcons.Library else AppleChromeIcons.Home,
                    stringResource(if (destination == Screen.Library) Res.string.filter_library else Res.string.home),
                    Modifier.size(AppleDockIconSize), tint = Color.White)
            }
              }
            if (hasMedia) Spacer(Modifier.weight(1f))
            else AppleDockIdlePlayer(Modifier.weight(1f).fillMaxHeight())
            AppleGlassSurface(Modifier.size(diameter).appleDockPressResponse(searchInteractions, enabled = enabled)
                .semantics { customActions = if (enabled) listOf(CustomAccessibilityAction(recognizeLabel) { onRecognize(); true }) else emptyList() }
                .combinedClickable(enabled = enabled, interactionSource = searchInteractions, indication = null, role = Role.Button, onClick = { onNavigate(Screen.Search) }, onLongClick = onRecognize),
                shape = CircleShape, backdropTrial = true) {
              Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(AppleChromeIcons.Search, stringResource(Res.string.search), Modifier.size(AppleDockIconSize), tint = Color.White)
              }
            }
        }
    }
}

@Composable
private fun AppleDockIdlePlayer(modifier: Modifier) {
    AppleGlassSurface(modifier.fillMaxWidth().fillMaxHeight(), backdropTrial = true) {
    Row(Modifier.fillMaxSize().padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(AppleChromeIcons.Music, null, Modifier.size(AppleDockIconSize), tint = AppleStyleColors.Secondary)
        Text(stringResource(Res.string.modern_dock_not_playing), style = AppleStyleTypography.miniTitle,
            color = Color.White, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f))
        Icon(AppleIcons.Play, null, Modifier.size(AppleDockIconSize), tint = AppleStyleColors.Muted)
    }
    }
}
