package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/** Explicitly enabled by the separate phone-test build, not a release setting. */
@Composable
internal fun ArtistArtworkDiagnostics(
    media: AppleArtistMedia?,
    wordmark: ArtistWordmarkState,
    starred: Boolean,
    retention: String,
    video: String,
    onRetry: () -> Unit,
) {
    val diagnostic = media?.diagnostics ?: ArtistMediaDiagnostics()
    val lookup = diagnostic.lookup
    val lines = listOf(
        stringResource(Res.string.artist_artwork_diagnostics_title),
        stringResource(Res.string.artist_artwork_diagnostics_source, diagnostic.localRead, diagnostic.elapsedMs),
        stringResource(Res.string.artist_artwork_diagnostics_result, diagnostic.stage, diagnostic.reason, lookup?.httpStatus.toString()),
        stringResource(Res.string.artist_artwork_diagnostics_identity, (media?.appleArtistId ?: lookup?.appleArtistId).toString(),
            lookup?.cacheHit.toString(), lookup?.resolution.orEmpty()),
        stringResource(Res.string.artist_artwork_diagnostics_candidates, lookup?.candidateCount ?: 0, lookup?.referenceTrackCount ?: 0,
            lookup?.catalogScores?.entries?.sortedBy { it.key }?.joinToString { "${it.key}=${it.value}" }.orEmpty()),
        stringResource(Res.string.artist_artwork_diagnostics_wordmark, wordmark.status, wordmark.attempt, wordmark.elapsedMs),
        stringResource(Res.string.artist_artwork_diagnostics_retention, starred.toString(), retention),
        stringResource(Res.string.artist_artwork_diagnostics_video, video),
    )
    Column(Modifier.fillMaxWidth().background(Color(0xFF202020)).padding(16.dp)) {
        SelectionContainer {
            Text(lines.joinToString("\n"), color = Color.White, style = AppleStyleTypography.caption)
        }
        TextButton(onClick = onRetry) { Text(stringResource(Res.string.artist_artwork_diagnostics_retry)) }
    }
}
