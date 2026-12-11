package com.metrolist.shared.ui.apple

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import com.metrolist.shared.ui.utils.toImageBitmap
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.metrolist.shared.utils.Logger
import com.metrolist.shared.utils.sizedArtworkUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/** Measures the existing explicit-size request; only classification state is exposed to the header. */
@Composable
internal fun AppleArtistHeroDiagnostic(artistId: String, artistName: String, originalUrl: String?): ArtistHeroStatus {
    val context = LocalPlatformContext.current
    val status by produceState(ArtistHeroStatus.Loading, context, artistId, artistName, originalUrl) {
        value = ArtistHeroStatus.Loading
        // Quote/escape metadata so even names containing line breaks produce one log line.
        fun quoted(value: String): String = "\"" + value.replace("\\", "\\\\")
            .replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\""
        val identity = "artist:hero artistId=${quoted(artistId)} artistName=${quoted(artistName)}"
        if (originalUrl.isNullOrBlank()) {
            Logger.d("ModernArtwork", "$identity hero: none")
            value = ArtistHeroStatus.NoHero
            return@produceState
        }
        val resolved = sizedArtworkUrl(originalUrl, 1600)
        val fields = "$identity original=${quoted(originalUrl)} resolved=${quoted(resolved)}"
        Logger.d("ModernArtwork", "$fields request=1600x1600 precision=EXACT key=${quoted("modern-artist:$resolved:1600")}")
        try {
            val result = withContext(Dispatchers.IO) {
                val request = ImageRequest.Builder(context)
                    .data(resolved)
                    .size(1600, 1600)
                    .precision(Precision.EXACT)
                    .scale(Scale.FILL)
                    .memoryCacheKey("modern-artist:$resolved:1600")
                    .build()
                SingletonImageLoader.get(context).execute(request)
            }
            when (result) {
                is SuccessResult -> {
                    Logger.d("ModernArtwork",
                        "$fields loaded=${quoted(result.request.data.toString())} decoded=${result.image.width}x${result.image.height}px dataSource=${result.dataSource}")
                    val measurement = withContext(Dispatchers.IO) {
                        val bitmap = result.image.toImageBitmap()
                        val pixels = IntArray(bitmap.width * bitmap.height)
                        bitmap.readPixels(pixels)
                        measureArtistPlaceholder(bitmap.width, bitmap.height) { x, y -> pixels[y * bitmap.width + x] }
                    }
                    Logger.d("ModernArtwork", "$identity distinctColours=${measurement.distinctColours} dominantShare=${measurement.dominantShare} placeholder=${measurement.placeholder}")
                    value = if (measurement.placeholder) ArtistHeroStatus.NoHero else ArtistHeroStatus.Photo
                }
                is ErrorResult -> {
                    Logger.d("ModernArtwork", "$fields loaded=${quoted(result.request.data.toString())} decoded=unavailable status=error error=${quoted(result.throwable::class.simpleName.orEmpty())} hero: none")
                    value = ArtistHeroStatus.NoHero
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Logger.d("ModernArtwork", "$fields loaded=unavailable decoded=unavailable status=error error=${quoted(error::class.simpleName.orEmpty())} hero: none")
            value = ArtistHeroStatus.NoHero
        }
    }
    return status
}
