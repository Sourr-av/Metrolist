package com.metrolist.shared.ui.apple

internal data class SplitBlurStage(
    val radiusPx: Float,
    val fallbackDivisor: Int,
    val fadeStartDp: Float,
    val fadeEndDp: Float,
)

/** Same reflected image at each level; only the blur changes with distance from its sharp edges. */
internal val SplitBlurStages = listOf(
    SplitBlurStage(radiusPx = 8f, fallbackDivisor = 4, fadeStartDp = 0f, fadeEndDp = 0f),
    SplitBlurStage(radiusPx = 45f, fallbackDivisor = 12, fadeStartDp = 8f, fadeEndDp = 100f),
    SplitBlurStage(radiusPx = 110f, fallbackDivisor = 24, fadeStartDp = 100f, fadeEndDp = 260f),
)

internal fun splitBlurStageAlpha(stage: SplitBlurStage, distanceDp: Float): Float {
    if (stage.fadeEndDp == 0f) return 1f
    val t = ((distanceDp - stage.fadeStartDp) / (stage.fadeEndDp - stage.fadeStartDp)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
