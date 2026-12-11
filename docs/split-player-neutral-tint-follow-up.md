# Neutral/black tint transition correction

Follow-up to the user's high-contrast album screenshot after `d3d614d`.

Commit message: `fix(player): keep neutral artwork darkening gradual`

## Cause and correction

Although the artwork-derived distance tint already used the gradual 24–300dp ramp, neutral artwork still received a separate **85–93% viewport-wide black dimming gradient** plus a **30% panel darkening**. These suppressed the blurred white areas immediately around the image edge, creating a sharper-looking contrast boundary.

Removed that neutral-only opacity special case. All artwork now shares the existing mild **6/10/24% base dimming** and **10% panel darkening**. The **90%-maximum distance tint** remains responsible for building the stronger darkening farther from the artwork. Neutral artwork still uses a zero-saturation backdrop and equal-RGB #0D0D0D distance-tint colour; no coloured fallback is introduced. Whites can now remain lighter near the join before gradually fading toward near-black farther away.

Only `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtworkBackground.kt` and this report change. No artwork position/zoom/fade dimensions, 1600px request/key, progressive blur profile, reflected mapping, tint ramp, fonts, controls, volume alignment, callbacks, sliders, legacy OFF or host-screen changes. No Phase 3 or expanded/boxed mode.

## Validation

Kotlin syntax/whitespace and exact-diff checks only; no sandbox Gradle build or physical-device rendering. The high-contrast seam needs device review. The existing finite alpha fade is retained; this correction does not claim a mathematically invisible join for every cover or pixel-perfect rendering.

## Update on Mac / phone

Press Control+C if logcat is running. From the repository on the current branch:

```bash
git pull --ff-only origin arena/53e64247-metrolist && \
./gradlew :androidApp:assembleDebug && \
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk && \
adb shell am force-stop com.metrolist.music.debug.modern && \
adb shell monkey -p com.metrolist.music.debug.modern -c android.intent.category.LAUNCHER 1
```

Review the same high-contrast cover again; no logs, uninstall or data clearing required initially.
