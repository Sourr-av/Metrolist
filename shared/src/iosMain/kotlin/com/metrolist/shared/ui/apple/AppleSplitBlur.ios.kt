package com.metrolist.shared.ui.apple

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import coil3.Image
import com.metrolist.shared.ui.utils.toImageBitmap

internal actual val splitBackdropBlurPath: String = "skia:BlurEffect"
internal actual fun Modifier.splitBackdropBlur(radiusPx: Float): Modifier = graphicsLayer {
    renderEffect = BlurEffect(radiusX = radiusPx, radiusY = radiusPx, edgeTreatment = TileMode.Clamp)
}
internal actual fun prepareSplitBackdrop(image: Image): ImageBitmap = image.toImageBitmap()

internal actual fun prepareSplitBackdropLevel(source: ImageBitmap, divisor: Int): ImageBitmap = source
