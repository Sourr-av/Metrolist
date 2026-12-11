package com.metrolist.shared.ui.apple

import android.graphics.Bitmap
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import coil3.Image
import com.metrolist.shared.ui.utils.toImageBitmap
import coil3.toBitmap

internal actual val splitBackdropBlurPath: String =
    if (Build.VERSION.SDK_INT >= 31) "android_api_${Build.VERSION.SDK_INT}:RenderEffect" else "android_api_${Build.VERSION.SDK_INT}:256_to_16px_upscale_High"

internal actual fun Modifier.splitBackdropBlur(radiusPx: Float): Modifier =
    if (Build.VERSION.SDK_INT >= 31) withSplitRenderEffect(radiusPx) else this

@RequiresApi(31)
private fun Modifier.withSplitRenderEffect(radiusPx: Float): Modifier {
    val effect = RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
    return graphicsLayer { renderEffect = effect }
}

internal actual fun prepareSplitBackdrop(image: Image): ImageBitmap {
    if (Build.VERSION.SDK_INT >= 31) return image.toImageBitmap()
    var bitmap = image.toBitmap()
    if (Build.VERSION.SDK_INT >= 26 && bitmap.config == Bitmap.Config.HARDWARE) {
        bitmap = checkNotNull(bitmap.copy(Bitmap.Config.ARGB_8888, false))
    }
    // Deliberately downsample the independently decoded 256px image to 1/16 before High filtering.
    // Never recycle Coil-owned bitmaps or mutate the full-artwork memory-cache entry.
    return Bitmap.createScaledBitmap(bitmap, (bitmap.width / 16).coerceAtLeast(1),
        (bitmap.height / 16).coerceAtLeast(1), true).asImageBitmap()
}
