package com.metrolist.shared.ui.apple

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Scoped to dialogs and compact menus, not page headings or player controls. */
internal object AppleOverlayTypography {
    val Text = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light,
        fontSize = 13.sp, lineHeight = 17.sp)
    // iPhone screenshot-scaled menu type; dialog typography remains independently scoped.
    val Menu = Text.copy(fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 22.sp)
    val MenuCaption = Menu.copy(fontSize = 13.sp, lineHeight = 17.sp)
    val Title = Text.copy(fontSize = 15.sp, lineHeight = 20.sp)
}
