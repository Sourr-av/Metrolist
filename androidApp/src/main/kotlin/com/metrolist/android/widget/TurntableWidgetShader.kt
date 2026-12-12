package com.metrolist.android.widget

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlendMode
import android.graphics.Color
import android.graphics.HardwareRenderer
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.hardware.HardwareBuffer
import android.media.ImageReader
import androidx.annotation.RequiresApi
import timber.log.Timber

/** RemoteViews receives a snapshot; the actual AGSL runs on our offscreen hardware canvas. */
@RequiresApi(33)
internal fun renderTurntableShader(record: Bitmap, geometry: TurntableWidgetGeometry, button: Int): Bitmap? =
    try {
        renderTurntableShaderFrame(record, geometry, button)
    } catch (error: Exception) {
        Timber.w(error, "Unable to render turntable GPU lens; using software lens")
        null
    }

@RequiresApi(33)
private fun renderTurntableShaderFrame(record: Bitmap, geometry: TurntableWidgetGeometry, button: Int): Bitmap? {
    val scale = record.width.toFloat() / geometry.sideDp
    val radius = geometry.buttonDp * scale / 2f
    val inset = geometry.buttonInsetDp * scale
    val shader = RuntimeShader(TurntableLensShader).apply {
        setInputShader("artwork", BitmapShader(record, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setFilterMode(BitmapShader.FILTER_MODE_LINEAR)
        })
        setFloatUniform("buttonSide", button.toFloat())
        setFloatUniform("recordRadius", radius)
        setFloatUniform("recordCenter", inset + radius, record.height - inset - radius)
        setFloatUniform("refraction", TurntableGlassPreset.Refraction)
        setFloatUniform("curve", TurntableGlassPreset.Curve)
        setFloatUniform("edge", TurntableGlassPreset.Edge)
    }
    // A software Canvas(Bitmap) cannot execute RuntimeShader. RenderNode + ImageReader
    // provides a hardware target without a window, Activity, wallpaper capture or overlay.
    val reader = ImageReader.newInstance(
        button, button, PixelFormat.RGBA_8888, 2,
        HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT,
    )
    try {
        val renderer = HardwareRenderer()
        val node = RenderNode("Turntable lens")
        try {
            renderer.setSurface(reader.surface)
            renderer.setOpaque(false)
            node.setPosition(0, 0, button, button)
            val canvas = node.beginRecording()
            try {
                canvas.drawColor(Color.TRANSPARENT, BlendMode.CLEAR)
                canvas.drawRect(0f, 0f, button.toFloat(), button.toFloat(), Paint().apply { this.shader = shader })
            } finally {
                node.endRecording()
            }
            renderer.setContentRoot(node)
            if (renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw() != HardwareRenderer.SYNC_OK) {
                return null
            }
            val image = reader.acquireLatestImage() ?: return null
            image.use {
                val buffer = image.hardwareBuffer ?: return null
                buffer.use {
                    val hardwareBitmap = Bitmap.wrapHardwareBuffer(buffer, null) ?: return null
                    try {
                        // RemoteViews needs a parcelable software bitmap; glyph drawing also needs mutability.
                        return hardwareBitmap.copy(Bitmap.Config.ARGB_8888, true)
                    } finally {
                        hardwareBitmap.recycle()
                    }
                }
            }
        } finally {
            renderer.destroy()
            node.discardDisplayList()
        }
    } finally {
        reader.close()
    }
}

// Fixed zero frost/dispersion and neutral saturation: one sharp, bilinearly filtered sample.
// The shader samples album pixels only. Transparent pixels still reveal the launcher normally.
private const val TurntableLensShader = """
    uniform shader artwork;
    uniform float buttonSide;
    uniform float recordRadius;
    uniform float2 recordCenter;
    uniform float refraction;
    uniform float curve;
    uniform float edge;

    half4 main(float2 position) {
        float r = buttonSide * 0.5;
        float2 n = (position - float2(r)) / r;
        float d = length(n);
        float coverage = clamp((1.0 - d) * r + 0.5, 0.0, 1.0);
        if (coverage <= 0.0) return half4(0.0);
        float lens = 1.0 - refraction * curve * (1.0 - d * d);
        half4 sampleColor = artwork.eval(recordCenter + n * recordRadius * lens);
        float rim = clamp((d - 0.88) / 0.12, 0.0, 1.0) * edge;
        float sheen = clamp(0.025 * (1.0 - n.y), 0.0, 0.05) + rim;
        half4 base = half4(sampleColor.rgb * 0.88, 0.12 + sampleColor.a * 0.88);
        return (half4(sheen) + base * (1.0 - sheen)) * coverage;
    }
"""
