/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun HomeLoadingPlaceholder(modifier: Modifier = Modifier, @Suppress("UNUSED_PARAMETER") isLandscape: Boolean = false) {
    LoadingScreen(modifier)
}
