package com.metrolist.shared.api.artwork

import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem

internal const val ModernArtistMinimumTrackMatches = 2
internal const val ModernArtistMaxCatalogCandidates = 8

/** Only existing songs explicitly linked to this YouTube artist, not related-artist shelves. */
internal fun modernArtistReferenceTitles(artistId: String, sections: Map<String, List<YTItem>>): List<String> =
    sections.values.flatten().filterIsInstance<SongItem>()
        .filter { song -> song.artists.any { it.id == artistId } }
        .map { it.canonicalTitle?.takeIf(String::isNotBlank) ?: it.title }
        .filter(String::isNotBlank).distinct().sorted()

internal fun modernArtistTrackTitle(title: String): String = modernAppleArtistName(title)
    .replace(Regex("\\s+"), " ")

internal data class ModernArtistCatalogDecision(val artistId: Long?, val reason: String, val scores: Map<Long, Int>)

/** Prefer the unique highest catalog score, never popularity/search order. All catalogs must be loaded. */
internal fun selectModernArtistByCatalog(
    referenceTitles: List<String>,
    candidateIds: List<Long>,
    catalogs: Map<Long, List<String>>,
): ModernArtistCatalogDecision {
    val references = referenceTitles.map(::modernArtistTrackTitle).filter(String::isNotBlank).toSet()
    val ids = candidateIds.distinct()
    if (references.size < ModernArtistMinimumTrackMatches)
        return ModernArtistCatalogDecision(null, "insufficient_reference_tracks", emptyMap())
    if (ids.size > ModernArtistMaxCatalogCandidates)
        return ModernArtistCatalogDecision(null, "too_many_candidates", emptyMap())
    if (ids.any { it !in catalogs })
        return ModernArtistCatalogDecision(null, "incomplete_candidate_catalogs", emptyMap())
    val scores = ids.associateWith { id ->
        catalogs.getValue(id).map(::modernArtistTrackTitle).toSet().intersect(references).size
    }
    val qualified = scores.filterValues { it >= ModernArtistMinimumTrackMatches }
    val topScore = qualified.values.maxOrNull()
        ?: return ModernArtistCatalogDecision(null, "catalog_no_match", scores)
    val leaders = qualified.filterValues { it == topScore }.keys
    return if (leaders.size == 1) {
        ModernArtistCatalogDecision(leaders.single(),
            if (qualified.size == 1) "catalog_unique_match" else "catalog_top_match", scores)
    } else {
        ModernArtistCatalogDecision(null, "catalog_ambiguous", scores)
    }
}

/** Search evidence must independently link at least two exact source titles to one candidate.
 * Multiple qualifying identities remain ambiguous, regardless of search order or score.
 */
internal fun selectModernArtistBySearchEvidence(
    candidateIds: List<Long>,
    matchesByTitle: Map<String, Set<Long>>,
): ModernArtistCatalogDecision {
    val distinctTitles = matchesByTitle.entries.groupBy { modernArtistTrackTitle(it.key) }
        .filterKeys(String::isNotBlank).values.map { group -> group.flatMap { it.value }.toSet() }
    val scores = candidateIds.distinct().associateWith { id -> distinctTitles.count { id in it } }
    val qualified = scores.filterValues { it >= ModernArtistMinimumTrackMatches }.keys
    return ModernArtistCatalogDecision(qualified.singleOrNull(), when (qualified.size) {
        0 -> "track_search_no_match"
        1 -> "track_search_unique_match"
        else -> "track_search_ambiguous"
    }, scores)
}
