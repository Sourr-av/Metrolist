package com.metrolist.shared.ui.apple

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.shared.settings.GlassTuning
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.SleepTimerGlassElement
import com.metrolist.shared.settings.setSleepTimerGlass
import com.metrolist.shared.settings.sleepTimerGlassPresets

@Composable
internal fun rememberSleepTimerGlassTuning(element: SleepTimerGlassElement): GlassTuning {
    val settings = Settings.shared
    val raw = settings.sleepTimerGlassJson
    val presets = remember(raw) { settings.sleepTimerGlassPresets() }
    return presets[element.name] ?: element.defaults
}

@Composable
internal fun AppleSleepTimerGlassSettings(onChanged: () -> Unit) {
    val settings = Settings.shared
    var selected by rememberSaveable { mutableStateOf(SleepTimerGlassElement.Panel.name) }
    var choosing by remember { mutableStateOf(false) }
    val element = SleepTimerGlassElement.entries.firstOrNull { it.name == selected } ?: SleepTimerGlassElement.Panel
    val tuning = rememberSleepTimerGlassTuning(element)
    fun update(value: GlassTuning) {
        settings.setSleepTimerGlass(element, value)
        onChanged()
    }
    Spacer(Modifier.height(20.dp))
    Text("Sleep Timer Liquid Glass", style = MaterialTheme.typography.titleMedium)
    Text("Tune the menu panel and every glass button independently, including each minute preset and advanced action. Changes are saved automatically and do not affect other menus or dialogs.",
        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
    Box {
        ApplePressTextButton(onClick = { choosing = true }) { Text("Element: ${element.label} ▾") }
        DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
            SleepTimerGlassElement.entries.forEach { target ->
                DropdownMenuItem(text = { Text(if (target == element) "✓ ${target.label}" else target.label) },
                    onClick = { selected = target.name; choosing = false })
            }
        }
    }
    AppleLiquidGlassPreview(sleepTimerElement = element)
    Text("Preview uses this element's material over a scrollable sample background, not a running timer. Tint is white for Start/Cancel and black for the other surfaces. Corner changes the selected surface's shape. On unsupported devices the readability fallback is retained. The ruler and number fields are not glass.",
        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
    TimerGlassSlider("Timer frost", tuning.frost, 0f..40f, "dp", onChanged = { update(tuning.copy(frost = it)) })
    TimerGlassSlider("Timer refraction", tuning.refraction, 0f..1f, "", onChanged = { update(tuning.copy(refraction = it)) })
    TimerGlassSlider("Timer curve", tuning.curve, 0f..1f, "", onChanged = { update(tuning.copy(curve = it)) })
    TimerGlassSlider("Timer edge", tuning.edge, 0f..1f, "", onChanged = { update(tuning.copy(edge = it)) })
    TimerGlassSlider("Timer saturation", tuning.saturation, 0f..2f, "", onChanged = { update(tuning.copy(saturation = it)) })
    TimerGlassSlider("Timer contrast", tuning.contrast, 0f..2f, "", onChanged = { update(tuning.copy(contrast = it)) })
    TimerGlassSlider("Timer tint", tuning.tint, 0f..1f, "", onChanged = { update(tuning.copy(tint = it)) })
    TimerGlassSlider("Timer dispersion", tuning.dispersion, 0f..1f, "", onChanged = { update(tuning.copy(dispersion = it)) })
    TimerGlassSlider("Timer corner", tuning.corner, 0f..60f, "dp", onChanged = { update(tuning.copy(corner = it)) })
    ApplePressTextButton(onClick = { settings.setSleepTimerGlass(element, null); onChanged() }) {
        Text("Reset ${element.label} glass")
    }
    ApplePressTextButton(onClick = { settings.sleepTimerGlassJson = "{}"; onChanged() }) {
        Text("Reset all Sleep Timer glass")
    }
}

/** Shared slider renderer; the settings owner writes the selected element only. */
@Composable
private fun TimerGlassSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, unit: String,
    onChanged: (Float) -> Unit) {
    GlassSlider(label, value, range, unit, changed = {}, update = onChanged)
}
