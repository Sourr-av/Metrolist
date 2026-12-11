package com.metrolist.shared.api

import com.metrolist.shared.api.artwork.modernAppleArtistNamesMatch
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ModernAppleArtistNameTest {
    @Test
    fun fullNamesIgnoreCaseAndDiacritics() {
        assertTrue(modernAppleArtistNamesMatch("Ludwig Göransson", "LUDWIG GORANSSON"))
        assertTrue(modernAppleArtistNamesMatch("Ludwig Go\u0308ransson", "Ludwig Göransson"))
        assertTrue(modernAppleArtistNamesMatch("Drake", "drake"))
        assertTrue(modernAppleArtistNamesMatch("The Weeknd", "THE WEEKND"))
    }

    @Test
    fun noFuzzyOrMissingNameMatches() {
        assertFalse(modernAppleArtistNamesMatch("Drake", null))
        assertFalse(modernAppleArtistNamesMatch("", ""))
        assertFalse(modernAppleArtistNamesMatch("The Weeknd", "Weeknd"))
        assertFalse(modernAppleArtistNamesMatch("Drake", "Drake Bell"))
    }
}
