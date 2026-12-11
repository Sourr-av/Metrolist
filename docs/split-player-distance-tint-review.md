# Distance tint — follow-up to c3aa325

User request: retain the improved reflected/progressive blur, but gradually tint it farther away so the lower backdrop looks less like a reflection.

Commit message: `fix(player): fade distant reflections into muted artwork tint`

## Change

A paint-only overlay uses the same distance from the sharp artwork edges as the progressive blur. It is transparent at the join and for the first **24dp**, then smoothly increases to **82% opacity at 300dp**. It remains at that strength beyond 300dp. The top extension uses the same distance rule, but its shorter distance normally keeps the tint light.

The overlay colour comes from the existing sampled artwork seed, mixed 80% toward neutral #181818 and then 55% toward black. Thus distant reflected shapes and bright repeated colours fade into a dark, muted album tone rather than staying a recognisable second image. Grayscale/low-saturation sampling retains an explicit equal-RGB #0D0D0D overlay, with no blue/navy fallback.

The previous mild black readability dimming remains. No strong colour wash is applied at the artwork join. The dither is drawn after the new overlay to help keep the dark gradient smooth. This adds a cached gradient paint only: no new blur layer, image decode, per-frame processing or dependency.

## Scope / files

- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleSplitTint.kt`: distance profile and dark muted artwork-derived colour.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtworkBackground.kt`: overlay before the sharp artwork/panel/controls; updated ModernLayout diagnostics.
- `shared/src/commonTest/kotlin/com/metrolist/shared/ui/apple/AppleSplitTintTest.kt`: opacity profile and neutral/source-colour tests.
- This report.

Sharp artwork placement/zoom, 1600px request/key, progressive blur stages, reflected mapping, saturation, panel, fonts, control positions and callbacks are unchanged. Modern OFF, all host screens, slider logic, bottom navigation and fullscreen-video logic are untouched. No boxed layout, tap-to-expand or Phase 3 changes.

## Verification / limitations

Touched Kotlin syntax/whitespace, opacity arithmetic and unchanged-source guards checked. Kotlin tests added but not run. No Gradle build or phone render validation in this sandbox. ModernLayout reports tint colour, start/end distances and maximum opacity; actual phone readings are unavailable here.

Opacity/colour and perceived reflection suppression need device review. Some diffuse reflected texture is intentionally retained, rather than replacing the lower background with an opaque flat fill. This remains an approximation of glass, not refraction or a pixel-perfect claim.

## Pull / build / install / launch

If logcat is running, press Control+C first. From the repo on the current branch:

```bash
git pull --ff-only origin arena/53e64247-metrolist && \
./gradlew :androidApp:assembleDebug && \
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk && \
adb shell am force-stop com.metrolist.music.debug.modern && \
adb shell monkey -p com.metrolist.music.debug.modern -c android.intent.category.LAUNCHER 1
```

Review the same album again; no logs needed initially. No uninstall or data reset.
