package com.metrolist.shared.settings

import com.metrolist.shared.utils.isDesktop
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SongArtworkVideoPolicyTest {
    @Test
    fun modernMobileDisablesSongCoversWithoutDisablingArtistHeroesOrLosingLegacyPreferences() {
        val settings = Settings(MapSettings())
        settings.modernLayout = true
        settings.enableAnimatedCovers = true
        settings.hasCanvasToggle = true
        settings.playerCanvasEnabled = true
        settings.enableAppleMusicArtistImages = true
        settings.enableAppleMusicArtistVideos = true
        assertEquals(isDesktop, settings.songArtworkVideosAllowed)
        assertEquals(isDesktop, settings.isAnimatedArtworkOrCanvasEnabled)
        assertTrue(settings.enableAppleMusicArtistVideos)
        assertTrue(settings.enableAppleMusicArtistImages)
        settings.modernLayout = false
        assertTrue(settings.songArtworkVideosAllowed)
        assertTrue(settings.isAnimatedArtworkOrCanvasEnabled)
        assertTrue(settings.enableAnimatedCovers)
        assertTrue(settings.playerCanvasEnabled)
    }
}
