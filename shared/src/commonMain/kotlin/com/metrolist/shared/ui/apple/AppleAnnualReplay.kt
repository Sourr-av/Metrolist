package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.ui.components.ModalBottomSheet
import com.metrolist.shared.ui.screens.StatisticsItem
import com.metrolist.shared.ui.screens.StatisticsUiState
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppleAnnualReplay(state: StatisticsUiState, year: String, notes: List<String>, bottomPadding: Dp,
    onBack: () -> Unit, onShare: () -> Unit, onPlay: () -> Unit, onItemClick: (StatisticsItem) -> Unit) {
    AppleSecondaryTheme {
        var expanded by remember { mutableStateOf<Pair<String, List<StatisticsItem>>?>(null) }
        expanded?.let { (title, ranking) ->
            ModalBottomSheet(onDismissRequest = { expanded = null }) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = AppleStyleTypography.title, modifier = Modifier.weight(1f))
                    ApplePressTextButton(onClick = { expanded = null }) { Text(stringResource(Res.string.close)) }
                }
                LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(0.8f), contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    itemsIndexed(ranking, key = { _, item -> item.id }) { index, item ->
                        Row(Modifier.fillMaxWidth().clickable(enabled = item.isClickable) { onItemClick(item) },
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text((index + 1).toString(), style = AppleStyleTypography.caption)
                            AppleReplayArtwork(item, Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)))
                            Column(Modifier.weight(1f)) {
                                Text(item.title, style = AppleStyleTypography.row)
                                Text(item.subtitle, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted)
                            }
                        }
                    }
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding(),
            contentPadding = PaddingValues(bottom = bottomPadding + 40.dp), verticalArrangement = Arrangement.spacedBy(28.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    ApplePressIconButton(onClick = onBack) { Icon(AppleIcons.ChevronBack, stringResource(Res.string.back)) }
                    ApplePressIconButton(onClick = onShare) { Icon(AppleIcons.Share, stringResource(Res.string.share)) }
                }
                AppleReplayHero(state, year)
                notes.forEach { Text(it, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) }
            }
            if (state.artists.isNotEmpty()) item {
                val title = stringResource(Res.string.statistics_top_artists)
                ReplayShelf(title, state.artists, onItemClick) { expanded = title to state.artists }
            }
            if (state.tracks.isNotEmpty()) item {
                val title = stringResource(Res.string.modern_artist_top_songs)
                ReplayShelf(title, state.tracks, onItemClick) { expanded = title to state.tracks }
            }
            if (state.albums.isNotEmpty()) item {
                val title = stringResource(Res.string.statistics_top_albums)
                ReplayShelf(title, state.albums, onItemClick) { expanded = title to state.albums }
            }
            item { AppleReplayMilestones(state) }
            item {
                Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(Res.string.replay_top_songs_year, year), style = AppleStyleTypography.title)
                    Column(Modifier.fillMaxWidth().aspectRatio(0.84f).clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF1B1B1E))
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
private fun ReplayShelf(title: String, items: List<StatisticsItem>, onClick: (StatisticsItem) -> Unit, onExpand: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = AppleStyleTypography.title, modifier = Modifier.weight(1f))
            IconButton(onClick = onExpand) {
                Icon(AppleIcons.ChevronBack, stringResource(Res.string.see_all), Modifier.rotate(180f))
            }
        }
        AppleReplayCards(items, rememberLazyListState(), onClick, null, null, 0)
    }
}
