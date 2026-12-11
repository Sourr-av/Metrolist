package com.metrolist.shared.ui.apple

import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Original rounded 24-unit interface icons, not website favicons or copied platform glyphs. */
internal object AppleChromeIcons {
    private fun icon(name: String, data: String) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        addPath(PathParser().parsePathString(data).toNodes(), fill = null, stroke = SolidColor(Color.White),
            strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    }.build()
    val Home by lazy { icon("GlassHome", "M3.5 10.5 L10.5 4.5 Q12 3.2 13.5 4.5 L20.5 10.5 M5.5 9 V19 Q5.5 20.5 7 20.5 H10 V14 H14 V20.5 H17 Q18.5 20.5 18.5 19 V9") }
    val Library by lazy { icon("GlassLibrary", "M4 5 V20 M8 4 V20 M12 5 L17 3.8 Q18 3.5 18.3 4.5 L21 18 Q21.3 19 20.3 19.2 L16 20.2 Q15 20.4 14.8 19.4 Z") }
    val Search by lazy { icon("GlassSearch", "M16.5 9.8 A6.7 6.7 0 1 1 3.1 9.8 A6.7 6.7 0 1 1 16.5 9.8 M14.6 14.6 L21 21") }
    val Voice by lazy { icon("GlassVoice", "M9 5 A3 3 0 0 1 15 5 V11 A3 3 0 0 1 9 11 Z M6 10.5 V11 A6 6 0 0 0 18 11 V10.5 M12 17 V21 M9 21 H15") }
    val Music by lazy { icon("GlassMusic", "M10 18 V5 L20 3 V15 M10 8 L20 6 M10 18 C10 22 3 22 3 18.5 C3 15.5 10 15 10 18 M20 15 C20 19 13 19 13 15.5 C13 12.5 20 12 20 15") }
}
