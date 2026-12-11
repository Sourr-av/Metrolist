package com.metrolist.shared.db

import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.AlbumPage
import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DownloadedAlbumLibraryTest {
    @Test
    fun completeDownloadsNeedNoBookmarkButPartialOrMissingFilesDoNotQualify() = runBlocking<Unit> {
        val directory = createTempDirectory("downloaded-album-library").toFile()
        val database = getDesktopDatabaseBuilder(File(directory, "library.db")).build()
        try {
            val artists = listOf(ArtistTiny("artist", "Artist"))
            val album = AlbumItem("offline-album", "Offline Album", null, artists, songCount = 2)
            val songs = listOf("one", "two").map { id ->
                SongItem(id, id, null, artists, AlbumTiny(album.id, album.title), 120L)
            }
            database.storeAlbumPage(AlbumPage(album, songs), hasHeaderMetadata = true)

            val stored = database.dao().storedAlbums().first().single()
            assertEquals(album.id, stored.id)
            assertNull(stored.album.bookmarkedAt)
            assertNull(stored.album.likedDate)
            assertNull(stored.album.inLibrary)

            // These IDs represent files already validated by the platform's AudioCacheManager.
            assertEquals(emptyList(), database.dao().downloadedCollectionKeys(emptyList()).first())
            assertEquals(emptyList(), database.dao().downloadedCollectionKeys(listOf("one")).first())
            assertEquals(listOf("album:${album.id}"), database.dao().downloadedCollectionKeys(listOf("one", "two")).first())
            // Metadata alone (or ordinary stream caching) must not put an album in Downloads.
            assertTrue(database.dao().downloadedCollectionKeys().first().isEmpty())
            // The same stored ordered tracks feed the offline album screen without network lookup.
            assertEquals(songs.map { it.id }, database.loadOfflineAlbum(album.id, setOf("one", "two"))?.songs?.map { it.id })
        } finally {
            database.close()
            directory.deleteRecursively()
        }
    }
}
