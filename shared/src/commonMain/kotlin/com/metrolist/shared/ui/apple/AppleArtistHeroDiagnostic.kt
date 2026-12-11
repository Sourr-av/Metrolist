package com.metrolist.shared.ui.apple

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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

/** Measurement only: does not draw, feed a preview, or change the existing artist header request. */
@Composable
internal fun AppleArtistHeroDiagnostic(artistId: String, artistName: String, originalUrl: String?) {
    val context = LocalPlatformContext.current
    LaunchedEffect(context, artistId, artistName, originalUrl) {
        // Quote/escape metadata so even names containing line breaks produce one log line.
        fun quoted(value: String): String = "\"" + value.replace("\\", "\\\\")
            .replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\""
        val identity = "artist:hero artistId=${quoted(artistId)} artistName=${quoted(artistName)}"
        if (originalUrl.isNullOrBlank()) {
            Logger.d("ModernArtwork", "$identity hero: none")
            return@LaunchedEffect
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
                is SuccessResult -> Logger.d("ModernArtwork",
                    "$fields loaded=${quoted(result.request.data.toString())} decoded=${result.image.width}x${result.image.height}px dataSource=${result.dataSource}")
                is ErrorResult -> Logger.d("ModernArtwork",
                    "$fields loaded=${quoted(result.request.data.toString())} decoded=unavailable status=error error=${quoted(result.throwable::class.simpleName.orEmpty())}")
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Logger.d("ModernArtwork", "$fields loaded=unavailable decoded=unavailable status=error error=${quoted(error::class.simpleName.orEmpty())}")
        }
    }
}
