package com.metrolist.shared.storage

import androidx.compose.ui.graphics.ImageBitmap
import com.metrolist.shared.api.artwork.modernAppleArtistName
import com.metrolist.shared.db.MusicDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.Path
import org.koin.mp.KoinPlatform
import kotlin.uuid.Uuid

internal data class ArtistArtworkStorage(val fileSystem: FileSystem, val directory: Path)
internal expect fun libraryArtistArtworkStorage(): ArtistArtworkStorage
internal expect fun encodeLibraryArtistImage(image: ImageBitmap): ByteArray

@Serializable
internal data class SavedArtistArtwork(
    val sourceId: String,
    val name: String,
    val country: String,
    val language: String,
    val appleArtistId: Long,
    val storefront: String,
    val generation: String,
    val photoWidth: Int,
    val photoHeight: Int,
    val wordmarkWidth: Int = 0,
    val wordmarkHeight: Int = 0,
    val portraitAvailable: Boolean = false,
)

internal enum class ArtistRetentionResult { STORED, ALREADY_STORED, NOT_STARRED, INVALID_METADATA, PHOTO_TOO_LARGE, ENCODE_FAILED, WRITE_FAILED }

internal data class LibraryArtistImages(
    val metadata: SavedArtistArtwork,
    val photo: Path,
    val wordmark: Path?,
    val portrait: Path? = null,
)

/** Library-owned files, not an evictable Coil cache. All file work stays off the UI thread. */
internal object LibraryArtistArtwork {
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writes = Semaphore(1)
    private val json = Json { ignoreUnknownKeys = true }
    private const val MAX_IMAGE_BYTES = 64L * 1024 * 1024
    private val generationPattern = Regex("[0-9a-fA-F-]{36}")

    private suspend fun subscribed(sourceId: String): Boolean =
        KoinPlatform.getKoinOrNull()?.getOrNull<MusicDatabase>()?.dao()?.getArtistById(sourceId)?.bookmarkedAt != null

    private fun directory(storage: ArtistArtworkStorage, sourceId: String): Path =
        storage.directory / sourceId.encodeUtf8().sha256().hex()

    private fun variant(name: String, country: String, language: String): String =
        listOf(modernAppleArtistName(name), country, language).joinToString("\u0000").encodeUtf8().sha256().hex()

