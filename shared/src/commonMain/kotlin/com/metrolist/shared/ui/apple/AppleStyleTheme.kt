package com.metrolist.shared.ui.apple

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.sf_pro_display_bold
import com.metrolist.shared.generated.resources.sf_pro_display_medium
import com.metrolist.shared.generated.resources.sf_pro_display_regular
import com.metrolist.shared.generated.resources.sf_pro_display_semibold
import com.metrolist.shared.generated.resources.sf_pro_text_bold
import com.metrolist.shared.generated.resources.sf_pro_text_medium
import com.metrolist.shared.generated.resources.sf_pro_text_regular
import com.metrolist.shared.generated.resources.sf_pro_text_semibold
import org.jetbrains.compose.resources.Font

/** The only font-family and size policy for the opt-in modern layouts. */
object AppleStyleTypography {
    private fun usesDisplay(sizeSp: Float): Boolean = sizeSp >= 20f

    val AppleTextFamily: FontFamily
        @Composable get() = FontFamily(
            Font(Res.font.sf_pro_text_regular, FontWeight.Normal),
            Font(Res.font.sf_pro_text_medium, FontWeight.Medium),
            Font(Res.font.sf_pro_text_semibold, FontWeight.SemiBold),
            Font(Res.font.sf_pro_text_bold, FontWeight.Bold),
        )

    val AppleDisplayFamily: FontFamily
        @Composable get() = FontFamily(
            Font(Res.font.sf_pro_display_regular, FontWeight.Normal),
            Font(Res.font.sf_pro_display_medium, FontWeight.Medium),
            Font(Res.font.sf_pro_display_semibold, FontWeight.SemiBold),
            Font(Res.font.sf_pro_display_bold, FontWeight.Bold),
        )

    internal data class Styles(
        val largeTitle: TextStyle,
        val sectionTitle: TextStyle,
        val title: TextStyle,
        val subtitle: TextStyle,
        val playerTitle: TextStyle,
        val playerArtist: TextStyle,
        val playerTime: TextStyle,
        val row: TextStyle,
        val collectionSubtitle: TextStyle,
        val collectionMetadata: TextStyle,
        val collectionRow: TextStyle,
        val miniTitle: TextStyle,
        val caption: TextStyle,
        val button: TextStyle,
        val lyrics: TextStyle,
    )

    private fun styles(text: FontFamily, display: FontFamily): Styles {
        fun style(size: Int, weight: FontWeight): TextStyle = TextStyle(
            fontFamily = if (usesDisplay(size.toFloat())) display else text,
            fontSize = size.sp,
            lineHeight = (size * 1.25f).sp,
            fontWeight = weight,
            fontSynthesis = FontSynthesis.None,
            letterSpacing = if (usesDisplay(size.toFloat())) (-0.3).sp else 0.sp,
        )
        return Styles(
            largeTitle = style(34, FontWeight.Bold),
            sectionTitle = style(28, FontWeight.Bold),
            title = style(22, FontWeight.Bold),
            subtitle = style(17, FontWeight.Medium),
            playerTitle = style(22, FontWeight.SemiBold).copy(lineHeight = 26.sp),
            playerArtist = style(16, FontWeight.Normal).copy(lineHeight = 20.sp),
            playerTime = style(12, FontWeight.Normal).copy(lineHeight = 16.sp),
            row = style(17, FontWeight.Medium),
            collectionSubtitle = style(16, FontWeight.Normal),
            collectionMetadata = style(12, FontWeight.Normal),
            collectionRow = style(16, FontWeight.Normal),
            miniTitle = style(15, FontWeight.SemiBold),
            caption = style(13, FontWeight.Normal),
            button = style(16, FontWeight.SemiBold),
            lyrics = style(32, FontWeight.Bold),
        )
    }

    internal val LocalStyles = staticCompositionLocalOf<Styles> { error("Modern typography requires AppleStyleTheme") }

