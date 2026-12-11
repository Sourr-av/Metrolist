package com.metrolist.shared.ui.apple

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    @Test
    fun compactDockHeightScalesWithoutChangingNormalPlayerMetrics() {
        assertEquals(56.dp, modernNavigationDockHeight(Density(1f, 1f)))
        assertEquals(56.dp, modernNavigationDockHeight(Density(3f, 1f)))
        assertTrue(modernNavigationDockHeight(Density(3f, 2f)) >= 82.dp)
        assertEquals(68.dp, ModernDockSideInset)
    }
}
