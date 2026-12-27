package com.metrolist.shared.storage

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.metrolist.shared.api.artwork.ArtistArtworkResult
import com.metrolist.shared.api.artwork.ModernArtistPhotoLookup
import com.metrolist.shared.api.artwork.isTrustedAnimatedArtworkUrl
import com.metrolist.shared.api.artwork.modernAppleArtistName
import com.metrolist.shared.api.artwork.modernAppleArtistNamesMatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.encodeUtf8
import okio.Path
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** A display-sized copy only. Full-quality library heroes are stored separately. */
internal fun prepareArtistPortrait(photo: ImageBitmap): ImageBitmap {
    val side = minOf(photo.width, photo.height)
    val result = ImageBitmap(256, 256)
    Canvas(result).drawImageRect(photo,
        IntOffset((photo.width - side) / 2, (photo.height - side) / 2), IntSize(side, side),
        IntOffset.Zero, IntSize(256, 256), Paint().apply { filterQuality = FilterQuality.High })
    return result
}

@Serializable
internal data class ResolvedArtistArtwork(
    val sourceId: String,
    val sourceName: String,
    val country: String,
    val language: String,
    val appleId: Long,
    val appleName: String,
    val photoUrl: String,
    val profileUrl: String?,
    val width: Int,
    val height: Int,
    val savedAt: Long,
    val portraitGeneration: String? = null,
) {
    fun lookup() = ModernArtistPhotoLookup(
        artwork = ArtistArtworkResult(photoUrl, null, appleId, appleName, width, height,
            videoStatus = "disabled", profileImageUrl = profileUrl),
        appleArtistId = appleId, storefront = country, stage = "persistent_identity",
        reason = "metadata_loaded", resolution = "persistent_identity", cacheHit = true,
    )
}

/** Bounded, expiring verified mappings and tiny portraits. Never stores video URLs or credentials. */
internal object ResolvedArtistArtworkStore {
    private val mutex = Mutex()
    private val memory = MutableStateFlow<Map<String, ResolvedArtistArtwork>>(emptyMap())
    private val epoch = MutableStateFlow(0L)
    private val json = Json { ignoreUnknownKeys = true }
    private const val MAX_ENTRIES = 200
    private const val LIFETIME = 30L * 24 * 60 * 60 * 1000
    val revision: Long get() = epoch.value

    private fun key(id: String, name: String, country: String, language: String) =
        listOf(id, modernAppleArtistName(name), country, language).joinToString("\u0000").encodeUtf8().sha256().hex()

    private fun valid(value: ResolvedArtistArtwork, id: String, name: String, country: String, language: String): Boolean =
        value.sourceId == id && value.sourceName == modernAppleArtistName(name) &&
            value.country == country && value.language == language && Regex("[a-z]{2}").matches(country) &&
            value.appleId > 0 && modernAppleArtistNamesMatch(name, value.appleName) &&
            value.width in 1..16384 && value.height in 1..16384 && isTrustedAnimatedArtworkUrl(value.photoUrl) &&
            (value.profileUrl == null || isTrustedAnimatedArtworkUrl(value.profileUrl)) &&
            (value.portraitGeneration == null || Regex("[0-9a-fA-F-]{36}").matches(value.portraitGeneration)) &&
            Clock.System.now().toEpochMilliseconds() - value.savedAt in 0 until LIFETIME

    private fun directory() = libraryArtistArtworkStorage().directory / "resolved-v1"
    private fun portrait(value: ResolvedArtistArtwork): Path? = value.portraitGeneration?.let {
        directory() / "${key(value.sourceId, value.sourceName, value.country, value.language)}-$it.png"
    }

    fun peek(id: String, name: String, country: String, language: String): ResolvedArtistArtwork? =
        memory.value[key(id, name, country, language)]?.takeIf { valid(it, id, name, country, language) }

    fun portraitPath(value: ResolvedArtistArtwork): String? = portrait(value)?.toString()

    suspend fun read(id: String, name: String, country: String, language: String): ResolvedArtistArtwork? = withContext(Dispatchers.IO) {
        mutex.withLock { readLocked(id, name, country, language) }
    }

    private fun readLocked(id: String, name: String, country: String, language: String): ResolvedArtistArtwork? {
        peek(id, name, country, language)?.let { return it }
        return try {
            val fs = libraryArtistArtworkStorage().fileSystem
            val path = directory() / "${key(id, name, country, language)}.json"
            if ((fs.metadataOrNull(path)?.size ?: 0) !in 1..65_536L) return null
            val saved = json.decodeFromString<ResolvedArtistArtwork>(fs.read(path) { readUtf8() })
                .takeIf { valid(it, id, name, country, language) } ?: return null
            val checked = if (portrait(saved)?.let { (fs.metadataOrNull(it)?.size ?: 0) in 1..1_048_576L } == true) saved
                else saved.copy(portraitGeneration = null)
            remember(key(id, name, country, language), checked)
            checked
        } catch (_: Exception) { null }
    }

