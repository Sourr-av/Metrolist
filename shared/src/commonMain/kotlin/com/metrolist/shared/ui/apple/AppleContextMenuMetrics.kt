package com.metrolist.shared.ui.apple

import androidx.compose.ui.unit.dp

/** Observed iOS 27 geometry, not a public UIKit sizing contract. See docs/apple-context-menu-research.md. */
internal object AppleContextMenuMetrics {
    val Width = 250.dp
    val Corner = 32.dp
    val RowHeight = 42.dp
    val VerticalInset = 10.dp
    val LabelInset = 28.dp
    val ScreenMargin = 16.dp
    val AnchorGap = 16.dp
}
