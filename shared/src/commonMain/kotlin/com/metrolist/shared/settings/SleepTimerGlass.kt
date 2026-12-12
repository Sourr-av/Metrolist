package com.metrolist.shared.settings

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Stable keys, independent of translated button labels or timer state. */
internal enum class SleepTimerGlassElement(val label: String, val primary: Boolean = false) {
    Panel("Menu panel"), Close("Close"), Start("Start Timer", true), Cancel("Cancel Timer", true),
    Preset15("15-minute preset"), Preset30("30-minute preset"),
    Preset45("45-minute preset"), Preset60("60-minute preset"),
    EndOfSong("End of current song"), Advanced("Advanced options"), Apply("Apply time (OK)"),
    FinishSong("Finish current song"), FadeOut("Fade out"), SaveDefault("Save as default"), Reset("Reset duration");

    val defaults: GlassTuning get() = GlassTuning(
        frost = if (this == Panel) 24f else 8f,
        refraction = if (this == Panel) 0.18f else 0.10f,
        curve = if (this == Panel) 0.32f else 0.12f,
        edge = if (this == Panel) 0.16f else 0.30f,
        tint = if (this == Panel) 0.24f else if (primary) 0.08f else 0.32f,
        corner = if (this == Panel) 32f else 60f,
    )
}

@Serializable
internal data class GlassTuning(
    val frost: Float = 8f,
    val refraction: Float = 0.10f,
    val curve: Float = 0.12f,
    val edge: Float = 0.30f,
    val saturation: Float = 1f,
    val contrast: Float = 1f,
    val tint: Float = 0.32f,
    val dispersion: Float = 0f,
    val corner: Float = 60f,
)

private val TimerGlassJson = Json { ignoreUnknownKeys = true }

internal fun Settings.sleepTimerGlassPresets(): Map<String, GlassTuning> =
    runCatching { TimerGlassJson.decodeFromString<Map<String, GlassTuning>>(sleepTimerGlassJson) }.getOrDefault(emptyMap())

internal fun Settings.setSleepTimerGlass(element: SleepTimerGlassElement, tuning: GlassTuning?) {
    val presets = sleepTimerGlassPresets()
    sleepTimerGlassJson = TimerGlassJson.encodeToString(
        if (tuning == null) presets - element.name else presets + (element.name to tuning))
}
