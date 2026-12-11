# Player reflection artefacts — follow-up to 9d45ac3

The user's new screenshots explicitly request player corrections. Artist Phase 3 remains at audit-only; no artist implementation or other-screen change is included.

Commit message: `fix(player): preserve reflection colour and soften artwork joins`

## 1. Neutral tint must not desaturate the reflection

The backdrop draw previously applied a zero-saturation ColorMatrix whenever the sampled glass seed equalled NeutralTint. That seed can be neutral for dark images with coloured details, palette-scoring fallback, sampling failure, or the initial pending sample. Consequently, a black glass classification could incorrectly turn a coloured reflection into grayscale.

Removed the backdrop colour filter and its neutral parameter entirely. Reflected artwork now always retains its source colours. A genuinely grayscale source stays grayscale naturally. Glass tint classification/colour and its gradual opacity remain separate and unchanged; a neutral glass tint is still neutral, with no synthetic blue fallback. Existing fully blurred lyrics/readability-glass behaviour is retained.

## 2. Top join

The old top alpha blend was 32dp with two intermediate stops at 15% and 85% opacity. It is now a **64dp nominal blend** using **17 smoothstep samples** from transparent to opaque, with gentle endpoint slopes. The bottom retains its 28dp nominal extent but uses the same smoothstep sampling. Geometry remains at the same 54.5% bottom target and 1.04x zoom; no source-image shift or control movement.

The existing 1.04x transform scales those nominal blend dimensions too. The low-resolution blurred and high-resolution sharp versions can still differ in detail/encoding; the purpose is to make the transition less ruled, not to claim mathematically identical images or an invisible seam on every cover.

## 3. Grid pattern

Removed the deterministic **32x32 repeated black/white dither texture** and its shader. The renderer no longer paints a periodic noise tile onto the glass. This removes a plausible source of the repeated grid visible over otherwise smooth areas. It does not prove that every GPU/resampling artefact is eliminated; if a grid remains after this build, device testing must distinguish that from the removed texture. Removing dither can expose tonal banding on some displays; no replacement repeating texture is added.

## Files

- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtworkBackground.kt`: source-colour reflection, updated edge blend, removal of periodic noise, corrected diagnostics.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtworkEdgeMask.kt`: pure smoothstep edge-mask stop generation.
- `shared/src/commonTest/kotlin/com/metrolist/shared/ui/apple/AppleArtworkEdgeMaskTest.kt`: endpoint, monotonicity, centre-opacity and gentle-slope regression cases.
- This report.

## Scope / checks

No changes to the 1600px full-artwork helper, URL rewrite/cache key, geometry calculation, transport/volume/seek/utility layout, fonts, callbacks, playback/slider logic, mini player, Home, artist code, legacy OFF or platform blur actuals. The main progressive blur radii and fully blurred lyrics branch remain unchanged. Glass tint still belongs to the glass.

Kotlin syntax/whitespace, mask arithmetic and source-scope guards checked. Kotlin tests added but not executed; no sandbox Gradle build, phone render, GPU profiling or actual device readings. Device review remains the acceptance check. No pixel-perfect or guaranteed seam/grid elimination claim.

`ModernLayout` now labels `neutralGlass`, `reflectionColour=unaltered` and `dither=off` to distinguish source-image treatment from glass classification.

## Pull / build / install / launch

Press Control+C if logcat is running. From the repository on the current branch:

```bash
git pull --ff-only origin arena/53e64247-metrolist && \
./gradlew :androidApp:assembleDebug && \
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk && \
adb shell am force-stop com.metrolist.music.debug.modern && \
adb shell monkey -p com.metrolist.music.debug.modern -c android.intent.category.LAUNCHER 1
```

Check the same three covers and confirm lyrics remain readable. No logs, uninstall or data clearing needed for the initial check.
