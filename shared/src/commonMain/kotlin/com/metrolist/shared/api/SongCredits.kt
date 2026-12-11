package com.metrolist.shared.api

import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.models.YouTubeClient
import com.metrolist.shared.api.YouTubeResponseParser.findAllObjects
import com.metrolist.shared.api.YouTubeResponseParser.findFirstObject
import com.metrolist.shared.api.YouTubeResponseParser.runText
import io.ktor.http.isSuccess
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject

internal data class SongCreditSection(val role: String, val names: List<String>)

internal suspend fun loadSongCredits(tube: InnerTube, videoId: String): List<SongCreditSection> = withContext(responseDecodeDispatcher) {
    if (!Regex("[A-Za-z0-9_-]{11}").matches(videoId)) return@withContext emptyList()
    val request = tube.createIsolatedSession(true)
    try {
        withTimeout(15_000) {
            val response = request.browse(YouTubeClient.WEB_REMIX, browseId = "MPTC$videoId")
                .also { check(it.status.isSuccess()) { "Credits request failed" } }
                .bodyLimited<JsonObject>(SMALL_RESPONSE_LIMIT)
            parseSongCredits(response)
        }
    } finally { request.close() }
}

/** Keep upstream role labels and names; never infer writers/producers from the artist or lyrics. */
internal fun parseSongCredits(root: JsonObject): List<SongCreditSection> {
    val dialog = root.findFirstObject("dismissableDialogRenderer") ?: return emptyList()
    return dialog.findAllObjects("dismissableDialogContentSectionRenderer").mapNotNull { section ->
        val role = (section["title"] as? JsonObject).runText()?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val names = (section["subtitle"] as? JsonObject).runText().orEmpty().lines().map(String::trim).filter(String::isNotEmpty)
        if (names.isEmpty()) null else SongCreditSection(role, names)
    }
}
