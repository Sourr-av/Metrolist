package com.metrolist.shared.ui.apple

import androidx.compose.ui.unit.dp

/** iPhone-reference proportions, uniformly reduced at the user's request. */
internal object AppleContextMenuMetrics {
    const val Scale = 0.85f
    val Width = 250.dp * Scale
    // Account popup is narrower only; it shares the same row heights and typography.
    val ProfileWidth = 210.dp * Scale
    val Corner = 32.dp * Scale
    // Fixed viewport gutter: even a partially scrolled highlight cannot touch the glass rim.
    val HighlightInset = 6.dp * Scale
    val HighlightCorner = Corner - HighlightInset
    val RowHeight = 42.dp * Scale
    val IconRowHeight = 76.dp * Scale
    val RowCorner = 14.dp * Scale
    val RowPadding = 9.dp * Scale
    val VerticalInset = 10.dp * Scale
    val LabelInset = 28.dp * Scale
    val IconSize = 24.dp * Scale
    val IconGap = 12.dp * Scale
    val SectionInset = 24.dp * Scale
    val QuickInset = 10.dp * Scale
    val QuickPadding = 12.dp * Scale
    val QuickSidePadding = 2.dp * Scale
    val QuickGap = 6.dp * Scale
    val QuickIconSize = 20.dp * Scale
    val Shadow = 16.dp * Scale
    val DividerThickness = 0.5.dp * Scale
    // Placement clearance is independent of the content's visual scale.
    val ScreenMargin = 16.dp
    val AnchorGap = 6.dp
}
