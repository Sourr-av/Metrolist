package com.metrolist.shared.ui.apple

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import io.github.fletchmckee.liquid.LiquidScope
import kotlin.test.assertTrue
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
    fun sharedMaterialKeepsCircleOutlineAndRequestedPreset() {
        val scope = RecordingLiquidScope()
        scope.appleLiquidMaterial(CircleShape)
        assertEquals(CircleShape, scope.shape)
        assertEquals(AppleLiquidGlassStyle.Frost, scope.frost)
        assertEquals(AppleLiquidGlassStyle.Refraction, scope.refraction)
        assertEquals(AppleLiquidGlassStyle.Curve, scope.curve)
        assertEquals(AppleLiquidGlassStyle.Edge, scope.edge)
        assertEquals(AppleLiquidGlassStyle.Dispersion, scope.dispersion)
        assertEquals(AppleLiquidGlassStyle.Saturation, scope.saturation)
        assertEquals(1f, scope.contrast)
        assertTrue(scope.tint.alpha < 1f)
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

private class RecordingLiquidScope : LiquidScope {
    override var refraction = 0f
    override var curve = 0f
    override var edge = 0f
    override var tint = Color.Unspecified
    override var saturation = 0f
    override var dispersion = 0f
    override var contrast = 0f
    override var frost: Dp = 0.dp
    override var shape: Shape = CircleShape
}
