package com.metrolist.android.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.createBitmap
import com.metrolist.android.R
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Fixed requested preset. A launcher cannot host Compose Liquid or sample its wallpaper. */
internal object TurntableGlassPreset {
    const val Frost = 0f
    const val Refraction = 0.25f
    const val Curve = 0.25f
    const val Edge = 0.10f
    const val Saturation = 1f
    const val CornerDp = 30f // nominal 60dp circle; the circular outline scales with its control
    const val Dispersion = 0f
}

internal data class TurntableWidgetArtwork(val record: Bitmap, val playback: Bitmap)

/** Reserve room for responsive control images within the launcher's bitmap budget. */
internal fun turntableRecordResolution(context: Context): Int {
    val metrics = context.resources.displayMetrics
    return sqrt(metrics.widthPixels.toDouble() * metrics.heightPixels * 0.30).toInt().coerceIn(256, 1024)
}

/** Reused by every size/state in a publication, so responsive layouts share one artwork bitmap. */
internal fun renderTurntableRecord(artwork: Bitmap?, side: Int): Bitmap {
    val record = createBitmap(side, side)
    record.density = Bitmap.DENSITY_NONE
    val canvas = Canvas(record)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val radius = side * 0.49f - 1f
    val cx = side * 0.51f
    val cy = side * 0.49f
    if (artwork != null) {
        val discSide = radius * 2f
        val artScale = maxOf(discSide / artwork.width, discSide / artwork.height)
        paint.shader = BitmapShader(artwork, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply {
                setScale(artScale, artScale)
                postTranslate(cx - artwork.width * artScale / 2, cy - artwork.height * artScale / 2)
            })
        }
    } else paint.color = Color.rgb(37, 37, 39)
    canvas.drawCircle(cx, cy, radius, paint)
    paint.shader = null
    // Restrained record edge/grooves keep the album image, not a black vinyl label, dominant.
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = (side * 0.002f).coerceAtLeast(0.6f)
    paint.color = Color.argb(36, 255, 255, 255)
    canvas.drawCircle(cx, cy, radius - paint.strokeWidth, paint)
    canvas.drawCircle(cx, cy, radius * 0.96f, paint)
    paint.style = Paint.Style.FILL
    paint.color = Color.argb(180, 15, 15, 17)
    canvas.drawCircle(cx, cy, (side * 0.009f).coerceAtLeast(1f), paint)
    paint.style = Paint.Style.STROKE
    paint.color = Color.argb(100, 255, 255, 255)
    canvas.drawCircle(cx, cy, (side * 0.009f).coerceAtLeast(1f), paint)

    return record
}

/** Update-time lens rendering: no wallpaper capture, timers or live shader promises. */
internal fun renderTurntableWidgetArtwork(
    context: Context,
    record: Bitmap,
    geometry: TurntableWidgetGeometry,
    playbackRequested: Boolean,
): TurntableWidgetArtwork {
    val side = record.width
    val button = (geometry.buttonDp * context.resources.displayMetrics.density).roundToInt()
        .coerceIn(1, minOf(256, side / 4))
    val output = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        renderTurntableShader(record, geometry, button)
    } else null
    val playback = output ?: renderTurntableSoftwareLens(record, geometry, button)
    // RemoteViews wrap_content follows the bitmap's intrinsic dp size even on API 24–30.
    playback.density = (button * 160f / geometry.buttonDp).roundToInt().coerceAtLeast(1)
    val glyph = AppCompatResources.getDrawable(context,
        if (playbackRequested) R.drawable.ic_widget_pause else R.drawable.ic_widget_play)?.mutate()
    glyph?.let {
        it.setTint(Color.WHITE)
        val inset = (button * 0.27f).roundToInt()
        it.setBounds(inset, inset, button - inset, button - inset)
        it.draw(Canvas(playback))
    }
    return TurntableWidgetArtwork(record, playback)
}

private fun renderTurntableSoftwareLens(record: Bitmap, geometry: TurntableWidgetGeometry, button: Int): Bitmap {
    val side = record.width
    val scale = side.toFloat() / geometry.sideDp
    val buttonInRecord = geometry.buttonDp * scale
    val output = createBitmap(button, button)
    val sourcePixels = IntArray(side * side)
    record.getPixels(sourcePixels, 0, side, 0, 0, side, side)
    val pixels = IntArray(button * button)
    val r = button / 2f
    val recordRadius = buttonInRecord / 2f
    val buttonCenterX = geometry.buttonInsetDp * scale + recordRadius
    val buttonCenterY = side - geometry.buttonInsetDp * scale - recordRadius
    for (y in 0 until button) for (x in 0 until button) {
        val nx = (x + 0.5f - r) / r
        val ny = (y + 0.5f - r) / r
        val distance = hypot(nx, ny)
        val coverage = ((1f - distance) * r + 0.5f).coerceIn(0f, 1f)
        if (coverage == 0f) continue
        // Frost 0: sample sharp, saturation 1: keep source chroma, dispersion 0: no RGB split.
        // The local lens only refracts known album pixels; transparent regions reveal the launcher.
        val lens = 1f - TurntableGlassPreset.Refraction * TurntableGlassPreset.Curve * (1f - distance * distance)
        val sx = (buttonCenterX + nx * recordRadius * lens).roundToInt().coerceIn(0, side - 1)
        val sy = (buttonCenterY + ny * recordRadius * lens).roundToInt().coerceIn(0, side - 1)
        val sample = sourcePixels[sy * side + sx]
        val sourceAlpha = Color.alpha(sample) / 255f
        val tintAlpha = 0.12f
        val baseAlpha = tintAlpha + sourceAlpha * (1f - tintAlpha)
        val edge = ((distance - 0.88f) / 0.12f).coerceIn(0f, 1f) * TurntableGlassPreset.Edge
        val sheen = (0.025f * (1f - ny)).coerceIn(0f, 0.05f) + edge
        val alpha = sheen + baseAlpha * (1f - sheen)
        fun channel(value: Int): Int {
            val premultiplied = value / 255f * sourceAlpha * (1f - tintAlpha)
            return (((sheen + premultiplied * (1f - sheen)) / alpha) * 255f).roundToInt().coerceIn(0, 255)
        }
        pixels[y * button + x] = Color.argb((alpha * coverage * 255f).roundToInt().coerceIn(0, 255),
            channel(Color.red(sample)), channel(Color.green(sample)), channel(Color.blue(sample)))
    }
    output.setPixels(pixels, 0, button, 0, 0, button, button)
    return output
}
