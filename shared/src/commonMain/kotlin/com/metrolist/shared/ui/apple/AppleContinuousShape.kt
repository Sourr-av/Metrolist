package com.metrolist.shared.ui.apple

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

// Two symmetric cubic segments per corner. The first two controls lie on the
// straight edge (zero endpoint curvature); the mirrored midpoint has matching
// tangent and curvature. This is an original G2 construction, not Apple's private path.
internal val AppleContinuousCornerControls = listOf(
    Offset(0f, 0f), Offset(0.22f, 0f), Offset(0.41421356f, 0f),
    Offset(0.70710678f, 0.29289322f), Offset(1f, 0.58578644f),
    Offset(1f, 0.78f), Offset(1f, 1f),
)

val AppleContinuousPillShape: Shape = AppleContinuousCornerShape()

/** Null radius means half the short edge; a supplied radius also supports the sheet morph. */
class AppleContinuousCornerShape(private val radius: Dp? = null) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val limit = minOf(size.width, size.height).coerceAtLeast(0f) / 2f
        val r = (radius?.let { with(density) { it.toPx() } } ?: limit).coerceIn(0f, limit)
        if (r == 0f) return Outline.Rectangle(Rect(Offset.Zero, size))
        val path = Path()
        fun corner(origin: Offset, xAxis: Offset, yAxis: Offset) {
            fun point(index: Int): Offset {
                val p = AppleContinuousCornerControls[index]
                return origin + xAxis * (p.x * r) + yAxis * (p.y * r)
            }
            val a = point(1); val b = point(2); val c = point(3)
            val d = point(4); val e = point(5); val f = point(6)
            path.cubicTo(a.x, a.y, b.x, b.y, c.x, c.y)
            path.cubicTo(d.x, d.y, e.x, e.y, f.x, f.y)
        }
        path.moveTo(r, 0f)
        path.lineTo(size.width - r, 0f)
        corner(Offset(size.width - r, 0f), Offset(1f, 0f), Offset(0f, 1f))
        path.lineTo(size.width, size.height - r)
        corner(Offset(size.width, size.height - r), Offset(0f, 1f), Offset(-1f, 0f))
        path.lineTo(r, size.height)
        corner(Offset(r, size.height), Offset(-1f, 0f), Offset(0f, -1f))
        path.lineTo(0f, r)
        corner(Offset(0f, r), Offset(0f, -1f), Offset(1f, 0f))
        path.close()
        return Outline.Generic(path)
    }
}
