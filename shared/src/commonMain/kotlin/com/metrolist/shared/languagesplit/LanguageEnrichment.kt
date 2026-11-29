/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.languagesplit

import com.metrolist.shared.api.lyrics.YouTubeLyricsApi
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.ArtistLanguage
import com.metrolist.shared.model.HomeSection
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.utils.Logger
import com.metrolist.shared.utils.getCurrentTimeMillis
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * Title text cannot identify romanized content ("Jailer 2" reads as English to
 * every text signal), so this pass asks the platform instead: a player response
 * carries YouTube's own detected audio language and the caption-track languages
 * — evidence derived from the content itself.
 *
 * One player request per candidate, sequential, for artists we know nothing
 * about yet; only positive evidence in a target language is trusted (this signal
 * can move content but never "confirm English"). Rows land in the artist cache
 * with [SOURCE_METADATA] in a single batched write, so the next refresh's split()
 * moves the affected items. Nothing here runs inside split(): classification
 * stays offline and disk-free.
 */
class LanguageEnrichment(
    private val api: YouTubeLyricsApi,
    private val database: MusicDatabase,
) {
    suspend fun enrich(sections: List<HomeSection>) {
        val candidates = candidates(sections)
        if (candidates.isEmpty()) {
            Logger.d(LanguageSplitter.LOG_TAG, "enrichment candidates=0")
            return
        }
        val rows = mutableListOf<ArtistLanguage>()
        for ((videoId, artistId) in candidates) {
            if (ArtistLanguageCache.shared.get(artistId) != null) continue
            val language =
                runCatching { api.player(videoId) }
                    .getOrNull()
                    ?.let(::playerTargetLanguage)
                    ?: continue
            if (language !in TARGET_LANGUAGES) continue
            ArtistLanguageCache.shared.put(artistId, LanguageClass.OTHER, SOURCE_METADATA)
            rows +=
                ArtistLanguage(
                    artistId,
                    LanguageClass.OTHER.name,
                    SOURCE_METADATA,
                    getCurrentTimeMillis(),
                )
        }
        if (rows.isNotEmpty()) database.languageSplitDao().upsertArtistLanguages(rows)
        Logger.d(LanguageSplitter.LOG_TAG, "enrichment candidates=${candidates.size} moved=${rows.size}")
    }

    /** Bounded: fresh artists only, one song each, capped per pass. */
    private fun candidates(sections: List<HomeSection>): List<Pair<String, String>> {
        val seen = mutableSetOf<String>()
        val out = ArrayList<Pair<String, String>>(MAX_PER_PASS)
        for (section in sections) {
            for (item in section.items) {
                if (item !is SongItem) continue
                val artistId = item.artists.firstOrNull { !it.id.isNullOrBlank() }?.id ?: continue
                if (!seen.add(artistId)) continue
                if (ArtistLanguageCache.shared.get(artistId) != null) continue
                out += item.id to artistId
                if (out.size >= MAX_PER_PASS) return out
            }
        }
        return out
    }

    companion object {
        const val SOURCE_METADATA = "METADATA"
        const val MAX_PER_PASS = 10
    }
}

/**
 * Positive target-language evidence from a player response: the detected audio
 * language first, else any caption track in a target language (auto-generated
 * tracks included — they come from the speech itself). English or absent
 * evidence returns null: this signal only ever moves content.
 */
internal fun playerTargetLanguage(player: JsonObject): String? {
    val audio =
        player["microformat"]
            ?.jsonObject
            ?.get("playerMicroformatRenderer")
            ?.jsonObject
            ?.get("defaultAudioLanguage")
            ?.let { (it as? JsonPrimitive)?.contentOrNull }
            ?.substringBefore('-')
    if (audio != null && audio in TARGET_LANGUAGES) return audio
    val tracks =
        player["captions"]
            ?.jsonObject
            ?.get("playerCaptionsTracklistRenderer")
            ?.jsonObject
            ?.get("captionTracks")
            ?.jsonArray
            .orEmpty()
    for (track in tracks) {
        val code =
            (track.jsonObject["languageCode"] as? JsonPrimitive)
                ?.contentOrNull
                ?.substringBefore('-')
        if (code != null && code in TARGET_LANGUAGES) return code
    }
    return null
}
