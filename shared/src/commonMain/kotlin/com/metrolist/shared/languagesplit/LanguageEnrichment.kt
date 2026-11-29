/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.languagesplit

import com.metrolist.shared.api.lyrics.YouTubeLyricsApi
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.ArtistLanguage
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.HomeSection
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.utils.Logger
import com.metrolist.shared.utils.getCurrentTimeMillis
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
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
 * Bounded and background: songs use one player request each; albums browse for
 * their first track and then ask the player about it. Only artists without a
 * cache row are considered, only positive target-language evidence is trusted
 * (this signal can move content but never "confirm English"), and all rows land
 * in a single batched write, so the next refresh's split() moves the affected
 * items. Nothing here runs inside split(): classification stays offline.
 */
class LanguageEnrichment(
    private val api: YouTubeLyricsApi,
    private val database: MusicDatabase,
) {
    suspend fun enrich(sections: List<HomeSection>) {
        val songs = candidateSongs(sections)
        val albums = candidateAlbums(sections)
        if (songs.isEmpty() && albums.isEmpty()) {
            Logger.d(LanguageSplitter.LOG_TAG, "enrichment candidates=0")
            return
        }
        val rows = mutableListOf<ArtistLanguage>()
        for ((videoId, artistId) in songs) {
            if (ArtistLanguageCache.shared.get(artistId) != null) continue
            val language =
                runCatching { api.player(videoId) }
                    .getOrNull()
                    ?.let(::playerTargetLanguage)
                    ?.takeIf { it in TARGET_LANGUAGES }
                    ?: continue
            remember(artistId, language)?.let { rows += it }
        }
        for ((browseId, artistId) in albums) {
            if (ArtistLanguageCache.shared.get(artistId) != null) continue
            val language =
                runCatching {
                    val videoId = firstVideoId(api.browse(browseId)) ?: return@runCatching null
                    api.player(videoId)
                }.getOrNull()
                    ?.let(::playerTargetLanguage)
                    ?.takeIf { it in TARGET_LANGUAGES }
                    ?: continue
            remember(artistId, language)?.let { rows += it }
        }
        if (rows.isNotEmpty()) database.languageSplitDao().upsertArtistLanguages(rows)
        Logger.d(
            LanguageSplitter.LOG_TAG,
            "enrichment songs=${songs.size} albums=${albums.size} moved=${rows.size}",
        )
    }

    /** Writes the cache entry and its row, or null when the row already exists. */
    private fun remember(artistId: String, language: String): ArtistLanguage? {
        if (ArtistLanguageCache.shared.get(artistId) != null) return null
        ArtistLanguageCache.shared.put(artistId, LanguageClass.OTHER, SOURCE_METADATA)
        return ArtistLanguage(artistId, LanguageClass.OTHER.name, SOURCE_METADATA, getCurrentTimeMillis())
    }

    /** Bounded: fresh artists only, one song each, capped per pass. */
    private fun candidateSongs(sections: List<HomeSection>): List<Pair<String, String>> {
        val seen = mutableSetOf<String>()
        val out = ArrayList<Pair<String, String>>(MAX_SONGS_PER_PASS)
        for (section in sections) {
            for (item in section.items) {
                if (item !is SongItem) continue
                val artistId = item.artists.firstOrNull { !it.id.isNullOrBlank() }?.id ?: continue
                if (!seen.add(artistId)) continue
                if (ArtistLanguageCache.shared.get(artistId) != null) continue
                out += item.id to artistId
                if (out.size >= MAX_SONGS_PER_PASS) return out
            }
        }
        return out
    }

    /**
     * Album tiles like "Jailer 2" carry no video of their own, so their artist
     * is learned from the album's first track: browse, then one player call.
     */
    private fun candidateAlbums(sections: List<HomeSection>): List<Pair<String, String>> {
        val seen = mutableSetOf<String>()
        val out = ArrayList<Pair<String, String>>(MAX_ALBUMS_PER_PASS)
        for (section in sections) {
            for (item in section.items) {
                if (item !is AlbumItem) continue
                val artistId = item.artists.firstOrNull { !it.id.isNullOrBlank() }?.id ?: continue
                if (!seen.add(artistId)) continue
                if (ArtistLanguageCache.shared.get(artistId) != null) continue
                out += item.id to artistId
                if (out.size >= MAX_ALBUMS_PER_PASS) return out
            }
        }
        return out
    }

    companion object {
        const val SOURCE_METADATA = "METADATA"
        const val MAX_SONGS_PER_PASS = 24
        const val MAX_ALBUMS_PER_PASS = 8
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
        val obj = track as? JsonObject ?: continue
        // Only auto-generated captions derive from the actual speech; manually
        // uploaded tracks are frequently community translations into other
        // languages and must never move a song whose audio is English.
        if ((obj["kind"] as? JsonPrimitive)?.contentOrNull != "asr") continue
        val code =
            (obj["languageCode"] as? JsonPrimitive)
                ?.contentOrNull
                ?.substringBefore('-')
        if (code != null && code in TARGET_LANGUAGES) return code
    }
    return null
}

/** First `videoId` anywhere in a browse payload — the album's first playable track. */
internal fun firstVideoId(node: JsonElement): String? =
    when (node) {
        is JsonObject ->
            (node["videoId"] as? JsonPrimitive)?.contentOrNull
                ?: node.values.firstNotNullOf { firstVideoId(it) }

        is JsonArray -> node.firstNotNullOf { firstVideoId(it) }

        else -> null
    }
