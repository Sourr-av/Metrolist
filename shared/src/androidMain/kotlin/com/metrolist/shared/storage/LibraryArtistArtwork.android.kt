package com.metrolist.shared.storage

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import com.metrolist.shared.youtube.playback.AndroidContextProvider
import okio.FileSystem
import okio.Path.Companion.toPath
import java.io.ByteArrayOutputStream
import java.io.File

internal actual fun libraryArtistArtworkStorage(): ArtistArtworkStorage = ArtistArtworkStorage(
    FileSystem.SYSTEM,
    File(AndroidContextProvider.applicationContext.noBackupFilesDir, "library-artist-artwork").absolutePath.toPath(),
)

internal actual fun encodeLibraryArtistImage(image: ImageBitmap): ByteArray = ByteArrayOutputStream().use { output ->
    check(image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, output))
    output.toByteArray()
}
