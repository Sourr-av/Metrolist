package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.ui.screens.StatisticsItem
import com.metrolist.shared.ui.screens.StatisticsUiState
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleAnnualReplay(state: StatisticsUiState, year: String, notes: List<String>, bottomPadding: Dp,
    onBack: () -> Unit, onShare: () -> Unit, onPlay: () -> Unit, onItemClick: (StatisticsItem) -> Unit) {
    AppleSecondaryTheme {
        LazyColumn(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding(),
            contentPadding = PaddingValues(bottom = bottomPadding + 40.dp), verticalArrangement = Arrangement.spacedBy(28.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton(onClick = onBack) { Icon(AppleIcons.ChevronBack, stringResource(Res.string.back)) }
                    IconButton(onClick = onShare) { Icon(AppleIcons.Share, stringResource(Res.string.share)) }
                }
                AppleReplayHero(state, year)
                notes.forEach { Text(it, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) }
            }
            if (state.artists.isNotEmpty()) item {
                ReplayShelf(stringResource(Res.string.artists), state.artists, onItemClick)
            }
            if (state.tracks.isNotEmpty()) item {
                ReplayShelf(stringResource(Res.string.songs), state.tracks, onItemClick)
            }
            if (state.albums.isNotEmpty()) item {
                ReplayShelf(stringResource(Res.string.albums), state.albums, onItemClick)
            }
            item { AppleReplayMilestones(state) }
            item {
                Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(Res.string.replay_top_songs_year, year), style = AppleStyleTypography.title)
                    Column(Modifier.fillMaxWidth().aspectRatio(0.84f).clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFCBC2A5), Color(0xFF646C56), Color(0xFF212E2D))))
                        .clickable(onClick = onPlay).padding(24.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(Res.string.replay_title), style = AppleStyleTypography.largeTitle, color = Color.White)
                        Text(year.takeLast(2), style = AppleStyleTypography.largeTitle.copy(fontSize = 104.sp, lineHeight = 110.sp), color = Color.White)
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(state.artists.take(5).joinToString { it.title }, style = AppleStyleTypography.row, color = Color.White)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(AppleIcons.Play, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(stringResource(Res.string.play), style = AppleStyleTypography.button, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplayShelf(title: String, items: List<StatisticsItem>, onClick: (StatisticsItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, style = AppleStyleTypography.title, modifier = Modifier.padding(horizontal = 24.dp))
        AppleReplayCards(items, rememberLazyListState(), onClick, null, null, 0)
    }
}
