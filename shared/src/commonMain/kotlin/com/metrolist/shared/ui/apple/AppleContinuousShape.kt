package com.metrolist.shared.ui.apple

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.*

// Equal-radius adaptation of phamfoo/figma-squircle (MIT, Copyright 2021 Tien Pham).
// Source: https://github.com/phamfoo/figma-squircle/blob/main/src/draw.ts
// License: docs/licenses/figma-squircle-MIT.txt. Not Apple's private implementation.
val AppleContinuousPillShape: Shape = AppleContinuousCornerShape()

internal fun appleCornerSmoothing(radius: Float, budget: Float): Float =
    if (radius <= 0f) 0f else minOf(0.6f, (budget / radius - 1f).coerceAtLeast(0f))

class AppleContinuousCornerShape(private val radius: Dp? = null) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val budget = minOf(size.width, size.height).coerceAtLeast(0f) / 2f
        val r = (radius?.let { with(density) { it.toPx() } } ?: budget).coerceIn(0f, budget)
        val s = appleCornerSmoothing(r, budget)
        // Real capsules/circles saturate the radius budget: do not force a squircle into them.
        if (s == 0f) return RoundedCornerShape(with(density) { r.toDp() }).createOutline(size, layoutDirection, density)
        val p = (1f + s) * r
        val arcAngle = (PI / 2 * (1 - s)).toFloat()
        val arcLength = sin(arcAngle / 2) * r * sqrt(2f)
        val beta = (PI / 4 * s).toFloat()
        val c = r * tan(beta / 2) * cos(beta)
        val d = c * tan(beta)
        val b = (p - arcLength - c - d) / 3
        val a = 2 * b
        val path = Path()
        fun corner(origin: Offset, x: Offset, y: Offset) {
            fun point(u: Float, v: Float) = origin + x * u + y * v
            fun cubic(u1: Float, v1: Float, u2: Float, v2: Float, u3: Float, v3: Float) {
                val q = point(u1, v1); val t = point(u2, v2); val end = point(u3, v3)
                path.cubicTo(q.x, q.y, t.x, t.y, end.x, end.y)
            }
            val startX = a + b + c
            cubic(a, 0f, a + b, 0f, startX, d)
            // Circular central arc, represented by its standard tangent-matched cubic.
            val k = 4f / 3f * tan(arcAngle / 4) * r
            val endX = startX + arcLength
            val endY = d + arcLength
            cubic(startX + k * cos(beta), d + k * sin(beta),
                endX - k * sin(beta), endY - k * cos(beta), endX, endY)
            cubic(endX + d, endY + c, endX + d, endY + b + c, p, p)
        }
        path.moveTo(p, 0f); path.lineTo(size.width - p, 0f)
        corner(Offset(size.width - p, 0f), Offset(1f, 0f), Offset(0f, 1f))
        path.lineTo(size.width, size.height - p)
        corner(Offset(size.width, size.height - p), Offset(0f, 1f), Offset(-1f, 0f))
        path.lineTo(p, size.height)
        corner(Offset(p, size.height), Offset(-1f, 0f), Offset(0f, -1f))
        path.lineTo(0f, p)
        corner(Offset(0f, p), Offset(0f, -1f), Offset(1f, 0f))
        path.close()
        return Outline.Generic(path)
    }
}