    private fun remember(key: String, value: ResolvedArtistArtwork) {
        memory.value = (memory.value - key + (key to value)).entries.toList().takeLast(MAX_ENTRIES).associate { it.toPair() }
    }

    suspend fun save(id: String, name: String, country: String, language: String, lookup: ModernArtistPhotoLookup, revision: Long) {
        val art = lookup.artwork ?: return
        val record = ResolvedArtistArtwork(id, modernAppleArtistName(name), country, language,
            art.appleArtistId ?: return, art.appleArtistName ?: return, art.imageUrl ?: return,
            art.profileImageUrl, art.imageWidth ?: return, art.imageHeight ?: return, Clock.System.now().toEpochMilliseconds())
        if (id.isBlank() || !valid(record, id, name, country, language)) return
        withContext(Dispatchers.IO) {
            mutex.withLock {
                if (revision != epoch.value) return@withLock
                try {
                    val old = readLocked(id, name, country, language)
                    publish(record.copy(portraitGeneration = old?.takeIf { it.appleId == record.appleId }?.portraitGeneration))
                    if (old?.appleId != record.appleId) portrait(old ?: record)?.let { libraryArtistArtworkStorage().fileSystem.delete(it, false) }
                } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { /* Optional cache. */ }
            }
        }
    }

    suspend fun savePortrait(id: String, name: String, country: String, language: String, appleId: Long, photo: ImageBitmap): String? =
        withContext(Dispatchers.IO) {
            val revision = epoch.value
            val existing = read(id, name, country, language)
            if (existing?.appleId == appleId && existing.portraitGeneration != null) return@withContext portraitPath(existing)
            val bytes = try { encodeLibraryArtistImage(prepareArtistPortrait(photo)) }
                catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { return@withContext null }
            if (bytes.size !in 1..1_048_576) return@withContext null
            mutex.withLock {
                if (revision != epoch.value) return@withLock null
                val old = readLocked(id, name, country, language)?.takeIf { it.appleId == appleId } ?: return@withLock null
                val next = old.copy(portraitGeneration = Uuid.random().toString())
                val fs = libraryArtistArtworkStorage().fileSystem
                val path = portrait(next) ?: return@withLock null
                try {
                    fs.createDirectories(directory())
                    fs.write(path) { write(bytes) }
                    publish(next)
                    try { portrait(old)?.let { fs.delete(it, false) } } catch (_: Exception) { /* Orphan cleanup is optional. */ }
                    path.toString()
                } catch (cancelled: CancellationException) {
                    fs.delete(path, false)
                    throw cancelled
                } catch (_: Exception) {
                    fs.delete(path, false)
                    null
                }
            }
        }

    private fun publish(value: ResolvedArtistArtwork) {
        val fs = libraryArtistArtworkStorage().fileSystem
        val key = key(value.sourceId, value.sourceName, value.country, value.language)
        fs.createDirectories(directory())
        val target = directory() / "$key.json"
        val temporary = directory() / "$key.tmp"
        try {
            fs.write(temporary) { writeUtf8(json.encodeToString(ResolvedArtistArtwork.serializer(), value)) }
            fs.atomicMove(temporary, target)
            remember(key, value)
        } finally { fs.delete(temporary, false) }
        try {
            val manifests = fs.list(directory()).filter { it.name.endsWith(".json") }
                .sortedBy { fs.metadataOrNull(it)?.lastModifiedAtMillis ?: 0 }
            for (expired in manifests.take((manifests.size - MAX_ENTRIES).coerceAtLeast(0))) {
                val prefix = expired.name.removeSuffix(".json")
                fs.list(directory()).filter { it.name.startsWith("$prefix-") && it.name.endsWith(".png") }.forEach { fs.delete(it, false) }
                fs.delete(expired, false)
                memory.value = memory.value - prefix
            }
        } catch (_: Exception) { /* A cleanup failure must not invalidate a committed entry. */ }
    }

    suspend fun invalidate(id: String, name: String, country: String, language: String, photoUrl: String?) = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val old = readLocked(id, name, country, language) ?: return@withLock
                if (old.photoUrl != photoUrl) return@withLock
                val key = key(id, name, country, language)
                memory.value = memory.value - key
                val fs = libraryArtistArtworkStorage().fileSystem
                fs.delete(directory() / "$key.json", false)
                portrait(old)?.let { fs.delete(it, false) }
            } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { /* Optional cache. */ }
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        mutex.withLock {
            epoch.value++
            memory.value = emptyMap()
            libraryArtistArtworkStorage().fileSystem.deleteRecursively(directory(), false)
        }
    }
}
