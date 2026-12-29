package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_download
import com.metrolist.shared.generated.resources.add_songs
import com.metrolist.shared.generated.resources.add_to_library
import com.metrolist.shared.generated.resources.filter_downloaded
import com.metrolist.shared.generated.resources.go_back
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.remove_from_library
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.navigationPopupSource
import com.metrolist.shared.utils.isDesktop
import org.jetbrains.compose.resources.stringResource

internal val AppleCollectionNavigationPadding = 12.dp
internal val AppleCollectionNavigationButtonSize = 40.dp

// Scoped to opted-in collection screens: never changes the player, menus or legacy rows globally.
internal val LocalModernCollectionBackground = staticCompositionLocalOf<Color?> { null }
private val LocalModernCollectionShare = staticCompositionLocalOf<(() -> Unit)?> { null }
private val LocalModernCollectionSearch = staticCompositionLocalOf { false }
internal val LocalModernAlbumArtists = staticCompositionLocalOf<Set<String>?> { null }
internal val LocalModernCollectionSelection = staticCompositionLocalOf { false }
internal val LocalModernTrackNumber = staticCompositionLocalOf<Int?> { null }

@Composable
fun modernCollectionLayoutEnabled(): Boolean = Settings.shared.modernLayout && !isDesktop && !LocalIsTv.current

@Composable
internal fun AppleCollectionLayout(
    enabled: Boolean,
    artworkUrl: String?,
    searchOpen: Boolean = false,
    albumArtists: Set<String>? = null,
    selectionActive: Boolean = false,
    albumPresentation: Boolean = false,
    onShare: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        content()
        return
    }
    val tint = rememberAppleArtworkTint(artworkUrl)
    val background = if (albumPresentation) appleAlbumBackgroundColor(tint) else appleBackgroundColor(tint)
    AppleButtonGlassScope {
        AppleStyleTheme {
            CompositionLocalProvider(
                LocalModernCollectionBackground provides background,
                LocalModernCollectionSearch provides searchOpen,
                LocalModernAlbumArtists provides albumArtists,
                LocalModernCollectionSelection provides selectionActive,
                LocalModernCollectionShare provides onShare,
            ) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.matchParentSize().background(background))
                    content()
                }
            }
        }
    }
}

// Preserve more album colour without changing the shared white-text/player palette.
private fun appleAlbumBackgroundColor(tint: Color): Color {
    var background = lerp(tint.copy(alpha = 1f), Color.Black, 0.4f)
    repeat(12) {
        if (background.luminance() <= 0.04f) return background
        background = lerp(background, Color.Black, 0.1f)
    }
    return background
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
            // Capture the composited viewport once for navigation glass. Scrolling cover
            // layers must not be independent navigation sources after they leave the screen.
            Box(Modifier.fillMaxSize().then(searchPadding).clipToBounds().appleButtonGlassSource()
                .background(LocalModernCollectionBackground.current ?: Color.Black)) {
                // Playback buttons in the captured content sample a different state.
                AppleButtonGlassScope { content() }
            }
            // Hosts with an external selection toolbar pass no back callback while selecting.
            if (onBackClick != null) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(AppleCollectionNavigationPadding),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppleRoundButton(AppleIcons.ChevronBack, stringResource(Res.string.go_back), onBackClick,
                        modifier = Modifier.size(AppleCollectionNavigationButtonSize))
                    if (onMoreOptions != null) {
                        val share = LocalModernCollectionShare.current
                        if (share == null) {
                            AppleRoundButton(AppleIcons.More, stringResource(Res.string.more_options), onMoreOptions,
                                modifier = Modifier.size(AppleCollectionNavigationButtonSize).navigationPopupSource())
                        } else {
                            Row(Modifier.appleGlass(AppleContinuousPillShape, AppleStyleGlass.ArtworkFill)) {
                                AppleIconButton(AppleIcons.Share, stringResource(Res.string.share), share, size = AppleCollectionNavigationButtonSize, glyphSize = 20.dp)
                                AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options), onMoreOptions,
                                    modifier = Modifier.navigationPopupSource(), size = AppleCollectionNavigationButtonSize, glyphSize = 20.dp)
                            }
                        }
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
    shuffleLabel: String,
    showPlayback: Boolean,
    isFavorite: Boolean,
    onFavorite: (() -> Unit)?,
    onDownload: (() -> Unit)? = null,
    isDownloaded: Boolean = false,
    playLabel: String? = null,
    onAddSong: (() -> Unit)? = null,
    isPlaying: Boolean = false,
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val playInteractions = remember { MutableInteractionSource() }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showPlayback) {
                AppleRoundButton(AppleIcons.Shuffle, shuffleLabel, onShuffle)
                Row(
                    Modifier.width(132.dp).height(40.dp).applePressResponse(playInteractions).background(AppleStyleColors.Text, AppleContinuousPillShape)
                        .clickable(interactionSource = playInteractions, indication = null,
                            role = Role.Button, onClick = onPlayAll),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (isPlaying) AppleIcons.Pause else AppleIcons.Play, null, Modifier.size(16.dp), tint = Color.Black)
                    Spacer(Modifier.size(6.dp))
                    Text(playLabel ?: stringResource(Res.string.play), style = AppleStyleTypography.button, color = Color.Black, maxLines = 1)
                }
            }
            if (onDownload != null) {
                AppleRoundButton(
                    if (isDownloaded) AppleIcons.Checkmark else MetrolistIcons.Outlined.Download,
                    stringResource(if (isDownloaded) Res.string.filter_downloaded else Res.string.action_download),
                    onDownload, selected = isDownloaded,
                )
            } else if (onFavorite != null) {
                AppleRoundButton(
                    if (isFavorite) AppleIcons.Checkmark else AppleIcons.Plus,
                    stringResource(if (isFavorite) Res.string.remove_from_library else Res.string.add_to_library),
                    onFavorite, selected = isFavorite,
                )
            }
        }
        if (onAddSong != null) {
            val addInteractions = remember { MutableInteractionSource() }
            Row(Modifier.height(48.dp).applePressResponse(addInteractions, clipContent = false).appleGlass(AppleContinuousPillShape)
                .clickable(interactionSource = addInteractions, indication = null, role = Role.Button, onClick = onAddSong)
                .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(AppleIcons.Plus, null, Modifier.size(18.dp), tint = Color.White)
                Text(stringResource(Res.string.add_songs), style = AppleStyleTypography.button, color = Color.White)
            }
        }
    }
}
