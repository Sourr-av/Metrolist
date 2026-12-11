package com.metrolist.shared.ui.apple

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect
import kotlin.test.assertFalse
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
    fun milkyMaterialKeepsDemoLensLightFrostAndHairline() {
        assertEquals(4.dp, AppleLiquidGlassStyle.Frost)
        assertEquals(30.dp, AppleLiquidGlassStyle.Corner)
        assertEquals(0.25f, AppleLiquidGlassStyle.Refraction)
        assertEquals(0.25f, AppleLiquidGlassStyle.Curve)
        assertEquals(0f, AppleLiquidGlassStyle.Edge)
        assertEquals(0.5.dp, AppleLiquidGlassStyle.OutlineWidth)
        assertEquals(0.16f, AppleLiquidGlassStyle.OutlineColor.alpha, 0.001f)
        assertEquals(1f, AppleLiquidGlassStyle.Saturation)
        assertEquals(0f, AppleLiquidGlassStyle.Dispersion)
        assertEquals(0.14f, AppleLiquidGlassStyle.Tint.alpha, 0.001f)
        assertEquals(1f, AppleLiquidGlassStyle.Tint.red)
        assertEquals(1f, AppleLiquidGlassStyle.Tint.green)
        assertEquals(1f, AppleLiquidGlassStyle.Tint.blue)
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
    fun customCapsuleGetsSupportedRoundedShaderShape() {
        val lens = assertIs<RoundedCornerShape>(appleLiquidLensShape(AppleContinuousPillShape))
        val outline = assertIs<Outline.Rounded>(lens.createOutline(Size(240f, 52f), LayoutDirection.Ltr, Density(1f)))
        assertEquals(26f, outline.roundRect.topLeftCornerRadius.x)
        assertEquals(CircleShape, appleLiquidLensShape(CircleShape))
        val scope = RecordingLiquidScope()
        scope.appleLiquidMaterial(AppleContinuousPillShape)
        assertIs<RoundedCornerShape>(scope.shape)
        assertEquals(0.25f, scope.refraction)
        assertEquals(0.25f, scope.curve)
    }

    @Test
    fun missingOrOffscreenSourceCannotReuseEffect() {
        val pill = Rect(20f, 600f, 300f, 656f)
        assertFalse(appleGlassSourceOverlaps(emptyList(), pill))
        assertFalse(appleGlassSourceOverlaps(listOf(Rect(0f, 0f, 400f, 500f)), pill))
        assertFalse(appleGlassSourceOverlaps(listOf(Rect.Zero), pill))
        assertFalse(appleGlassSourceOverlaps(listOf(Rect(0f, 0f, 400f, 800f)), null))
        assertTrue(appleGlassSourceOverlaps(listOf(Rect(0f, 0f, 400f, 800f)), pill))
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
