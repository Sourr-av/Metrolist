package com.metrolist.shared.ui.navigation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArtistBrowseRouteTest {
    @Test
    fun oldBrowseRoutesDefaultToLegacyOrigin() {
        val route = Json.decodeFromString<Screen.Browse>("""{"browseId":"test","title":"Songs"}""")
        assertFalse(route.artistStyle)
        assertFalse(route.startVideo)
    }

    @Test
    fun artistOriginRoundTripsWithoutChangingRequestOrVideoFields() {
        val route = Screen.Browse("test", "params", "Top Songs", startVideo = true, artistStyle = true)
        val restored = Json.decodeFromString<Screen.Browse>(Json.encodeToString(route))
        assertEquals(route, restored)
        assertTrue(restored.artistStyle)
        assertTrue(restored.startVideo)
    }
}
