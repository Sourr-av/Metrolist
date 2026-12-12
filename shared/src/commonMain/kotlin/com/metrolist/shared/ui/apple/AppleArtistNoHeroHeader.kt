package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Phase 3A-1 only. No image, artwork-derived colour, avatar, or invented metadata. */
@Composable
internal fun AppleArtistNoHeroHeader(title: String, modifier: Modifier, titleModifier: Modifier) {
    Box(modifier.background(Brush.verticalGradient(listOf(Color(0xFF181818), Color(0xFF080808)))),
        contentAlignment = Alignment.BottomStart) {
        Text(title, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp).then(titleModifier).appleButtonGlassSource(),
            style = AppleStyleTypography.rememberStyles().title, color = Color.White)
    }
}
