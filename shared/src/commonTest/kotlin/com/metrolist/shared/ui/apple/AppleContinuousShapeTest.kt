package com.metrolist.shared.ui.apple

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AppleContinuousShapeTest {
    private fun cross(a: Offset, b: Offset) = a.x * b.y - a.y * b.x
    private fun curvature(velocity: Offset, acceleration: Offset): Float {
        val speed = velocity.getDistance()
        return cross(velocity, acceleration) / (speed * speed * speed)
    }

    @Test
    fun straightEdgeJoinsHaveZeroCurvature() {
        val p = AppleContinuousCornerControls
        val startVelocity = (p[1] - p[0]) * 3f
        val startAcceleration = (p[2] - p[1] * 2f + p[0]) * 6f
        val endVelocity = (p[6] - p[5]) * 3f
        val endAcceleration = (p[6] - p[5] * 2f + p[4]) * 6f
        assertEquals(0f, curvature(startVelocity, startAcceleration), 0.0001f)
        assertEquals(0f, curvature(endVelocity, endAcceleration), 0.0001f)
        assertTrue(startVelocity.x > 0f && startVelocity.y == 0f)
        assertTrue(endVelocity.y > 0f && endVelocity.x == 0f)
    }

    @Test
    fun twoCubicHalvesShareTangentAndCurvature() {
        val p = AppleContinuousCornerControls
        val incoming = (p[3] - p[2]) * 3f
        val outgoing = (p[4] - p[3]) * 3f
        assertEquals(incoming.x, outgoing.x, 0.0001f)
        assertEquals(incoming.y, outgoing.y, 0.0001f)
        val a = (p[3] - p[2] * 2f + p[1]) * 6f
        val b = (p[5] - p[4] * 2f + p[3]) * 6f
        assertEquals(curvature(incoming, a), curvature(outgoing, b), 0.0001f)
    }

    @Test
    fun pillAndMorphOutlinesStayInsideTheirBounds() {
        for (size in listOf(Size(240f, 52f), Size(52f, 52f), Size(52f, 120f))) {
            val outline = AppleContinuousPillShape.createOutline(size, LayoutDirection.Ltr, Density(1f))
            assertEquals(Rect(Offset.Zero, size), assertIs<Outline.Generic>(outline).path.getBounds())
        }
        assertIs<Outline.Rectangle>(AppleContinuousCornerShape(0.dp)
            .createOutline(Size(240f, 52f), LayoutDirection.Ltr, Density(1f)))
    }
}