    suspend fun read(sourceId: String, name: String, country: String, language: String): LibraryArtistImages? =
        withContext(Dispatchers.IO) {
            try {
                mutex.withLock {
                    val storage = libraryArtistArtworkStorage()
                    if (!subscribed(sourceId)) {
                        storage.fileSystem.deleteRecursively(directory(storage, sourceId), mustExist = false)
                        return@withLock null
                    }
                    readLocked(storage, sourceId, name, country, language)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }

    private fun readLocked(storage: ArtistArtworkStorage, sourceId: String, name: String, country: String, language: String): LibraryArtistImages? {
        val fs = storage.fileSystem
        val directory = directory(storage, sourceId)
        val variant = variant(name, country, language)
        val manifest = directory / "$variant.json"
        if ((fs.metadataOrNull(manifest)?.size ?: 0) !in 1..65_536L) return null
        val saved = json.decodeFromString<SavedArtistArtwork>(fs.read(manifest) { readUtf8() })
        if (saved.sourceId != sourceId || saved.name != modernAppleArtistName(name) || saved.country != country ||
            saved.language != language || saved.appleArtistId <= 0 || !generationPattern.matches(saved.generation) ||
            !Regex("[a-z]{2}").matches(saved.storefront) || saved.photoWidth !in 1..16384 || saved.photoHeight !in 1..16384) return null
        val prefix = "$variant-${saved.generation}"
        val photo = directory / "$prefix-photo.png"
        if ((fs.metadataOrNull(photo)?.size ?: 0) !in 1..MAX_IMAGE_BYTES) return null
        val wordmark = (directory / "$prefix-wordmark.png").takeIf {
            saved.wordmarkWidth > 0 && saved.wordmarkHeight > 0 && (fs.metadataOrNull(it)?.size ?: 0) in 1..MAX_IMAGE_BYTES
        }
        val portrait = (directory / "$prefix-portrait.png").takeIf {
            saved.portraitAvailable && (fs.metadataOrNull(it)?.size ?: 0) in 1..1_048_576L
        }
        return LibraryArtistImages(saved, photo, wordmark, portrait)
    }

    // Retention outlives the page, so leaving immediately after starring does not cancel the write.
    fun retain(sourceId: String, name: String, country: String, language: String,
        appleArtistId: Long, storefront: String, photo: ImageBitmap, wordmark: ImageBitmap?) = scope.async {
        writes.withPermit { save(sourceId, name, country, language, appleArtistId, storefront, photo, wordmark) }
    }

    private suspend fun save(sourceId: String, name: String, country: String, language: String,
        appleArtistId: Long, storefront: String, photo: ImageBitmap, wordmark: ImageBitmap?) = withContext(Dispatchers.IO) {
        var failure = ArtistRetentionResult.ENCODE_FAILED
        try {
            if (appleArtistId <= 0 || photo.width !in 1..16384 || photo.height !in 1..16384 ||
                !Regex("[a-z]{2}").matches(storefront)) return@withContext ArtistRetentionResult.INVALID_METADATA
            if (!subscribed(sourceId)) return@withContext ArtistRetentionResult.NOT_STARRED
            val storage = libraryArtistArtworkStorage()
            val cached = mutex.withLock {
                try { readLocked(storage, sourceId, name, country, language) } catch (_: Exception) { null }
            }
            if (cached != null && (wordmark == null || cached.wordmark != null)) return@withContext ArtistRetentionResult.ALREADY_STORED
            // PNG encoding must not block another artist's local-cache read or an unstar cleanup.
            val photoBytes = encodeLibraryArtistImage(photo)
            if (photoBytes.size.toLong() !in 1..MAX_IMAGE_BYTES) return@withContext ArtistRetentionResult.PHOTO_TOO_LARGE
            val wordmarkBytes = try {
                wordmark?.let(::encodeLibraryArtistImage)?.takeIf { it.size.toLong() in 1..MAX_IMAGE_BYTES }
            } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { null }
            val portraitBytes = try { encodeLibraryArtistImage(prepareArtistPortrait(photo)) }
                catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { null }
            currentCoroutineContext().ensureActive()
            failure = ArtistRetentionResult.WRITE_FAILED
            mutex.withLock {
                // The library/cache may have changed while encoding. Never recreate an unstarred pin.
                if (!subscribed(sourceId)) return@withLock ArtistRetentionResult.NOT_STARRED
                val existing = try { readLocked(storage, sourceId, name, country, language) } catch (_: Exception) { null }
                if (existing != null && (wordmark == null || existing.wordmark != null)) return@withLock ArtistRetentionResult.ALREADY_STORED
                val fs = storage.fileSystem
                val directory = directory(storage, sourceId)
                fs.createDirectories(directory)
                val variant = variant(name, country, language)
                val generation = Uuid.random().toString()
                val prefix = "$variant-$generation"
                val photoPath = directory / "$prefix-photo.png"
                val wordmarkPath = directory / "$prefix-wordmark.png"
                val portraitPath = directory / "$prefix-portrait.png"
                val temporary = directory / "$prefix.json.tmp"
                var committed = false
                try {
                    fs.write(photoPath) { write(photoBytes) }
                    wordmarkBytes?.let { bytes -> fs.write(wordmarkPath) { write(bytes) } }
                    portraitBytes?.let { bytes -> fs.write(portraitPath) { write(bytes) } }
                    val saved = SavedArtistArtwork(sourceId, modernAppleArtistName(name), country, language, appleArtistId,
                        storefront, generation, photo.width, photo.height,
                        if (wordmarkBytes != null) wordmark?.width ?: 0 else 0,
                        if (wordmarkBytes != null) wordmark?.height ?: 0 else 0, portraitAvailable = portraitBytes != null)
                    fs.write(temporary) { writeUtf8(json.encodeToString(SavedArtistArtwork.serializer(), saved)) }
                    currentCoroutineContext().ensureActive()
                    if (!subscribed(sourceId)) return@withLock ArtistRetentionResult.NOT_STARRED
                    fs.atomicMove(temporary, directory / "$variant.json")
                    committed = true
                    // Only the manifest's complete generation is ever readable.
                    existing?.let {
                        fs.delete(it.photo, mustExist = false)
                        it.wordmark?.let { path -> fs.delete(path, mustExist = false) }
                        it.portrait?.let { path -> fs.delete(path, mustExist = false) }
                    }
                    ArtistRetentionResult.STORED
                } finally {
                    fs.delete(temporary, mustExist = false)
                    if (!committed) {
                        fs.delete(photoPath, mustExist = false)
                        fs.delete(wordmarkPath, mustExist = false)
                        fs.delete(portraitPath, mustExist = false)
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Report a safe failure code; never expose file paths or exception messages.
            failure
        }
    }

    /** Repair only the failed optional asset. Never discard a readable hero/portrait. */
    suspend fun removeWordmark(images: LibraryArtistImages) = withContext(Dispatchers.IO) {
        try {
            mutex.withLock {
                val saved = images.metadata
                val storage = libraryArtistArtworkStorage()
                val current = readLocked(storage, saved.sourceId, saved.name, saved.country, saved.language) ?: return@withLock
                if (current.metadata.generation != saved.generation) return@withLock
                val fs = storage.fileSystem
                val directory = directory(storage, saved.sourceId)
                val variant = variant(saved.name, saved.country, saved.language)
                val temporary = directory / "$variant-wordmark-repair.tmp"
                try {
                    val repaired = current.metadata.copy(wordmarkWidth = 0, wordmarkHeight = 0)
                    fs.write(temporary) { writeUtf8(json.encodeToString(SavedArtistArtwork.serializer(), repaired)) }
                    fs.atomicMove(temporary, directory / "$variant.json")
                    current.wordmark?.let { fs.delete(it, mustExist = false) }
                } finally { fs.delete(temporary, mustExist = false) }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A later visit may retry; failure must not delete the full generation.
        }
    }

    suspend fun remove(sourceId: String) = withContext(Dispatchers.IO) {
        try {
            mutex.withLock {
                val storage = libraryArtistArtworkStorage()
                storage.fileSystem.deleteRecursively(directory(storage, sourceId), mustExist = false)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A failed cleanup is retried when this unstarred artist is next opened.
        }
    }
}
