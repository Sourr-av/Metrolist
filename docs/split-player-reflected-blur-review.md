# Split-player follow-up: marked artwork edge and reflected blur

This revision follows the user's marked screenshot after `83a154e`. It supersedes the original split report's artwork position, background mapping, radius and overlay values. The selected presentation baseline remains `90caa0c`; no reset or history rewrite.

Commit message: `fix(player): align artwork edge and mirror stronger natural blur`

## What changed

- The visible square's bottom targets **54.5% of the actual player height**, approximating the red line in the supplied screenshot. Width still determines square size; the artwork moves down instead of being stretched vertically.
- Only **1.04x zoom**, cropping about 2% at either horizontal edge. No rounded box. A soft **32dp top blend** exposes the blurred continuation behind the status region; a **28dp non-linear bottom alpha blend** ends at the marked transition. These fades composite the sharp art over an already strongly blurred layer; they are not themselves a progressive-blur shader.
- Both sharp and low-resolution artwork now use the **same square crop, position and zoom**. The background no longer independently centre-crops the image to the whole tall window.
- Below the square, the image is **reflected vertically**. Its bottom row thus meets the same bottom row, with left/right preserved. A literal 180-degree rotation would reverse left/right too and would not generally match the edge. Mirrored tiles also extend above the sharp square to fill the top region. No new asset or dependency.
- Android API 31+ / Skia blur radius increased **50 → 90 physical px**. The pre-31 1/16 bitmap + High-filtered upscale path remains the reduced-resolution approximation; it is not a 90px Gaussian blur.
- **Removed the sampled-colour overlay**. Chromatic artwork now retains saturation 1.0 instead of 0.8. Only a mild black readability gradient remains (6%, 10%, 24% from top to bottom); the panel is reduced to **4% white + 10% black** instead of the previous 10% white + 36% sampled tint. The ruled top highlight is removed to avoid a line through the reflected transition.
- Grayscale/low-saturation artwork still uses zero-saturation, equal-RGB near-black shading (the stronger neutral-only dimming is intentional). Procedural neutral dither remains unchanged.
- Control positions, title/artist typography, marquee, callbacks, gesture attachment, sliders, volume, utility row, playback behaviour, lyrics, fullscreen video and bottom navigation are unchanged.
- The existing 1600px sharp-image request and `modern-full` memory key are unchanged. Low-resolution background decoding stays separate at about 256px, with High sampling for all reflected draws.

## Files

- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtworkBackground.kt`: placement, shared reflected mapping, stronger blur, reduced overlays and geometry diagnostics.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleSplitArtworkGeometry.kt`: shared width/height-based placement calculation, with no device-specific dp size.
- `shared/src/commonTest/kotlin/com/metrolist/shared/ui/apple/AppleSplitLayoutTest.kt`: extra geometry and reflection arithmetic regression cases.
- This report.

## Diagnostics / checks

`ModernLayout` now reports `sharpVisibleTopPx`, `sharpVisibleBottomPx`, `sharpSizeDp`, target bottom fraction, zoom and verticalMirror mapping. These are computed transformed extents. The existing `artworkBox` measurement still describes its unscaled layout frame, so those two sets of bounds intentionally differ by the 4% zoom. Existing actual window/inset and row diagnostics remain.

No actual Nord 4 readings are available in this workspace. Static arithmetic tests use synthetic sizes only; for example width 360dp / height 800dp gives size 374.4dp, top 61.6dp, bottom 436dp. These are NOT phone measurements.

Touched Kotlin syntax/whitespace and source-contract checks performed; no Gradle build, Kotlin test execution, emulator or physical-device rendering performed here. A vertically reflected source is edge-aligned mathematically; a visually invisible blurred join, readable controls with less dimming, long-title presentation and exact red-line alignment still require the user's device review. A short/landscape viewport can lack enough room to move the square down; it starts at zero rather than moving above the viewport in that case.

This is still an approximation of glass, not refraction. No pixel-perfect match or device acceptance is claimed. No boxed layout, tap-to-expand or Phase 3 changes.

## Mac build / install / launch

Exit logcat with **Control+C**, if it is running. From the repository on the current branch:

```bash
git pull --ff-only origin arena/53e64247-metrolist
./gradlew :androidApp:assembleDebug && \
  adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk && \
  adb shell am force-stop com.metrolist.music.debug.modern && \
  adb shell monkey -p com.metrolist.music.debug.modern -c android.intent.category.LAUNCHER 1
```

Stop if the pull fails; do not reset or clear app data. Review the player screenshot before collecting more logs.
