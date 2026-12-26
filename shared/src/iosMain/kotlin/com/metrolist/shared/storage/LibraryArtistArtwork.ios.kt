package com.metrolist.shared.storage

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import okio.FileSystem
import okio.Path.Companion.toPath
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
internal actual fun libraryArtistArtworkStorage(): ArtistArtworkStorage {
    val support = requireNotNull(NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).firstOrNull() as? String)
    val directory = "$support/metrolist/library-artist-artwork"
    check(NSFileManager.defaultManager.createDirectoryAtPath(directory, withIntermediateDirectories = true, attributes = null, error = null))
    check(NSURL.fileURLWithPath(directory).setResourceValue(true, NSURLIsExcludedFromBackupKey, error = null))
    return ArtistArtworkStorage(FileSystem.SYSTEM, directory.toPath())
}

internal actual fun encodeLibraryArtistImage(image: ImageBitmap): ByteArray =
    Image.makeFromBitmap(image.asSkiaBitmap()).use { encoded ->
        checkNotNull(encoded.encodeToData(EncodedImageFormat.PNG)).use { it.bytes }
    }
