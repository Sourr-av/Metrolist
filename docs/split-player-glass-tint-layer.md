# Tint belongs to the glass surface

Follow-up to `13877c0`, implementing the user's layer-placement clarification.

Commit message: `fix(player): apply distance tint to glass instead of backdrop`

## Correction

Removed the full-screen tint/readability overlay between the blurred image and the sharp artwork. The sharp image and progressive mirrored image layers no longer have that paint over them. There is no tint applied to the top extension.

The artwork-derived distance tint is now drawn **inside the lower glass panel**, above its transparent white/dark fills and below the controls. Readability dimming is also panel-owned, fading in at its top rather than washing the whole image. Dither is painted last on that surface. Tint still begins 24dp below the artwork edge and smoothly increases to 90% by 300dp; colour selection and the neutral equal-RGB path are unchanged.

Panel-local draw coordinates are converted back to distance below the artwork edge. Its 28dp overlap into the sharp fade has no distance tint, so the image is not colour-washed at the join. There is no new blur, image capture or offscreen group for this change.

As with any translucent tinted surface, the image *seen through* the glass will look coloured/darker. This correction makes that a property of the lower glass surface rather than a full-screen painted image backdrop. The source bitmap/blur colour filter is not tinted; existing zero-saturation handling for neutral artwork remains.

## Scope / checks

Only `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtworkBackground.kt` and this report change. No changes to sharp request/key, artwork placement, progressive blur, reflection mapping, controls, volume alignment, fonts, callbacks, sliders, legacy OFF, fullscreen video or bottom navigation. No Phase 3/boxed/expanded-mode changes.

Static Kotlin syntax, whitespace and layer/scope source checks only; no Gradle build or device render. Panel opacity/readability and the join still need device review. No actual phone readings or pixel-perfect claim.

## Update / install / launch

Press Control+C if logcat is running. From the repository on the current branch:

```bash
git pull --ff-only origin arena/53e64247-metrolist && \
./gradlew :androidApp:assembleDebug && \
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk && \
adb shell am force-stop com.metrolist.music.debug.modern && \
adb shell monkey -p com.metrolist.music.debug.modern -c android.intent.category.LAUNCHER 1
```

No logs or data clearing needed for the initial visual check.
