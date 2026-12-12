package com.metrolist.shared.ui.apple

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Scoped to dialogs and compact menus, not page headings or player controls. */
internal object AppleOverlayTypography {
    val Text = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light,
        fontSize = 13.sp, lineHeight = 17.sp)
    // Menus use regular body-sized type; dialog typography keeps its separately requested compact style.
    val Menu = Text.copy(fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 24.sp)
    val Title = Text.copy(fontSize = 15.sp, lineHeight = 20.sp)
}
