# Progressive reflected backdrop — follow-up to cb7e36d

The user approved the reflected backdrop/artwork placement and requested blur that increases with distance from the sharp artwork. This patch changes only that blur behaviour and its low-resolution bitmap preparation. Presentation baseline remains the user-selected `90caa0c`; this is a forward change, not a reset.

Commit message: `feat(player): graduate reflected blur away from artwork`

## Implementation

- Same 54.5%-height artwork edge, 1.04x zoom, reflected square mapping, sharp artwork, colour saturation, reduced dimming, panel and control positions as the reviewed screenshot.
- Near the artwork edge: **8px blur**. A **45px layer** smoothly enters between **8–100dp away**. A **110px layer** smoothly enters between **100–260dp away**. Past 260dp the strongest layer fully covers the other levels.
- Distance is measured outwards from the sharp artwork's actual transformed top/bottom, rather than from the window top. Above the artwork the same distance rule provides the softer top blend.
- Smoothstep masks blend separately blurred copies of the same aligned reflected image. Masks are applied AFTER the individual blur, inside isolated offscreen layers, and never blur/capture the panel, controls or sharp image.
- This is a **three-level progressive-blur approximation**, not a continuously varying-radius convolution or refraction shader. It changes blur strength, not just darkness or coloured gradients. There are no hard blur bands; mask interpolation blends between levels.
- One 256px source decode per current/next artwork is shared across all levels. The 1600px sharp request/key and its code path are unchanged.
- Android API 31+ uses the existing androidMain RenderEffect boundary at 8/45/110px. Desktop/iOS use their existing BlurEffect boundary. These paths reuse the same prepared source bitmap across levels.
- Below Android 31, prepare three scaled resolutions from the same decoded source: divisors **4 / 12 / 24** (about **64 / 21 / 10px** for 256px artwork). High-quality upscaling plus the same distance masks produces increasing softness without unsupported RenderEffect. This remains an approximation, not equivalent Gaussian radii.
- No additional colour tint, dimming, assets, dependencies, commonMain Android APIs or per-frame image processing.

## Changed files

- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtworkBackground.kt`: shared decode/levels, progressive masks and stage composition; diagnostic profile.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleSplitBlurProfile.kt`: radii, fallback resolutions and smoothstep distance profile.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleSplitBlur.kt`: platform preparation boundary for a fallback level.
- `shared/src/{androidMain,desktopMain,iosMain}/kotlin/com/metrolist/shared/ui/apple/AppleSplitBlur.<platform>.kt`: matching actuals; old Android prepares distinct resolutions, real-blur platforms reuse the bitmap.
- `shared/src/commonTest/kotlin/com/metrolist/shared/ui/apple/AppleSplitBlurProfileTest.kt`: alpha monotonicity, blend coverage, weighted-radius monotonicity and fallback resolution regression cases.
- This report.

## Validation and limitations

Touched Kotlin syntax, whitespace, profile arithmetic and unchanged-source guards checked. Kotlin regression tests are added but NOT executed; no sandbox Gradle build or phone render/performance test. No logged phone dimensions or GPU measurements are available here. `ModernLayout` now reports the 8/45/110px profile and 0..260dp distance range; existing geometry/inset logs remain.

Multiple real-blur layers cost more GPU/offscreen memory than the previous uniform blur. No new animation/timer or repeated decode is added, but smoothness, band visibility, blur strength, readability and memory behaviour must be checked on the phone, particularly while swiping tracks. The weighted-radius regression test verifies blending arithmetic, not a claim that a Gaussian mixture has one exact effective radius.

Controls, gesture callbacks, title marquee, fonts, sliders, volume, queue/menu/download logic, fullscreen video, bottom navigation and legacy OFF are untouched. No Phase 3, boxed artwork or tap-to-expand changes. Device review is the acceptance check; no pixel-perfect claim.

## Pull, build, install, launch

Exit logcat with Control+C if needed. From the repository on the current branch:

```bash
git pull --ff-only origin arena/53e64247-metrolist && \
./gradlew :androidApp:assembleDebug && \
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk && \
adb shell am force-stop com.metrolist.music.debug.modern && \
adb shell monkey -p com.metrolist.music.debug.modern -c android.intent.category.LAUNCHER 1
```

Review the same album again before gathering more logs. No uninstall/data reset required.
