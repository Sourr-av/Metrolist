package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// Artist hero only. A spring has no fixed duration; target feel is approximately 300ms on device.
internal const val ArtistHeroMaxStretchFraction = 0.40f
internal const val ArtistHeroMaxZoom = 1.10f
internal const val ArtistHeroReturnDamping = 0.65f
internal const val ArtistHeroReturnStiffness = 700f

internal fun artistHeroStretchAmount(current: Float, delta: Float, base: Float): Float =
    (current + delta).coerceIn(0f, base.coerceAtLeast(0f) * ArtistHeroMaxStretchFraction)

internal fun artistHeroStretchZoom(extra: Float, base: Float): Float = 1f + (ArtistHeroMaxZoom - 1f) *
    (extra.coerceAtLeast(0f) / (base * ArtistHeroMaxStretchFraction).coerceAtLeast(1f)).coerceAtMost(1f)

internal class ArtistHeroStretch(private val list: LazyListState, private val basePx: Float, private val scope: CoroutineScope) {
    private var raw by mutableFloatStateOf(0f)
    private var dragging by mutableStateOf(false)
    private val recovery = Animatable(0f)
    private var returning: Job? = null
    val extraPx: Float get() = (if (dragging) raw else recovery.value).coerceIn(0f, basePx * ArtistHeroMaxStretchFraction)
    val zoom: Float get() = artistHeroStretchZoom(extraPx, basePx)
    private fun atTop() = list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0
    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || available.y >= 0f || extraPx <= 0f) return Offset.Zero
            val before = extraPx
            returning?.cancel()
            dragging = true
            raw = artistHeroStretchAmount(before, available.y, basePx)
            return Offset(0f, -(before - raw))
        }
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || !atTop() || available.y <= 0f) return Offset.Zero
            val before = extraPx
            returning?.cancel()
            dragging = true
            raw = artistHeroStretchAmount(before, available.y, basePx)
            return Offset(0f, available.y)
        }
        override suspend fun onPreFling(available: Velocity): Velocity {
            if (extraPx <= 0f) {
                recovery.snapTo(0f)
                dragging = false
                return Velocity.Zero
            }
            val start = extraPx
            returning?.cancel()
            returning = scope.launch {
                recovery.snapTo(start)
                raw = 0f
                dragging = false
                recovery.animateTo(0f, spring(dampingRatio = ArtistHeroReturnDamping, stiffness = ArtistHeroReturnStiffness))
            }
            return Velocity(0f, available.y)
        }
    }
}

@Composable
internal fun rememberArtistHeroStretch(list: LazyListState, basePx: Float): ArtistHeroStretch {
    val scope = rememberCoroutineScope()
    return remember(list, basePx, scope) { ArtistHeroStretch(list, basePx, scope) }
}