    @Composable
    internal fun rememberStyles(): Styles {
        val text = AppleTextFamily
        val display = AppleDisplayFamily
        return remember(text, display) { styles(text, display) }
    }

    // Dynamic lyric sizes reuse the same threshold rather than inheriting a family's old size.
    @Composable
    internal fun forSize(style: TextStyle): TextStyle {
        val displaySize = usesDisplay(style.fontSize.value)
        return style.copy(
            fontFamily = if (displaySize) LocalStyles.current.title.fontFamily else LocalStyles.current.row.fontFamily,
            letterSpacing = if (displaySize) (-0.3).sp else 0.sp,
            fontSynthesis = FontSynthesis.None,
        )
    }

    val largeTitle: TextStyle @Composable get() = LocalStyles.current.largeTitle
    val sectionTitle: TextStyle @Composable get() = LocalStyles.current.sectionTitle
    val title: TextStyle @Composable get() = LocalStyles.current.title
    val playerTitle: TextStyle @Composable get() = LocalStyles.current.playerTitle
    val playerArtist: TextStyle @Composable get() = LocalStyles.current.playerArtist
    val playerTime: TextStyle @Composable get() = LocalStyles.current.playerTime
    val subtitle: TextStyle @Composable get() = LocalStyles.current.subtitle
    val row: TextStyle @Composable get() = LocalStyles.current.row
    val collectionSubtitle: TextStyle @Composable get() = LocalStyles.current.collectionSubtitle
    val collectionMetadata: TextStyle @Composable get() = LocalStyles.current.collectionMetadata
    val collectionRow: TextStyle @Composable get() = LocalStyles.current.collectionRow
    val miniTitle: TextStyle @Composable get() = LocalStyles.current.miniTitle
    val caption: TextStyle @Composable get() = LocalStyles.current.caption
    val button: TextStyle @Composable get() = LocalStyles.current.button
    val lyrics: TextStyle @Composable get() = LocalStyles.current.lyrics
}

internal val LocalModernLyrics = staticCompositionLocalOf { false }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppleStyleTheme(content: @Composable () -> Unit) {
    val styles = AppleStyleTypography.rememberStyles()
    // Scoped only to this modern subtree, including reused text/lyrics components.
    val typography = remember(styles) {
        Typography(
            displayLarge = styles.largeTitle,
            displayMedium = styles.largeTitle,
            displaySmall = styles.lyrics,
            headlineLarge = styles.largeTitle,
            headlineMedium = styles.sectionTitle,
            headlineSmall = styles.title,
            titleLarge = styles.title,
            titleMedium = styles.subtitle,
            titleSmall = styles.miniTitle,
            bodyLarge = styles.row,
            bodyMedium = styles.row,
            bodySmall = styles.caption,
            labelLarge = styles.button,
            labelMedium = styles.caption,
            labelSmall = styles.caption,
            displayLargeEmphasized = styles.largeTitle.copy(fontWeight = FontWeight.Bold),
            displayMediumEmphasized = styles.largeTitle.copy(fontWeight = FontWeight.Bold),
            displaySmallEmphasized = styles.lyrics.copy(fontWeight = FontWeight.Bold),
            headlineLargeEmphasized = styles.largeTitle.copy(fontWeight = FontWeight.Bold),
            headlineMediumEmphasized = styles.sectionTitle.copy(fontWeight = FontWeight.Bold),
            headlineSmallEmphasized = styles.title.copy(fontWeight = FontWeight.Bold),
            titleLargeEmphasized = styles.title.copy(fontWeight = FontWeight.Bold),
            titleMediumEmphasized = styles.subtitle.copy(fontWeight = FontWeight.Bold),
            titleSmallEmphasized = styles.miniTitle.copy(fontWeight = FontWeight.Bold),
            bodyLargeEmphasized = styles.row.copy(fontWeight = FontWeight.Bold),
            bodyMediumEmphasized = styles.row.copy(fontWeight = FontWeight.Bold),
            bodySmallEmphasized = styles.caption.copy(fontWeight = FontWeight.Bold),
            labelLargeEmphasized = styles.button.copy(fontWeight = FontWeight.Bold),
            labelMediumEmphasized = styles.caption.copy(fontWeight = FontWeight.Bold),
            labelSmallEmphasized = styles.caption.copy(fontWeight = FontWeight.Bold),
        )
    }
    CompositionLocalProvider(AppleStyleTypography.LocalStyles provides styles) {
        MaterialTheme(typography = typography, content = content)
    }
}

