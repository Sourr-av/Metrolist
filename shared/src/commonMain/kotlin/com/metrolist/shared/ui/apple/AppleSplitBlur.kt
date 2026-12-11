package com.metrolist.shared.ui.apple

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import coil3.Image

/** Only the low-resolution backdrop uses this platform boundary; never the 1600px hero. */
internal expect val splitBackdropBlurPath: String
internal expect fun Modifier.splitBackdropBlur(radiusPx: Float): Modifier
internal expect fun prepareSplitBackdrop(image: Image): ImageBitmap
