package com.metrolist.shared.ui.apple

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Original 24-unit drawings; no platform glyphs or third-party path data. */
object AppleIcons {
    private fun glyph(name: String, path: String, filled: Boolean = true, width: Float = 1.6f): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString(path).toNodes(),
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()

    val Play by lazy { glyph("ModernPlay", "M7 4.5 Q7 3.5 8 4.1 L20 11.2 Q21.2 12 20 12.8 L8 19.9 Q7 20.5 7 19.5 Z") }
    val Pause by lazy { glyph("ModernPause", "M6 4 H9 Q10 4 10 5 V19 Q10 20 9 20 H6 Q5 20 5 19 V5 Q5 4 6 4 Z M15 4 H18 Q19 4 19 5 V19 Q19 20 18 20 H15 Q14 20 14 19 V5 Q14 4 15 4 Z", width = 1f) }
    val Next by lazy { glyph("ModernNext", "M2.5 5.5 L11.5 11.5 Q12.2 12 11.5 12.5 L2.5 18.5 Z M12.5 5.5 L21.5 11.5 Q22.2 12 21.5 12.5 L12.5 18.5 Z") }
    val Previous by lazy { glyph("ModernPrevious", "M21.5 5.5 L12.5 11.5 Q11.8 12 12.5 12.5 L21.5 18.5 Z M11.5 5.5 L2.5 11.5 Q1.8 12 2.5 12.5 L11.5 18.5 Z") }
    val More by lazy { glyph("ModernMore", "M5.5 12 A1.5 1.5 0 1 1 2.5 12 A1.5 1.5 0 1 1 5.5 12 Z M13.5 12 A1.5 1.5 0 1 1 10.5 12 A1.5 1.5 0 1 1 13.5 12 Z M21.5 12 A1.5 1.5 0 1 1 18.5 12 A1.5 1.5 0 1 1 21.5 12 Z", width = 0.5f) }
    private const val StarPath = "M12 2.8 L14.8 8.5 L21 9.4 L16.5 13.8 L17.6 20 L12 17.1 L6.4 20 L7.5 13.8 L3 9.4 L9.2 8.5 Z"
    val Star by lazy { glyph("ModernStarOutline", StarPath, false) }
    val StarFilled by lazy { glyph("ModernStarFilled", StarPath) }
    val Queue by lazy { glyph("ModernQueue", "M8 6 H21 M8 12 H21 M8 18 H21 M3 6 H3.2 M3 12 H3.2 M3 18 H3.2", false, 2.4f) }
    val Lyrics by lazy { glyph("ModernLyrics", "M12 18 H7 L3 21 V6 Q3 3 6 3 H18 Q21 3 21 6 V10 M7 7 H16 M7 11 H12 M19 12 V20 C19 23 14 23 14 20 C14 18 17 17.5 19 18 M19 12 L22 11 V15", false, 1.8f) }
    val Close by lazy { glyph("ModernClose", "M6 6 L18 18 M18 6 L6 18", false, 2f) }
    val Comments by lazy { glyph("ModernComments", "M6 4 H18 Q21 4 21 7 V15 Q21 18 18 18 H10 L5 21 V18 Q3 18 3 15 V7 Q3 4 6 4 Z M7 9 H17 M7 13 H14", false, 1.8f) }
    val ThumbUp by lazy { glyph("ModernThumbUp", "M8 20 H3 V10 H8 M8 10 L13 3 Q16 3 15 7 L14 10 H20 Q22 10 21 13 L19 20 H8 Z", false, 1.6f) }
    val Output by lazy { glyph("ModernOutput", "M3 10 V5 Q3 3 5 3 H20 Q22 3 22 5 V17 Q22 19 20 19 H14 M3 15 Q8 15 8 20 M3 11 Q12 11 12 20 M3 19 H3.2", false, 2f) }
    private const val SpeakerPath = "M3 9 H7 L12 5 V19 L7 15 H3 Z"
    val SpeakerLow by lazy { glyph("ModernSpeakerLow", "$SpeakerPath M16 9 Q19 12 16 15", false, 2f) }
    val SpeakerHigh by lazy { glyph("ModernSpeakerHigh", "$SpeakerPath M16 9 Q19 12 16 15 M19 5.5 Q25 12 19 18.5", false, 2f) }
    // Volume-row variants: the stroked ink spans x=0..24, matching the seek slot's outer edges.
    val VolumeLow by lazy { glyph("ModernVolumeLow", "M1 9 H7 L13 4 V20 L7 15 H1 Z M19 7 Q27 12 19 17", false, 2f) }
    val VolumeHigh by lazy { glyph("ModernVolumeHigh", "M1 9 H5 L10 4 V20 L5 15 H1 Z M14 8 Q20 12 14 16 M18 4 Q28 12 18 20", false, 2f) }
    val SpeakerMuted by lazy { glyph("ModernSpeakerMuted", "$SpeakerPath M17 9 L22 15 M22 9 L17 15", false, 2f) }
    val Shuffle by lazy { glyph("ModernShuffle", "M3 6 H5 Q8 6 11 12 T18 18 H21 M18 15 L21 18 L18 21 M3 18 H5 Q8 18 11 12 T18 6 H21 M18 3 L21 6 L18 9", false, 2f) }
    private const val RepeatPath = "M4 9 V8 Q4 5 7 5 H20 L17 2 M20 5 L17 8 M20 15 V16 Q20 19 17 19 H4 L7 16 M4 19 L7 22"
    val Repeat by lazy { glyph("ModernRepeat", RepeatPath, false, 1.8f) }
    val RepeatOne by lazy { glyph("ModernRepeatOne", "$RepeatPath M11 10 L13 9 V15 M11 15 H15", false, 1.8f) }
    val Share by lazy { glyph("ModernShare", "M8 8 H5 V21 H19 V8 H16 M12 15 V2 M8 6 L12 2 L16 6", false, 1.8f) }
    val Plus by lazy { glyph("ModernPlus", "M5 12 H19 M12 5 V19", false, 2.4f) }
    val Info by lazy { glyph("ModernInfo", "M21 12 A9 9 0 1 1 3 12 A9 9 0 1 1 21 12 Z M12 11 V17 M12 7 H12.1", false, 1.8f) }
    val ChevronBack by lazy { glyph("ModernBack", "M15 4 L7 12 L15 20", false, 2.6f) }
    val ChevronDown by lazy { glyph("ModernDown", "M5 9 L12 16 L19 9", false, 2.6f) }
    val Checkmark by lazy { glyph("ModernCheck", "M4 12 L9 17 L20 6", false, 2.6f) }
}
