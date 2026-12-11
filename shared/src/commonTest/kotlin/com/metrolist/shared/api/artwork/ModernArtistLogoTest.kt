package com.metrolist.shared.api.artwork

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ModernArtistLogoTest {
    // Synthetic structural fixture, not downloaded/bundled Apple artwork or a live-service assertion.
    private fun page(intentId: Long = 42, headerId: Long = 42, storefront: String = "in",
        url: String = "https://is1-ssl.mzstatic.com/image/thumb/logo/{w}x{h}{c}.{f}",
        logo: Boolean = true): String = """
        <html><script type="application/json" id="serialized-server-data">
        {"data":[{"intent":{"${'$'}kind":"ArtistDetailPageIntent","contentDescriptor":{
          "kind":"artist","identifiers":{"storeAdamID":"$intentId"},"locale":{"storefront":"$storefront"}}},
          "data":{"sections":[{"itemKind":"artistDetailHeader","items":[{
            "id":"$headerId","contentDescriptor":{"kind":"artist","identifiers":{"storeAdamID":"$headerId"}},
            "artistLogo":${if (logo) """{"cropStyle":"bb","dictionary":{"width":1200,"height":300,"url":"$url"}}""" else "null"}
          }]}]}}]}
        </script></html>
    """.trimIndent()

    @Test
    fun extractsOnlyTheSelectedArtistsHeaderPng() {
        val logo = parseModernArtistLogo(page(), 42, "in")
        assertEquals(ModernArtistLogo("https://is1-ssl.mzstatic.com/image/thumb/logo/1200x300bb.png", 1200, 300), logo)
    }

    @Test
    fun mismatchedPageHeaderOrStorefrontIsRejected() {
        assertNull(parseModernArtistLogo(page(intentId = 43), 42, "in"))
        assertNull(parseModernArtistLogo(page(headerId = 43), 42, "in"))
        assertNull(parseModernArtistLogo(page(storefront = "us"), 42, "in"))
    }

    @Test
    fun unknownSchemaAndAbsentLogoFallBackToText() {
        assertNull(parseModernArtistLogo("<html></html>", 42, "in"))
        assertNull(parseModernArtistLogo(page(logo = false), 42, "in"))
        assertNull(parseModernArtistLogo(page().replace("artistDetailHeader", "albumDetailHeader"), 42, "in"))
        assertNull(parseModernArtistLogo(page().replace("storeAdamID", "unknownId"), 42, "in"))
    }

    @Test
    fun rejectsUntrustedUrlsAndUnresolvedTemplates() {
        for (url in listOf("https://example.invalid/image/thumb/logo/{w}x{h}.{f}",
            "http://is1-ssl.mzstatic.com/image/thumb/logo/{w}x{h}.{f}",
            "https://user@is1-ssl.mzstatic.com/image/thumb/logo/{w}x{h}.{f}",
            "https://is1-ssl.mzstatic.com/image/thumb/logo/{unknown}.{f}",
            "https://is1-ssl.mzstatic.com/image/thumb/logo/{w}x{h}.jpg")) {
            assertNull(parseModernArtistLogo(page(url = url), 42, "in"), url)
        }
    }
}
