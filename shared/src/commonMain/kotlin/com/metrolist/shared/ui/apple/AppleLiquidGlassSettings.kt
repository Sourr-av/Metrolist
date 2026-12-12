package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.settings.SleepTimerGlassElement
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.menu.MediaMenuModel
import com.metrolist.shared.ui.apple.symbols.SfSymbolVectors
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** Uses the production glass renderer and independent sibling source/effect nodes. */
@Composable
internal fun AppleLiquidGlassSettings(onChanged: () -> Unit) {
    val settings = Settings.shared
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        ApplePressTextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Liquid Glass · Hide controls" else "Liquid Glass · Preview and sliders") }
        if (!expanded) return@Column
        Text("Scroll the preview behind the pills. This preset controls ordinary glass; menus have independent controls below.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
        AppleLiquidGlassPreview()
        Text("Full refraction requires Android 13+. Older devices use the supported blur/tint fallback.",
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
        GlassSlider("Frost", settings.liquidGlassFrost, 0f..40f, "dp", onChanged) { settings.liquidGlassFrost = it }
        GlassSlider("Refraction", settings.liquidGlassRefraction, 0f..1f, "", onChanged) { settings.liquidGlassRefraction = it }
        GlassSlider("Curve", settings.liquidGlassCurve, 0f..1f, "", onChanged) { settings.liquidGlassCurve = it }
        GlassSlider("Edge", settings.liquidGlassEdge, 0f..1f, "", onChanged) { settings.liquidGlassEdge = it }
        GlassSlider("Saturation", settings.liquidGlassSaturation, 0f..2f, "", onChanged) { settings.liquidGlassSaturation = it }
        Text("Corner adjusts the preview and default glass surfaces; circular buttons and fixed capsule outlines keep their shape.",
            style = MaterialTheme.typography.bodySmall)
        GlassSlider("Corner", settings.liquidGlassCorner, 0f..60f, "dp", onChanged) { settings.liquidGlassCorner = it }
        GlassSlider("Dispersion", settings.liquidGlassDispersion, 0f..1f, "", onChanged) { settings.liquidGlassDispersion = it }
        ApplePressTextButton(onClick = {
            settings.liquidGlassFrost = 0f; settings.liquidGlassRefraction = 0.25f
            settings.liquidGlassCurve = 0.25f; settings.liquidGlassEdge = 0.10f
            settings.liquidGlassSaturation = 1f; settings.liquidGlassCorner = 30f
            settings.liquidGlassDispersion = 0f; onChanged()
        }) { Text("Reset original preset") }
        Spacer(Modifier.height(20.dp))
        Text("Menu Liquid Glass", style = MaterialTheme.typography.titleMedium)
        Text("Separate material for song, artist and profile menus. These sliders do not change player buttons, dialogs or the Search backdrop.",
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
        AppleLiquidGlassPreview(menu = true)
        Text("Frost is Gaussian blur strength in dp. Tint darkens the menu face; lower values reveal more of the page. Fixed menu size, spacing and highlight clearance are preserved.",
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
        GlassSlider("Menu frost", settings.menuGlassFrost, 0f..40f, "dp", onChanged) { settings.menuGlassFrost = it }
        GlassSlider("Menu refraction", settings.menuGlassRefraction, 0f..1f, "", onChanged) { settings.menuGlassRefraction = it }
        GlassSlider("Menu curve", settings.menuGlassCurve, 0f..1f, "", onChanged) { settings.menuGlassCurve = it }
        GlassSlider("Menu edge", settings.menuGlassEdge, 0f..1f, "", onChanged) { settings.menuGlassEdge = it }
        GlassSlider("Menu saturation", settings.menuGlassSaturation, 0f..2f, "", onChanged) { settings.menuGlassSaturation = it }
        GlassSlider("Menu contrast", settings.menuGlassContrast, 0f..2f, "", onChanged) { settings.menuGlassContrast = it }
        GlassSlider("Menu tint", settings.menuGlassTint, 0f..1f, "", onChanged) { settings.menuGlassTint = it }
        GlassSlider("Menu dispersion", settings.menuGlassDispersion, 0f..1f, "", onChanged) { settings.menuGlassDispersion = it }
        ApplePressTextButton(onClick = {
            settings.menuGlassFrost = 8.17f; settings.menuGlassRefraction = 0.18f
            settings.menuGlassCurve = 0.32f; settings.menuGlassEdge = 0.16f
            settings.menuGlassSaturation = 0.68f; settings.menuGlassContrast = 0.60f
            settings.menuGlassTint = 0.55f; settings.menuGlassDispersion = 0f
            onChanged()
        }) { Text("Reset menu preset") }
        AppleSleepTimerGlassSettings(onChanged)
    }
}

@Composable
internal fun GlassSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, unit: String,
    changed: () -> Unit, update: (Float) -> Unit) {
    Column {
        Text("$label  ${((value * 100).roundToInt() / 100f)}$unit", style = MaterialTheme.typography.labelLarge)
        Slider(value = value.coerceIn(range.start, range.endInclusive), valueRange = range,
            modifier = Modifier.semantics { contentDescription = label },
            onValueChange = { update(it); changed() })
    }
}

@Composable
internal fun AppleLiquidGlassPreview(menu: Boolean = false, sleepTimerElement: SleepTimerGlassElement? = null) {
    val scene = rememberAppleGlassBackdrop()
    val palette = listOf(Color(0xFFF3F0DF), Color(0xFF102230), Color(0xFF7EB5CA), Color(0xFFE38C5B), Color.White, Color.Black)
    AppleStyleTheme {
        Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black)) {
            // Only the scrolled background is sampled. Neither pill is a source for itself.
            LazyColumn(Modifier.fillMaxSize().appleGlassSource(scene), contentPadding = PaddingValues(bottom = 90.dp)) {
                items((0..17).toList()) { index ->
                    val base = palette[index % palette.size]
                    Box(Modifier.fillMaxWidth().height(112.dp)
                        .background(Brush.horizontalGradient(listOf(base, palette[(index + 1) % palette.size])))) {
                        Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically) {
                            repeat(5) { Box(Modifier.size(32.dp).background(if (index % 2 == 0) Color.Black else Color.White,
                                RoundedCornerShape(8.dp))) }
                        }
                    }
                }
            }
            CompositionLocalProvider(LocalAppleGlassBackdrop provides scene) {
                if (sleepTimerElement != null) {
                    val tuning = rememberSleepTimerGlassTuning(sleepTimerElement)
                    val panel = sleepTimerElement == SleepTimerGlassElement.Panel
                    AppleGlassSurface(Modifier.align(Alignment.Center).padding(16.dp).fillMaxWidth()
                        .height(if (panel) 144.dp else 48.dp),
                        shape = RoundedCornerShape(tuning.corner.coerceIn(0f, 60f).dp), glassTuning = tuning,
                        material = if (panel) AppleGlassMaterial.Panel else if (sleepTimerElement.primary)
                            AppleGlassMaterial.PrimaryInsetAction else AppleGlassMaterial.InsetAction) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(sleepTimerElement.label, style = AppleOverlayTypography.Text,
                                color = if (sleepTimerElement.primary) Color(0xFFFF9F0A) else Color.White)
                        }
                    }
                } else if (menu) {
                    val credits = PlayerMenuAction(AppleIcons.Info, stringResource(Res.string.song_credits), onClick = {})
                    val model = MediaMenuModel(title = "", subtitle = null, thumbnail = null,
                        quickActions = listOf(
                            PlayerMenuAction(AppleIcons.ThumbUp, stringResource(Res.string.action_like), onClick = {}),
                            PlayerMenuAction(SfSymbolVectors.TextLineFirstAndArrowtriangleForward, stringResource(Res.string.play_next), onClick = {})),
                        topContextActions = listOf(credits),
                        contextActions = listOf(credits,
                            PlayerMenuAction(AppleIcons.Share, stringResource(Res.string.share), onClick = {}),
                            PlayerMenuAction(AppleIcons.Download, stringResource(Res.string.action_download), onClick = {})))
                    AppleContextMenuSurface(Modifier.align(Alignment.Center).widthIn(max = AppleContextMenuMetrics.Width)
                        .fillMaxWidth().padding(horizontal = 4.dp)) { AppleContextMenuContent(model) }
                } else Row(Modifier.align(Alignment.Center).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppleGlassSurface(Modifier.weight(1f).height(56.dp)) {
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center) {
                            Icon(AppleIcons.Play, null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("Play", style = AppleStyleTypography.button, color = Color.White)
                        }
                    }
                    AppleGlassSurface(Modifier.size(56.dp)) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(AppleIcons.Star, "Favorite", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
