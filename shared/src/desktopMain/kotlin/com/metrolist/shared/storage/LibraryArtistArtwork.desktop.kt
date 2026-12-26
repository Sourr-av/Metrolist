package com.metrolist.shared.storage

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import com.metrolist.shared.utils.XdgUtils
import okio.FileSystem
import okio.Path.Companion.toPath
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File

internal actual fun libraryArtistArtworkStorage(): ArtistArtworkStorage = ArtistArtworkStorage(
    FileSystem.SYSTEM,
    File(XdgUtils.getXdgDataHome(), "metrolist/library-artist-artwork").absolutePath.toPath(),
)

internal actual fun encodeLibraryArtistImage(image: ImageBitmap): ByteArray =
    Image.makeFromBitmap(image.asSkiaBitmap()).use { encoded ->
        checkNotNull(encoded.encodeToData(EncodedImageFormat.PNG)).use { it.bytes }
    }
