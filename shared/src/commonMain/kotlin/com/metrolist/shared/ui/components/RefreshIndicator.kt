package com.metrolist.shared.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.apple.AppleGlassSurface
import com.metrolist.shared.ui.apple.AppleMotion

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
    glass: Boolean = false,
) {
    if (glass) {
        PullToRefreshDefaults.IndicatorBox(
            state = state,
            isRefreshing = isRefreshing,
            modifier = modifier.size(52.dp).then(
                if (!isRefreshing && state.distanceFraction == 0f) Modifier.clearAndSetSemantics {} else Modifier,
            ),
            shape = CircleShape,
            containerColor = Color.Transparent,
            elevation = 0.dp,
        ) {
            AppleGlassSurface(Modifier.fillMaxSize(), shape = CircleShape) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Crossfade(isRefreshing, animationSpec = AppleMotion.fastEffectsSpec(), label = "glassRefresh") { refreshing ->
                        if (refreshing) {
                            ContainedLoadingIndicator(Modifier.size(32.dp), containerColor = Color.Transparent, indicatorColor = Color.White)
                        } else {
                            ContainedLoadingIndicator(
                                progress = { state.distanceFraction.coerceIn(0f, 1f) },
                                modifier = Modifier.size(32.dp).graphicsLayer {
                                    rotationZ = -(state.distanceFraction - 1f).coerceAtLeast(0f) * 180f
                                },
                                containerColor = Color.Transparent,
                                indicatorColor = Color.White,
                            )
                        }
                    }
                }
            }
        }
        return
    }
    PullToRefreshDefaults.LoadingIndicator(
        state = state,
        isRefreshing = isRefreshing,
        modifier =
            modifier.then(
                if (!isRefreshing && state.distanceFraction == 0f) Modifier.clearAndSetSemantics {} else Modifier,
            ),
    )
}
