package com.metrolist.shared.ui.apple

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

class AppleTypographyPolicyTest {
    private val styles = AppleStyleTypography.styles(FontFamily.Serif, FontFamily.SansSerif)

    @Test
    fun bodyAndMiniPlayerUseLighterRealWeightRequests() {
        assertEquals(FontWeight.Normal, styles.row.fontWeight)
        assertEquals(FontWeight.Medium, styles.miniTitle.fontWeight)
        assertEquals(FontWeight.Bold, styles.title.fontWeight)
        assertEquals(FontWeight.Bold, styles.largeTitle.fontWeight)
        assertEquals(FontWeight.SemiBold, styles.button.fontWeight)
    }

    @Test
    fun familiesTrackingAndNoSynthesisPolicyRemainIntact() {
        for (style in listOf(styles.row, styles.miniTitle, styles.caption, styles.button)) {
            assertEquals(FontFamily.Serif, style.fontFamily)
            assertEquals(0.sp, style.letterSpacing)
            assertEquals(FontSynthesis.None, style.fontSynthesis)
        }
        for (style in listOf(styles.title, styles.largeTitle, styles.sectionTitle, styles.playerTitle, styles.lyrics)) {
            assertEquals(FontFamily.SansSerif, style.fontFamily)
            assertEquals((-0.3).sp, style.letterSpacing)
            assertEquals(FontSynthesis.None, style.fontSynthesis)
        }
    }
}
