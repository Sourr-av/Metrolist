package com.metrolist.android.widget

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlendMode
import android.graphics.Color
import android.graphics.HardwareRenderer
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.hardware.HardwareBuffer
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import androidx.annotation.RequiresApi
import timber.log.Timber
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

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
    val shader = RuntimeShader(TurntableLiquidShader).apply {
        // Give Liquid the entire widget backdrop in control-local coordinates. Refraction
        // can pull any record pixel into the lens, including across the circular cover edge.
        val localScale = button / (radius * 2f)
        setInputShader("content", BitmapShader(record, Shader.TileMode.DECAL, Shader.TileMode.DECAL).apply {
            setFilterMode(BitmapShader.FILTER_MODE_LINEAR)
            setLocalMatrix(Matrix().apply {
                setScale(localScale, localScale)
                postTranslate(-inset * localScale, -(record.height - inset - radius * 2f) * localScale)
            })
        })
        setFloatUniform("size", button.toFloat(), button.toFloat())
        // Liquid normalizes radii by the minimum dimension. A circle has radius 0.5.
        setFloatUniform("cornerRadii", 0.5f, 0.5f, 0.5f, 0.5f)
        setFloatUniform("refraction", TurntableGlassPreset.Refraction)
        setFloatUniform("curve", TurntableGlassPreset.Curve)
        setFloatUniform("edge", TurntableGlassPreset.Edge)
        setFloatUniform("saturation", TurntableGlassPreset.Saturation)
        setFloatUniform("dispersion", TurntableGlassPreset.Dispersion)
        setFloatUniform("contrast", 1f)
        setColorUniform("tint", Color.argb(31, 0, 0, 0))
    }
    // A software Canvas(Bitmap) cannot execute RuntimeShader. RenderNode + ImageReader
    // provides a hardware target without a window, Activity, wallpaper capture or overlay.
    val reader = ImageReader.newInstance(
        button, button, PixelFormat.RGBA_8888, 2,
        HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT,
    )
    val callbackThread = HandlerThread("Turntable shader readback")
    try {
        callbackThread.start()
        val frameAvailable = CountDownLatch(1)
        reader.setOnImageAvailableListener({ frameAvailable.countDown() }, Handler(callbackThread.looper))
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
            val result = renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw()
            val fatal = HardwareRenderer.SYNC_LOST_SURFACE_REWARD_IF_FOUND or HardwareRenderer.SYNC_CONTEXT_IS_STOPPED
            check((result and fatal) == 0) { "Turntable GPU frame failed: sync=$result" }
            // REDRAW_REQUESTED is not a rendering failure; FRAME_DROPPED can schedule a
            // later frame. Wait for the actual buffer rather than discarding valid output.
            check(frameAvailable.await(500, TimeUnit.MILLISECONDS)) { "Turntable GPU readback timed out: sync=$result" }
            val image = checkNotNull(reader.acquireLatestImage()) { "Turntable GPU image unavailable: sync=$result" }
            image.use {
                val buffer = checkNotNull(image.hardwareBuffer) { "Turntable GPU hardware buffer unavailable" }
                buffer.use {
                    val hardwareBitmap = checkNotNull(Bitmap.wrapHardwareBuffer(buffer, null)) { "Turntable GPU bitmap unavailable" }
                    try {
                        // RemoteViews needs a parcelable software bitmap; glyph drawing also needs mutability.
                        return checkNotNull(hardwareBitmap.copy(Bitmap.Config.ARGB_8888, true)) { "Turntable GPU readback failed" }.also {
                            Timber.d("Turntable Liquid GPU shader rendered %dx%d", button, button)
                        }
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
        reader.setOnImageAvailableListener(null, null)
        reader.close()
        callbackThread.quitSafely()
    }
}
