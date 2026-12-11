package com.metrolist.shared.ui.apple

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
    @Test
    fun fullRadiusIsACapsuleNotASquircle() {
        val outline = assertIs<Outline.Rounded>(AppleContinuousPillShape
            .createOutline(Size(240f, 52f), LayoutDirection.Ltr, Density(1f)))
        assertEquals(26f, outline.roundRect.topLeftCornerRadius.x)
        assertEquals(26f, outline.roundRect.topLeftCornerRadius.y)
        assertEquals(0f, appleCornerSmoothing(26f, 26f))
    }

    @Test
    fun smoothingRespectsAvailableSpace() {
        assertEquals(0.6f, appleCornerSmoothing(10f, 26f))
        assertEquals(0.3f, appleCornerSmoothing(20f, 26f), 0.0001f)
        assertEquals(0f, appleCornerSmoothing(0f, 26f))
        for (radius in 1..26) {
            val smoothing = appleCornerSmoothing(radius.toFloat(), 26f)
            assertTrue((1f + smoothing) * radius <= 26.001f)
        }
    }

    @Test
    fun morphCanBecomeSquareWithoutChangingTheViewport() {
        assertIs<Outline.Rectangle>(AppleContinuousCornerShape(0.dp)
            .createOutline(Size(240f, 52f), LayoutDirection.Ltr, Density(1f)))
        val shape = AppleContinuousCornerShape(10.dp).createOutline(Size(240f, 52f), LayoutDirection.Ltr, Density(1f))
        val bounds = assertIs<Outline.Generic>(shape).path.getBounds()
        assertEquals(240f, bounds.width, 0.001f)
        assertEquals(52f, bounds.height, 0.001f)
    }
}
