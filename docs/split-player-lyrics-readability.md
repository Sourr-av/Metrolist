# Lyrics background readability correction

Follow-up to `786aefb`. The user prefers the earlier fully blurred lyrics backdrop; the main player's latest split/glass design stays unchanged.

Commit message: `fix(lyrics): restore fully blurred readable backdrop`

## Cause

The progressive backdrop left only 8px blur across the image's centre, because its stronger stages start outside the main player's artwork square. Lyrics hide that sharp square, but had inherited the same near-clear centre and distance-based glass, making the underlying cover too recognisable behind the text.

## Correction — lyrics mode only

- Bypass the distance masks and weak/medium layers while lyrics are open. Draw one **uniform 90px blurred** reflected backdrop across the whole page, restoring the uniform-blur treatment used before the progressive player changes (`cb7e36d`).
- Below Android API 31, use the deepest existing prepared low-resolution bitmap for the full page (about 10px from a 256px square). This is a coarse-upscale fallback, not a 90px Gaussian and not an exact restoration of the historical fallback resolution.
- Use full-height readability glass: 25% black dim plus muted artwork-derived tint ramping gently from 50% to 65% over the full height, rather than starting below an invisible artwork edge. No mid-page clear region or fake artwork seam. Neutral tint stays equal-RGB.
- Keep the sharp player artwork hidden in lyrics mode. The existing small lyrics-header thumbnail remains intentionally sharp, as before.
- ModernLayout identifies `lyricsGlass` and `uniform90px` when lyrics are open, and the existing progressive player mode when closed.

Only `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtworkBackground.kt` and this report change. Lyrics text composables, fonts, scrolling, line selection, timing, offset editing, callbacks and controls are untouched. Closing lyrics returns to the existing progressive main-player background and lower-only tinted glass. No legacy OFF, bottom navigation, fullscreen video, 1600px request/key or Phase 3 changes.

## Checks / limitations

Touched Kotlin syntax/whitespace and source branch guards checked. No sandbox Gradle build or phone rendering. This restores the earlier full-blur principle, with explicit lyrics-only readability glass; it does not claim an exact historical pixel match. Final readability and colour strength require the user's device check.

## Pull / build / install / launch

Press Control+C if logcat is running. From the repository on the current branch:

```bash
git pull --ff-only origin arena/53e64247-metrolist && \
./gradlew :androidApp:assembleDebug && \
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk && \
adb shell am force-stop com.metrolist.music.debug.modern && \
adb shell monkey -p com.metrolist.music.debug.modern -c android.intent.category.LAUNCHER 1
```

Open lyrics, then close them to check both views. No logs or data reset needed initially.


## Lyrics control selected-state correction

The modern player's 40dp Lyrics utility button now renders a 16%-white circular fill and full-white 22dp glyph while `lyricsVisible` is true. When false, the fill is transparent and glyph returns to 60%-white. The selected accessibility semantics, click/long-press callbacks, press response, hit target and layout remain unchanged. This is a state fill, not an extra nested glass layer; shared menu quick-action neutral-state behavior is unaffected. Static Kotlin checks only; no build/tests. Check toggle on/off, opening Queue (which hides lyrics), track changes, and long-press lyrics options on device.

## Auto-scroll recovery button

The modern lyrics renderer now uses an independent Liquid Glass inset pill for the **Auto-scroll** affordance shown after manual scrolling. It has an SF-style downward chevron (18dp) instead of the Material Sync icon, compact regular 14.45sp menu typography, a minimum 44dp target and existing press feedback. It samples the player's passive glass source; no effect/source ancestor recursion or extra lyrics capture is introduced. Visibility guards, bottom placement, enter/exit animation, pending-seek reset and follow-playback callback are unchanged. Legacy/TV/desktop keep the original tonal button. Static checks only, no build/tests; verify manual scroll → button → playback-follow, selection mode, track changes and large fonts on device.
