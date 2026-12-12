@file:OptIn(ExperimentalMaterial3Api::class)

package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.ui.components.LoadingScreen
import com.metrolist.shared.ui.components.RefreshIndicator
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.screens.StatisticsUiState
import com.metrolist.shared.ui.utils.DragScrollableColumn
import com.metrolist.shared.ui.utils.desktopArrowScroll
import com.metrolist.shared.utils.isPullToRefreshSupported
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource

/** The scroll scene is a source; the floating toolbar is a sibling, never its own glass source. */
@Composable
internal fun AppleReplayPage(
    state: StatisticsUiState,
    period: String,
    listState: LazyListState,
    bottomPadding: Dp,
    onBack: (() -> Unit)?,
    onWrapped: (() -> Unit)?,
    onShare: (() -> Unit)?,
    onShuffle: () -> Unit,
    onRefresh: (() -> Unit)?,
    filters: @Composable () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val scene = rememberAppleGlassBackdrop()
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val pullState = rememberPullToRefreshState()
    var refreshing by remember { mutableStateOf(false) }
    val loading by rememberUpdatedState(state.isLoading)
    LaunchedEffect(refreshing) {
        if (!refreshing) return@LaunchedEffect
        withTimeoutOrNull(1_500L) { snapshotFlow { loading }.first { it } }
        snapshotFlow { loading }.first { !it }
        refreshing = false
    }
    Box(Modifier.fillMaxSize().background(Color.Black).pullToRefresh(
        isRefreshing = refreshing,
        enabled = isPullToRefreshSupported && onRefresh != null && !listState.canScrollBackward,
        onRefresh = { refreshing = true; if (!loading) onRefresh?.invoke() }, state = pullState,
    )) {
        DragScrollableColumn(state = listState,
            modifier = Modifier.fillMaxSize().desktopArrowScroll(listState).appleGlassSource(scene).background(Color.Black),
            contentPadding = PaddingValues(top = topInset + 80.dp, bottom = bottomPadding + 32.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)) {
            item { AppleReplayHero(state, period) }
            item { filters() }
            if (state.isLoading && state.hasLoaded) item {
                val description = stringResource(Res.string.refreshing)
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 24.dp).semantics {
                    contentDescription = description
                    liveRegion = LiveRegionMode.Polite
                })
            }
            state.errorMessage?.let { message ->
                item { Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 24.dp)) }
            }
            if (state.isLoading && !state.hasLoaded) {
                item { LoadingScreen(Modifier.fillMaxWidth().heightIn(min = 160.dp)) }
            } else {
                item {
                    ApplePressButton(onClick = onShuffle,
                        enabled = !state.isLoading && state.errorMessage == null && state.tracks.isNotEmpty(),
                        modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(MetrolistIcons.Rounded.Shuffle, null, Modifier.size(20.dp))
                        Text(stringResource(Res.string.shuffle), Modifier.padding(start = 10.dp), style = AppleStyleTypography.button)
                    }
                }
                content()
            }
        }
        CompositionLocalProvider(LocalAppleGlassBackdrop provides scene) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                onBack?.let { action ->
                    ReplayGlassControl {
                        ApplePressIconButton(action, Modifier.size(48.dp)) {
                            Icon(AppleIcons.ChevronBack, stringResource(Res.string.back))
                        }
                    }
                }
                if (onWrapped == null) Spacer(Modifier.weight(1f))
                onWrapped?.let { action ->
                    ReplayGlassControl(Modifier.weight(1f)) {
                        ApplePressTextButton(action, Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                            Text(stringResource(Res.string.wrapped), style = AppleStyleTypography.button,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                onShare?.let { action ->
                    ReplayGlassControl {
                        ApplePressIconButton(action, Modifier.size(48.dp)) {
                            Icon(AppleIcons.Share, stringResource(Res.string.share))
                        }
                    }
                }
            }
        }
        if (isPullToRefreshSupported && onRefresh != null) {
            RefreshIndicator(state = pullState, isRefreshing = refreshing,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = topInset + 64.dp))
        }
    }
}

@Composable
private fun ReplayGlassControl(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AppleGlassSurface(modifier = modifier, shape = CircleShape) {
        // A regular-material dark backing keeps toolbar text readable over bright artwork.
        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.35f)))
        content()
    }
}
