package com.metrolist.shared.ui.apple

import com.metrolist.shared.ui.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals

class AppleNavigationDockTest {
    @Test
    fun homeAlbumsAndArtistsOfferLibrary() {
        for (route in listOf(Screen.Home, Screen.Album("album"), Screen.Artist("artist"))) {
            assertEquals(Screen.Library, modernDockLeftDestination(route))
        }
    }

    @Test
    fun libraryAndOtherRoutesOfferHomeRegardlessOfOrigin() {
        for (route in listOf(null, Screen.Library, Screen.Search, Screen.Settings, Screen.Statistics,
            Screen.Playlist("playlist"), Screen.Browse("browse", artistStyle = true), Screen.Recognition)) {
            assertEquals(Screen.Home, modernDockLeftDestination(route))
        }
    }

}
