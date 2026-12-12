package com.metrolist.shared.ui.haptics

import androidx.compose.runtime.Composable

// App feedback is silent. Android navigation and the keyboard retain their own system haptics.
private val noHaptics: (HapticEvent) -> Unit = { }

@Composable
internal actual fun rememberPlatformHaptics(): (HapticEvent) -> Unit = noHaptics
