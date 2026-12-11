package com.metrolist.shared.ui.apple

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppleSplitBlurProfileTest {
    @Test
    fun strongerLevelsEnterSmoothlyAndMonotonically() {
        for (stage in SplitBlurStages.drop(1)) {
            assertEquals(0f, splitBlurStageAlpha(stage, 0f))
            assertEquals(0f, splitBlurStageAlpha(stage, stage.fadeStartDp))
            assertEquals(0.5f, splitBlurStageAlpha(stage, (stage.fadeStartDp + stage.fadeEndDp) / 2), 0.0001f)
            assertEquals(1f, splitBlurStageAlpha(stage, stage.fadeEndDp))
            var previous = 0f
            for (distance in 0..400) {
                val alpha = splitBlurStageAlpha(stage, distance.toFloat())
                assertTrue(alpha in previous..1f)
                previous = alpha
            }
        }
    }

    @Test
    fun blendAlwaysCoversBackdropAndBecomesSofterWithDistance() {
        var previousRadius = 0f
        for (distance in 0..400) {
            val middle = splitBlurStageAlpha(SplitBlurStages[1], distance.toFloat())
            val far = splitBlurStageAlpha(SplitBlurStages[2], distance.toFloat())
            val weights = listOf((1 - middle) * (1 - far), middle * (1 - far), far)
            assertEquals(1f, weights.sum(), 0.0001f)
            val weightedRadius = weights.zip(SplitBlurStages).sumOf { (weight, stage) ->
                (weight * stage.radiusPx).toDouble()
            }.toFloat()
            assertTrue(weightedRadius >= previousRadius - 0.0001f)
            previousRadius = weightedRadius
        }
        assertEquals(110f, previousRadius)
    }

    @Test
    fun fallbackResolutionsDecreaseAsBlurIncreases() {
        val widths = SplitBlurStages.map { 256 / it.fallbackDivisor }
        assertEquals(listOf(64, 21, 10), widths)
        assertTrue(widths.zipWithNext().all { (near, far) -> near > far })
    }
}
