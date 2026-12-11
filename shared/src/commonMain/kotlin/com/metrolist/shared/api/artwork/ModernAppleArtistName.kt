package com.metrolist.shared.api.artwork

internal expect fun decomposeAppleArtistName(name: String): String

/** Canonical decomposition handles both composed accents and combining marks, without dictionaries. */
internal fun modernAppleArtistName(name: String): String = decomposeAppleArtistName(name.trim().lowercase())
    .filterNot { it.category == CharCategory.NON_SPACING_MARK ||
        it.category == CharCategory.COMBINING_SPACING_MARK || it.category == CharCategory.ENCLOSING_MARK }

/** Full-name equality only: no fuzzy matching, artist splitting, or punctuation removal. */
internal fun modernAppleArtistNamesMatch(artist: String, appleArtist: String?): Boolean =
    !appleArtist.isNullOrBlank() && modernAppleArtistName(artist).isNotBlank() &&
        modernAppleArtistName(artist) == modernAppleArtistName(appleArtist)
