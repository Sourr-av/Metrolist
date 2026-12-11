# Split player — final requested polish

Follow-up to the user's positive review of `0f3add5`.

Commit message: `fix(player): finish tint transport size and volume alignment`

## Changes

- Distant tint maximum opacity **82% → 90%**. The same 24–300dp smooth distance ramp and muted artwork-derived colour remain; near-edge colours are unchanged.
- Play/pause glyph slot **30x38 → 36x44dp**; previous/next **40x22 → 46x28dp**. Existing vector proportions are retained within those slots, so these are layout sizes, not asserted exact painted-ink bounds. **48dp touch boxes**, transport centres, row height and all vertical spacing remain unchanged. Playing/paused geometry remains identical apart from the icon.
- Volume group inset **2dp per side** to correct the small observed overhang against the seek bar's rendered ends. Both 24dp speaker glyphs are clipped to their own drawing bounds so stroke/antialias ink cannot spill outwards. The group's flexible track consequently shortens by 4dp; the 8dp speaker gaps, track thickness, 48dp slider touch target and volume logic remain intact. The whole row is NOT clipped, preserving the larger slider target.

## Files and scope

- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleSplitTint.kt`
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/ApplePlayerControls.kt`
- This report.

No artwork positioning, 1600px request/key, progressive blur, reflected mapping, typography, lyrics, queue/menu/sleep/download behaviour, slider logic, fullscreen video, bottom navigation or legacy rendering changes. No boxed layout, tap-to-expand or Phase 3 work.

## Checks / acceptance

Touched Kotlin syntax, whitespace and exact source-diff scope checked; no sandbox Gradle build, Kotlin test run or physical-device validation. Existing tint profile tests reference the maximum constant and continue to specify monotonic bounded blending, but have not been executed here. Final painted-edge alignment and button sizing remain subject to the user's device check; no pixel-perfect claim.

## Pull, build, install and launch

Press Control+C first if logcat is running. In the repository on the current branch:

```bash
git pull --ff-only origin arena/53e64247-metrolist && \
./gradlew :androidApp:assembleDebug && \
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk && \
adb shell am force-stop com.metrolist.music.debug.modern && \
adb shell monkey -p com.metrolist.music.debug.modern -c android.intent.category.LAUNCHER 1
```

No logs, uninstall or data reset needed for the initial visual review.
