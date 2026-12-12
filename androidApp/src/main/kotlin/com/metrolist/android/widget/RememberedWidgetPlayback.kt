/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.widget

import android.content.Context
import com.metrolist.android.R
import com.metrolist.android.models.decodePersistPlayerState
import com.metrolist.android.playback.playbackWidgetState
import com.metrolist.android.playback.restoredPlaybackState
import com.metrolist.shared.model.isLive
import com.metrolist.shared.settings.BlockedContent
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.state.SongMetadataState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

/** Use the same durable queue and checkpoint that widget Play will actually resume. */
internal suspend fun rememberedWidgetPlayback(context: Context): WidgetState? =
    withContext(Dispatchers.IO) {
        if (!Settings.shared.persistentQueue) return@withContext null
        try {
            val raw = Settings.shared.persistentPlaybackState
            if (raw.isBlank()) return@withContext null
            val (state, queue) = decodePersistPlayerState(raw, Settings.shared.persistentPlaybackPosition)
                .restoredPlaybackState(Settings.shared.rememberShuffleAndRepeat, BlockedContent.snapshot()::isBlocked)
            val song = queue.displayedItems.getOrNull(queue.currentIndex)
                ?.takeUnless { it.isUnavailable }?.let(SongMetadataState::apply) ?: return@withContext null
            val duration = if (song.isLive) 0L else ((song.duration ?: 0) * 1000L).coerceAtLeast(0L)
            val position = if (duration > 0L) state.currentPosition.coerceIn(0L, duration) else 0L
            playbackWidgetState(
                song = song,
                isPlaying = false,
                isLiked = SongLikeState.isLiked(song.id),
                duration = duration,
                currentPosition = position,
                idleTitle = context.getString(R.string.not_playing),
                idleArtist = context.getString(R.string.tap_to_play),
                unknownArtist = context.getString(R.string.unknown_artist),
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Timber.w(error, "Could not restore last song for playback widgets")
            null
        }
    }
