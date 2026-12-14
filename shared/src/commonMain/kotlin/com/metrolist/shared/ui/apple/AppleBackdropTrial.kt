package com.metrolist.shared.ui.apple

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

/** Set by the Android host before composition, never persisted into the user's glass settings. */
object AppleBackdropTrial {
    var enabled: Boolean = false
}

/** The default build has no Backdrop dependency. Its source-set implementation returns null. */
internal interface AppleTrialBackdrop {
    fun capture(modifier: Modifier): Modifier
    fun effect(modifier: Modifier, shape: () -> Shape): Modifier

    @Composable
    fun pressResponse(source: MutableInteractionSource, enabled: Boolean): Modifier
}

@Composable
internal fun Modifier.appleDockPressResponse(source: MutableInteractionSource, enabled: Boolean): Modifier {
    val trial = LocalAppleGlassBackdrop.current?.trial
    return if (trial != null) then(trial.pressResponse(source, enabled))
    else applePressResponse(source, enabled = enabled)
}
