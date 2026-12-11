package com.metrolist.shared.api.artwork

/** Safe modern-header diagnostics; never carries authentication/session data or exception messages. */
data class ModernArtistPhotoLookup(
    val artwork: ArtistArtworkResult? = null,
    val stage: String = "lookup",
    val reason: String = "loader_unavailable",
    val httpStatus: Int? = null,
    val appleArtistId: Long? = artwork?.appleArtistId,
    val storefront: String? = null,
    val candidateCount: Int = 0,
    val referenceTrackCount: Int = 0,
    val catalogScores: Map<Long, Int> = emptyMap(),
    val resolution: String = "unresolved",
    val cacheHit: Boolean = false,
)
