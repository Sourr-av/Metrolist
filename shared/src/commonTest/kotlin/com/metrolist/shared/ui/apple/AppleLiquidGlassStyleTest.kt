package com.metrolist.shared.ui.apple

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AppleLiquidGlassStyleTest {
    @Test
    fun matchesUserDemoPresetWithLightReadabilityFrost() {
        assertEquals(4.dp, AppleLiquidGlassStyle.Frost)
        assertEquals(30.dp, AppleLiquidGlassStyle.Corner)
        assertEquals(0.25f, AppleLiquidGlassStyle.Refraction)
        assertEquals(0.25f, AppleLiquidGlassStyle.Curve)
        assertEquals(0.10f, AppleLiquidGlassStyle.Edge)
        assertEquals(1f, AppleLiquidGlassStyle.Saturation)
        assertEquals(0f, AppleLiquidGlassStyle.Dispersion)
    }

    @Test
    fun cornerRadiusIsThirtyDpClampedForShortPills() {
        val shape = AppleLiquidGlassStyle.Shape
        val large = assertIs<Outline.Rounded>(shape.createOutline(Size(240f, 80f), LayoutDirection.Ltr, Density(1f)))
        assertEquals(30f, large.roundRect.topLeftCornerRadius.x)
        val pill = assertIs<Outline.Rounded>(shape.createOutline(Size(240f, 52f), LayoutDirection.Ltr, Density(1f)))
        assertEquals(26f, pill.roundRect.topLeftCornerRadius.x)
    }
}
