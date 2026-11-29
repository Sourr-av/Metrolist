/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.languagesplit

import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.ArtistLanguage
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.utils.getCurrentTimeMillis

/**
 * Manual override from the item menu: writes the item's primary artist with
 * source USER, which beats every other source. Applies on the next refresh —
 * the list the user is looking at is never reshuffled here.
 */
suspend fun MusicDatabase.applyLanguageOverride(
    item: YTItem,
    language: LanguageClass,
) {
    val artistId =
        when (item) {
            is SongItem -> item.artists.firstOrNull { !it.id.isNullOrBlank() }?.id
            is AlbumItem -> item.artists.firstOrNull { !it.id.isNullOrBlank() }?.id
            else -> null
        } ?: return
    val row = ArtistLanguage(artistId, language.name, ArtistLanguageCache.SOURCE_USER, getCurrentTimeMillis())
    languageSplitDao().upsertArtistLanguages(listOf(row))
    ArtistLanguageCache.shared.put(artistId, language, ArtistLanguageCache.SOURCE_USER)
}
