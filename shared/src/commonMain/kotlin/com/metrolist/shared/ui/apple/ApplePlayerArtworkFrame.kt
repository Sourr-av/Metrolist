package com.metrolist.shared.ui.apple

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.metrolist.shared.utils.sizedArtworkUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

internal data class PlayerArtworkFrame(val url: String, val cover: ImageBitmap, val backdrop: ImageBitmap)
internal data class PlayerArtworkLoad(val url: String?, val frame: PlayerArtworkFrame? = null, val failed: Boolean = false)

/** One 1600px source supplies both pixels and backdrop; commit only after both are ready. */
@Composable
internal fun rememberPlayerArtworkFrame(url: String?): PlayerArtworkLoad {
    val context = LocalPlatformContext.current
    val load by produceState(PlayerArtworkLoad(url), url, context) {
        value = PlayerArtworkLoad(url)
        if (url.isNullOrBlank()) return@produceState
        try {
            val frame = withContext(Dispatchers.IO) {
                val resolved = sizedArtworkUrl(url, 1600)
                val request = ImageRequest.Builder(context).data(resolved).size(1600, 1600)
                    .precision(Precision.EXACT).scale(Scale.FILL)
                    .memoryCacheKey("modern-full:$resolved:1600").build()
                val image = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image
                    ?: return@withContext null
                val cover = prepareSplitBackdrop(image)
                val side = minOf(cover.width, cover.height)
                val thumbnail = ImageBitmap(256, 256)
                Canvas(thumbnail).drawImageRect(cover,
                    IntOffset((cover.width - side) / 2, (cover.height - side) / 2), IntSize(side, side),
                    IntOffset.Zero, IntSize(256, 256), Paint().apply { filterQuality = FilterQuality.High })
                PlayerArtworkFrame(url, cover, prepareSplitBackdropLevel(thumbnail, 32))
            }
            value = PlayerArtworkLoad(url, frame, failed = frame == null)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            value = PlayerArtworkLoad(url, failed = true)
        }
    }
    return load
}

internal fun playerFrameForDisplay(url: String?, load: PlayerArtworkLoad, previous: PlayerArtworkFrame?): PlayerArtworkFrame? = when {
    url.isNullOrBlank() -> null
    load.url == url && load.failed -> null
    load.url == url && load.frame?.url == url -> load.frame
    else -> previous
}
