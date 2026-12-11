package com.metrolist.shared.ui.apple

import android.graphics.Bitmap
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import coil3.Image
import com.metrolist.shared.ui.utils.toImageBitmap

internal actual val splitBackdropBlurPath: String =
    if (Build.VERSION.SDK_INT >= 31) "android_api_${Build.VERSION.SDK_INT}:RenderEffect" else "android_api_${Build.VERSION.SDK_INT}:progressive_downsample_4_12_24_High"

internal actual fun Modifier.splitBackdropBlur(radiusPx: Float): Modifier =
    if (Build.VERSION.SDK_INT >= 31) withSplitRenderEffect(radiusPx) else this

@RequiresApi(31)
private fun Modifier.withSplitRenderEffect(radiusPx: Float): Modifier {
    val effect = RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
    return graphicsLayer { renderEffect = effect }
}

internal actual fun prepareSplitBackdrop(image: Image): ImageBitmap = image.toImageBitmap()

internal actual fun prepareSplitBackdropLevel(source: ImageBitmap, divisor: Int): ImageBitmap {
    if (Build.VERSION.SDK_INT >= 31) return source
    val bitmap = source.asAndroidBitmap()
    // Three distinct resolutions approximate increasing softness on older Android. All processing
    // happens once per source off the UI thread; never mutate/recycle Coil-owned pixels.
    return Bitmap.createScaledBitmap(bitmap, (bitmap.width / divisor).coerceAtLeast(1),
        (bitmap.height / divisor).coerceAtLeast(1), true).asImageBitmap()
}
