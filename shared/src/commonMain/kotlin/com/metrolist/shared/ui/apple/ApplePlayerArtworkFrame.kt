package com.metrolist.shared.ui.apple

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import coil3.Image
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.metrolist.shared.utils.artworkCacheCandidates
import com.metrolist.shared.utils.cachedArtworkPreview
import com.metrolist.shared.utils.sizedArtworkUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal data class PlayerArtworkFrame(val url: String, val cover: ImageBitmap, val backdrop: ImageBitmap)
internal data class PlayerArtworkLoad(val url: String?, val frame: PlayerArtworkFrame? = null, val failed: Boolean = false)

internal fun playerArtworkCanPublish(requestedUrl: String, candidateUrl: String, currentQuality: Int, candidateQuality: Int): Boolean =
    requestedUrl == candidateUrl && candidateQuality >= currentQuality

/** Every quality level supplies a matching sharp/soft pair; never mix tracks or block on HD. */
private fun playerArtworkFrame(url: String, image: Image): PlayerArtworkFrame {
    val cover = prepareSplitBackdrop(image)
    val side = minOf(cover.width, cover.height)
    val thumbnail = ImageBitmap(256, 256)
    Canvas(thumbnail).drawImageRect(cover,
        IntOffset((cover.width - side) / 2, (cover.height - side) / 2), IntSize(side, side),
        IntOffset.Zero, IntSize(256, 256), Paint().apply { filterQuality = FilterQuality.High })
    return PlayerArtworkFrame(url, cover, prepareSplitBackdropLevel(thumbnail, 32))
}

/** Cache/queue-sized image first; 1600px is an independent, bounded quality upgrade. */
@Composable
internal fun rememberPlayerArtworkFrame(url: String?, allowNetwork: Boolean = true): PlayerArtworkLoad {
    val context = LocalPlatformContext.current
    val load by produceState(PlayerArtworkLoad(url), url, context, allowNetwork) {
        value = PlayerArtworkLoad(url)
        if (url.isNullOrBlank()) return@produceState
        val loader = SingletonImageLoader.get(context)
        var quality = 0
        suspend fun publish(frame: PlayerArtworkFrame?, candidateQuality: Int) {
            currentCoroutineContext().ensureActive()
            if (frame != null && playerArtworkCanPublish(url, frame.url, quality, candidateQuality)) {
                quality = candidateQuality
                value = PlayerArtworkLoad(url, frame)
            }
        }
        suspend fun execute(request: ImageRequest): PlayerArtworkFrame? = try {
            withContext(Dispatchers.IO) {
                val image = (loader.execute(request) as? SuccessResult)?.image ?: return@withContext null
                playerArtworkFrame(url, image)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        coroutineScope {
            val previewJob = launch {
                // Reuse the thumbnail already showing in Queue, without source verification/network.
                val memoryImage = loader.cachedArtworkPreview(url)?.second?.image
                val memoryFrame = try {
                    memoryImage?.let { withContext(Dispatchers.IO) { playerArtworkFrame(url, it) } }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) { null }
                if (memoryFrame != null) {
                    publish(memoryFrame, 1)
                    return@launch
                }
                val candidates = (listOf(sizedArtworkUrl(url, 256), url) + artworkCacheCandidates(url, 1)).distinct()
                val cached = withTimeoutOrNull(1500) {
                    var found: PlayerArtworkFrame? = null
                    for (candidate in candidates) {
                        val request = ImageRequest.Builder(context).data(candidate).size(512, 512)
                            .memoryCacheKey("modern-player-preview:$candidate:512")
                            .networkCachePolicy(CachePolicy.DISABLED).build()
                        found = execute(request)
                        if (found != null) break
                    }
                    found
                }
                if (cached != null) {
                    publish(cached, 1)
                } else if (allowNetwork) {
                    val candidate = sizedArtworkUrl(url, 256)
                    val preview = withTimeoutOrNull(4000) {
                        execute(ImageRequest.Builder(context).data(candidate).size(512, 512)
                            .memoryCacheKey("modern-player-preview:$candidate:512").build())
                    }
                    publish(preview, 1)
                }
            }
            if (allowNetwork) launch {
                val resolved = sizedArtworkUrl(url, 1600)
                val highResolution = withTimeoutOrNull(8000) {
                    execute(ImageRequest.Builder(context).data(resolved).size(1600, 1600)
                        .precision(Precision.EXACT).scale(Scale.FILL)
                        .memoryCacheKey("modern-full:$resolved:1600").build())
                }
                publish(highResolution, 2)
                if (highResolution != null) previewJob.cancel()
            }
        }
        if (value.frame == null) value = PlayerArtworkLoad(url, failed = true)
    }
    // produceState retains its old value until the new effect starts. Do not leak that frame.
    return load.takeIf { it.url == url } ?: PlayerArtworkLoad(url)
}

internal fun playerFrameForDisplay(url: String?, load: PlayerArtworkLoad, previous: PlayerArtworkFrame?): PlayerArtworkFrame? = when {
    url.isNullOrBlank() -> null
    load.url == url && load.frame?.url == url -> load.frame
    load.url == url && load.failed -> null
    else -> previous?.takeIf { it.url == url }
}
