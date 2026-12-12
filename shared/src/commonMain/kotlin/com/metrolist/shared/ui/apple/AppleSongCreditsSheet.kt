package com.metrolist.shared.ui.apple

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.shared.api.SongCreditSection
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.retry
import com.metrolist.shared.generated.resources.song_credits
import com.metrolist.shared.generated.resources.song_credits_empty
import com.metrolist.shared.generated.resources.song_credits_failed
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.components.ModalBottomSheet
import com.metrolist.shared.ui.components.rememberModalSheetState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleSongCreditsSheet(song: SongItem, onDismiss: () -> Unit) {
    AppleSecondaryTheme {
        ModalBottomSheet(onDismissRequest = onDismiss,
            sheetState = rememberModalSheetState(enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))) {
            key(song.id) {
                var sections by remember { mutableStateOf<List<SongCreditSection>?>(null) }
                var failed by remember { mutableStateOf(false) }
                var revision by remember { mutableIntStateOf(0) }
                LaunchedEffect(song.id, revision) {
                    failed = false
                    sections = null
                    try {
                        sections = if (song.isLocal || song.isUploaded) emptyList()
                            else GlobalYouTubeRepository.instance.getSongCredits(song.id)
                    } catch (_: TimeoutCancellationException) { failed = true } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { failed = true }
                }
                Column(Modifier.fillMaxWidth().fillMaxHeight(0.86f)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.song_credits), style = AppleStyleTypography.title, modifier = Modifier.weight(1f))
                        ApplePressTextButton(onClick = onDismiss) { Text(stringResource(Res.string.close), color = Color.White) }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        item {
                            Text(song.title, style = AppleStyleTypography.sectionTitle)
                            Text(song.artists.joinToString { it.name }, style = AppleStyleTypography.row, color = AppleStyleColors.Muted)
                        }
                        when {
                            failed -> item {
                                Text(stringResource(Res.string.song_credits_failed), color = AppleStyleColors.Muted)
                                ApplePressTextButton(onClick = { revision++ }) { Text(stringResource(Res.string.retry)) }
                            }
                            sections == null -> item { CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp) }
                            sections?.isEmpty() == true -> item { Text(stringResource(Res.string.song_credits_empty), color = AppleStyleColors.Muted) }
                            else -> items(sections.orEmpty()) { section ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(section.role, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted)
                                    SelectionContainer { Text(section.names.joinToString("\n"), style = AppleStyleTypography.row) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
