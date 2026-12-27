package com.metrolist.shared.db

import com.metrolist.shared.db.entities.ArtistEntity
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.state.backfillSubscribedArtist
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import java.nio.file.Files

class DatabaseTransactionTest {
    @Test
    fun daoCallsCommitAndRollbackTogether() =
        runBlocking {
            val path = Files.createTempFile("metrolist-transaction", ".db")
            Files.deleteIfExists(path)
            val database = getDesktopDatabaseBuilder(path.toFile()).build()
            try {
                database.withDatabaseTransaction {
                    database.dao().upsert(SongEntity(id = "committed", title = "Committed"))
                }
                assertEquals(
                    "Committed",
                    database
                        .dao()
                        .getSongById("committed")
                        ?.song
                        ?.title,
                )

                assertFailsWith<IllegalStateException> {
                    database.withDatabaseTransaction {
                        database.dao().upsert(SongEntity(id = "rolled-back", title = "Rolled back"))
                        error("rollback")
                    }
                }
                assertNull(database.dao().getSongById("rolled-back"))

                assertFailsWith<CancellationException> {
                    withContext(Job()) {
                        database.withDatabaseTransaction {
                            database.dao().upsert(SongEntity(id = "cancelled", title = "Cancelled"))
                            currentCoroutineContext().cancel()
                            currentCoroutineContext().ensureActive()
                        }
                    }
                }
                assertNull(database.dao().getSongById("cancelled"))
            } finally {
                database.close()
                Files.deleteIfExists(path)
            }
        }
    @Test
    fun onlineStarBackfillPreservesLocalMetadataAndRejectsStaleBrowse() = runBlocking {
        val path = Files.createTempFile("metrolist-artist-bookmark", ".db")
        Files.deleteIfExists(path)
        val database = getDesktopDatabaseBuilder(path.toFile()).build()
        try {
            database.dao().upsert(ArtistEntity(id = "artist", name = "Local name", thumbnailUrl = "local-thumbnail"))
            database.backfillSubscribedArtist("artist", "Online name", "online-thumbnail") { true }
            val saved = assertNotNull(database.dao().getArtistById("artist"))
            assertNotNull(saved.bookmarkedAt)
            assertEquals("Local name", saved.name)
            assertEquals("local-thumbnail", saved.thumbnailUrl)
            database.backfillSubscribedArtist("artist", "Online name", null) { true }
            assertEquals(saved.bookmarkedAt, database.dao().getArtistById("artist")?.bookmarkedAt)
            database.backfillSubscribedArtist("stale", "Stale artist", null) { false }
            assertNull(database.dao().getArtistById("stale"))
        } finally {
            database.close()
            Files.deleteIfExists(path)
        }
    }

}