/** Neutral, explicit paint values: no dynamic/Material palette enters the modern UI. */
internal object AppleStyleColors {
    val Text = Color.White
    val Secondary = Color.White.copy(alpha = 0.85f)
    val Muted = Color.White.copy(alpha = 0.6f)
    val Glass = Color.White.copy(alpha = 0.20f)
    val Divider = Color.White.copy(alpha = 0.12f)
    val NeutralTint = Color(0xFF242424)
    val MiniPlayer = Color(0xFF181818).copy(alpha = 0.85f)
}

internal object ApplePlayerMetrics {
    val ColumnInset = 32.dp
    val ArtworkTopGap = 40.dp // Below the actual status inset; includes the handle and its lower gap.
    // Fixed distances from the navigation-safe bottom, not from a device-specific screen height.
    val UtilityCenter = 66.dp
    val VolumeCenter = 109.dp
    val TransportCenter = 210.dp
    val SeekCenter = 315.dp
    val TitleCenter = 392.dp
    val TransportHeight = 48.dp
    val VolumeHeight = 32.dp
    val ActionsHeight = 40.dp
    val BottomPadding = UtilityCenter - ActionsHeight / 2
    val VolumeToActions = VolumeCenter - UtilityCenter - (VolumeHeight + ActionsHeight) / 2
    val TransportToVolume = TransportCenter - VolumeCenter - (TransportHeight + VolumeHeight) / 2
    // Existing seek frame is 16dp followed by a 16dp time line: seek centre is 24dp above its bottom.
    val ProgressToTransport = SeekCenter - 24.dp - TransportCenter - TransportHeight / 2
    // Natural title/artist line boxes are 26+20dp at normal font scale.
    val TitleToProgress = TitleCenter - 13.dp - 20.dp - SeekCenter - 8.dp
}

internal fun appleBackgroundColor(tint: Color): Color = lerp(tint.copy(alpha = 1f), Color.Black, 0.8f)

/** Boxed uses only a dark muted tonal gradient; neutral input stays equal-RGB at every stop. */
internal fun appleBoxedBackground(tint: Color): Brush {
    // Explicit neutral stops avoid even colour-space interpolation rounding differences in RGB.
    if (tint == AppleStyleColors.NeutralTint) {
        return Brush.verticalGradient(listOf(Color(0xFF141414), Color(0xFF0D0D0D), Color(0xFF060606)))
    }
    val muted = lerp(tint.copy(alpha = 1f), AppleStyleColors.NeutralTint, 0.80f)
    return Brush.verticalGradient(listOf(
        lerp(muted, Color.Black, 0.45f),
        lerp(muted, Color.Black, 0.65f),
        lerp(muted, Color.Black, 0.82f),
    ))
}

/** Paint-only glass, never per-button backdrop capture; shared by boxed/expanded and collections. */
internal object AppleStyleGlass {
    val PlayerFill = Color.White.copy(alpha = 0.15f)
    val ArtworkFill = Color.White.copy(alpha = 0.18f)
    val Border = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.10f)))
}

internal fun Modifier.appleGlass(shape: Shape, fill: Color = AppleStyleGlass.PlayerFill): Modifier =
    clip(shape).background(fill, shape).border(1.dp, AppleStyleGlass.Border, shape)
