package com.metrolist.android.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.metrolist.android.playback.DownloadQueueState
import com.metrolist.android.playback.DownloadRequest
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.ui.apple.AppleIcons
import org.jetbrains.compose.resources.stringResource

/** Uses real queue bytes/state and durable download IDs, never a timer-based fake progress. */
@Composable
internal fun AlbumTrackDownloadIndicator(request: DownloadRequest?, downloaded: Boolean, albumBatchVisible: Boolean,
    unavailable: Boolean = false, hideCompleted: Boolean = false) {
    if (downloaded && hideCompleted) return
    if (unavailable && !downloaded) return
    val done = downloaded
    if (!done && (request == null || request.state == DownloadQueueState.CANCELLED) && !albumBatchVisible) return
    // A historical COMPLETED queue entry must not survive removal as a false checkmark.
    val state = if (done) DownloadQueueState.COMPLETED else request?.state
        ?.takeUnless { it == DownloadQueueState.COMPLETED } ?: DownloadQueueState.QUEUED
    val label = stringResource(when (state) {
        DownloadQueueState.COMPLETED -> Res.string.filter_downloaded
        DownloadQueueState.RUNNING -> Res.string.download_notification_title
        DownloadQueueState.PAUSED -> Res.string.download_paused
        DownloadQueueState.FAILED -> Res.string.error_occurred
        else -> Res.string.action_download
    })
    val total = request?.totalBytes
    val fraction = if (request != null && total != null && total > 0) {
        (request.downloadedBytes.toDouble() / total).toFloat().coerceIn(0f, 1f)
    } else null
    val progress by animateFloatAsState(fraction ?: 0f, label = "albumTrackDownloadBytes")
    Box(Modifier.size(18.dp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Crossfade(state, label = "albumTrackDownloadState") { visibleState ->
            when (visibleState) {
                DownloadQueueState.COMPLETED -> Icon(AppleIcons.Checkmark, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                DownloadQueueState.RUNNING -> if (fraction == null) {
                    CircularProgressIndicator(Modifier.size(14.dp), color = Color.White, strokeWidth = 1.5.dp)
                } else {
                    CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(14.dp),
                        color = Color.White, strokeWidth = 1.5.dp, trackColor = Color.White.copy(alpha = 0.2f))
                }
                DownloadQueueState.PAUSED -> Icon(AppleIcons.Pause, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                DownloadQueueState.FAILED -> Icon(AppleIcons.Info, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                else -> Canvas(Modifier.size(14.dp)) {
                    drawCircle(Color.White.copy(alpha = 0.3f), radius = (size.minDimension - 1.5.dp.toPx()) / 2,
                        style = Stroke(1.5.dp.toPx()))
                }
            }
        }
    }
}
