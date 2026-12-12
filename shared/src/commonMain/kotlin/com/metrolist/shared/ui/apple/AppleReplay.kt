package com.metrolist.shared.ui.apple

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.ui.components.ModalBottomSheet
import com.metrolist.shared.ui.components.playbackMarquee
import com.metrolist.shared.ui.screens.StatisticsItem
import com.metrolist.shared.ui.screens.StatisticsUiState
import com.metrolist.shared.ui.screens.hasMeasuredPlayTime
import com.metrolist.shared.ui.screens.statisticsDuration
import kotlin.math.cos
import kotlin.math.sin
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleReplayHero(state: StatisticsUiState, period: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(Res.string.replay_title), style = AppleStyleTypography.largeTitle,
                modifier = Modifier.semantics { heading() }, color = Color.White)
            Text(period, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted)
        }
        if (state.isLoading && !state.hasLoaded) return@Column
        // Stats are content, not glass controls. Keep values stable rather than counting up on entry.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            ReplayMetric(stringResource(Res.string.statistics_time),
                if (hasMeasuredPlayTime(state.totalTimeMs)) statisticsDuration(state.totalTimeMs)
                else stringResource(Res.string.statistics_no_data), Modifier.weight(1f))
            ReplayMetric(stringResource(Res.string.statistics_plays_label), state.totalPlays.toString(), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            ReplayMetric(stringResource(Res.string.artists), state.artistCount.toString(), Modifier.weight(1f))
            ReplayMetric(stringResource(Res.string.albums), state.albumCount.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun ReplayMetric(label: String, value: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, style = AppleStyleTypography.sectionTitle, color = Color.White)
        Text(label, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted)
    }
}

@Composable
internal fun AppleReplayCards(items: List<StatisticsItem>, listState: LazyListState, onClick: (StatisticsItem) -> Unit,
    onMenu: ((StatisticsItem) -> Unit)?, onVisible: (suspend (StatisticsItem) -> Unit)?, generation: Int) {
    LazyRow(state = listState, contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(items.take(10), key = { _, item -> item.id }) { index, item ->
            LaunchedEffect(item.id, generation) { onVisible?.invoke(item) }
            Box(Modifier.width(238.dp).height(322.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF202023))
                .combinedClickable(enabled = item.isClickable, onClick = { onClick(item) }, onLongClick = onMenu?.let { { it(item) } })) {
                AppleReplayArtwork(item, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)))))
                Text((index + 1).toString(), style = AppleStyleTypography.largeTitle, color = Color.White, modifier = Modifier.padding(18.dp))
                Column(Modifier.align(Alignment.BottomCenter).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(item.title, style = AppleStyleTypography.title, color = Color.White, maxLines = 1, softWrap = false,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().playbackMarquee())
                    Text(item.subtitle, style = AppleStyleTypography.caption, color = Color.White.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

private data class ReplayMilestone(val amount: Long, val label: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppleReplayMilestones(state: StatisticsUiState) {
    val minutes = stringResource(Res.string.replay_minutes)
    val artists = stringResource(Res.string.artists)
    val songs = stringResource(Res.string.replay_ranked_songs)
    val earned = listOf(
        state.totalTimeMs.div(60_000) to minutes,
        state.artistCount.toLong() to artists,
        state.tracks.size.toLong() to songs,
    ).flatMap { (actual, label) ->
        listOf(10L, 50L, 100L, 250L, 500L, 1000L, 2500L, 5000L, 7500L, 10000L)
            .filter { it <= actual }.map { ReplayMilestone(it, label) }
    }.sortedByDescending { it.amount }
    if (earned.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth().clickable { expanded = true }.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.replay_milestones), style = AppleStyleTypography.title, modifier = Modifier.weight(1f))
            Icon(AppleIcons.ChevronBack, stringResource(Res.string.see_all), modifier = Modifier.size(18.dp).rotate(180f))
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(earned.take(6)) { _, badge ->
                Column(Modifier.width(190.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF1B1B1E)).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    ReplayBadge(badge)
                    Text(badge.label, style = AppleStyleTypography.button, textAlign = TextAlign.Center)
                }
            }
        }
    }
    if (expanded) ModalBottomSheet(onDismissRequest = { expanded = false }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.replay_milestones), style = AppleStyleTypography.sectionTitle, modifier = Modifier.weight(1f))
            ApplePressTextButton(onClick = { expanded = false }) { Text(stringResource(Res.string.close)) }
        }
        LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.fillMaxWidth().fillMaxHeight(0.8f),
            contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(earned) { badge ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReplayBadge(badge)
                    Text(badge.label, style = AppleStyleTypography.caption, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Original vector medallion; the number is an actually attained threshold, not demo data. */
@Composable
private fun ReplayBadge(badge: ReplayMilestone) {
    Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val ring = Brush.sweepGradient(listOf(Color(0xFF91DEE0), Color(0xFF666CBE), Color(0xFFD0C4EF), Color(0xFF86B6AB), Color(0xFF91DEE0)))
            drawCircle(Color(0xFF262A32), r * 0.9f)
            drawCircle(ring, r * 0.89f, style = Stroke(r * 0.12f))
            drawCircle(Color.White.copy(alpha = 0.28f), r * 0.79f, style = Stroke(r * 0.015f))
            repeat(40) { index ->
                val a = index * 2f * kotlin.math.PI.toFloat() / 40f
                drawLine(Color(0xFFA9D8E5), Offset(center.x + cos(a) * r * 0.64f, center.y + sin(a) * r * 0.64f),
                    Offset(center.x + cos(a) * r * 0.71f, center.y + sin(a) * r * 0.71f), strokeWidth = r * 0.015f)
            }
        }
        Text(badge.amount.toString(), style = AppleStyleTypography.button, color = Color(0xFFC9E7ED))
    }
}
