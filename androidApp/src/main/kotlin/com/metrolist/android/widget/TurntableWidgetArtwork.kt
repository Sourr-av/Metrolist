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
import kotlin.math.abs
import kotlin.math.floor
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
    val radius = side * 0.5f - 1f
    val cx = side * 0.5f
    val cy = side * 0.5f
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

/**
 * Circular CPU specialization of Liquid 1.1.1's SDF refraction/edge lighting.
 * Portions Copyright 2025 Colin McKee, Apache-2.0; see TurntableLiquidShader.kt
 * and docs/licenses/liquid-LICENSE.txt. Keeps older Android on the same lens math.
 */
private fun renderTurntableSoftwareLens(record: Bitmap, geometry: TurntableWidgetGeometry, button: Int): Bitmap {
    val side = record.width
    val scale = side.toFloat() / geometry.sideDp
    val output = createBitmap(button, button)
    val sourcePixels = IntArray(side * side)
    record.getPixels(sourcePixels, 0, side, 0, 0, side, side)
    val pixels = IntArray(button * button)
    val r = button / 2f
    val recordRadius = geometry.buttonDp * scale / 2f
    val buttonCenterX = geometry.buttonInsetDp * scale + recordRadius
    val buttonCenterY = side - geometry.buttonInsetDp * scale - recordRadius
    val aaWidth = 1.5f / button
    val tintAlpha = 31 / 255f
    for (y in 0 until button) for (x in 0 until button) {
        val nx = (x + 0.5f - r) / r
        val ny = (y + 0.5f - r) / r
        val distance = hypot(nx, ny)
        val sdf = (distance - 1f) * 0.5f
        val coverage = 1f - turntableSmoothStep(-aaWidth * 0.5f, aaWidth * 0.5f, sdf)
        if (coverage == 0f) continue
        val normalX = if (distance > 0f) nx / distance else 0f
        val normalY = if (distance > 0f) ny / distance else 0f
        val lensDepth = 1f - (-sdf / TurntableGlassPreset.Refraction).coerceIn(0f, 1f)
        val distortion = 1f - sqrt((1f - lensDepth * lensDepth).coerceAtLeast(0f))
        val displacement = -distortion * TurntableGlassPreset.Curve * recordRadius * 2f
        val sx = buttonCenterX + nx * recordRadius
        val sy = buttonCenterY + ny * recordRadius
        var sample = turntableBilinearSample(sourcePixels, side, sx + normalX * displacement, sy + normalY * displacement)
        if (Color.alpha(sample) == 0) sample = turntableBilinearSample(sourcePixels, side, sx, sy)
        val sourceAlpha = Color.alpha(sample) / 255f
        val edgeSmooth = turntableSmoothStep(-TurntableGlassPreset.Edge, 0f, sdf)
        val light = edgeSmooth * abs(-0.15f * normalX - 0.15f * normalY)
        // No constant-alpha disk: absent scene pixels stay clear except for edge light.
        val alpha = light + sourceAlpha * (1f - light)
        if (alpha == 0f) continue
        fun channel(value: Int): Int {
            val premultiplied = value / 255f * sourceAlpha * (1f - tintAlpha)
            return (((light + premultiplied * (1f - light)) / alpha) * 255f).roundToInt().coerceIn(0, 255)
        }
        pixels[y * button + x] = Color.argb((alpha * coverage * 255f).roundToInt().coerceIn(0, 255),
            channel(Color.red(sample)), channel(Color.green(sample)), channel(Color.blue(sample)))
    }
    output.setPixels(pixels, 0, button, 0, 0, button, button)
    return output
}

private fun turntableSmoothStep(low: Float, high: Float, value: Float): Float {
    val t = ((value - low) / (high - low)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** Bilinear premultiplied sampling, with transparent pixels outside the widget scene. */
private fun turntableBilinearSample(pixels: IntArray, side: Int, x: Float, y: Float): Int {
    val left = floor(x - 0.5f).toInt()
    val top = floor(y - 0.5f).toInt()
    val fx = x - 0.5f - left
    val fy = y - 0.5f - top
    fun pixel(px: Int, py: Int): Int = if (px in 0 until side && py in 0 until side) pixels[py * side + px] else 0
    val c0 = pixel(left, top)
    val c1 = pixel(left + 1, top)
    val c2 = pixel(left, top + 1)
    val c3 = pixel(left + 1, top + 1)
    val a0 = Color.alpha(c0) / 255f * (1f - fx) * (1f - fy)
    val a1 = Color.alpha(c1) / 255f * fx * (1f - fy)
    val a2 = Color.alpha(c2) / 255f * (1f - fx) * fy
    val a3 = Color.alpha(c3) / 255f * fx * fy
    val alpha = a0 + a1 + a2 + a3
    if (alpha == 0f) return Color.TRANSPARENT
    fun channel(shift: Int): Int = ((((c0 shr shift) and 255) * a0 + ((c1 shr shift) and 255) * a1 +
        ((c2 shr shift) and 255) * a2 + ((c3 shr shift) and 255) * a3) / alpha).roundToInt().coerceIn(0, 255)
    return Color.argb((alpha * 255f).roundToInt().coerceIn(0, 255), channel(16), channel(8), channel(0))
}
