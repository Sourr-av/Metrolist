# Separate Android Backdrop trial

The existing benchmark build installs as **Metrolist**, package
`com.metrolist.music.benchmark`. The main modern debug app is **Music**, previously
**Metrolist KMP Debug**, package `com.metrolist.music.debug.modern`. A launcher label
alone cannot establish
which package is installed. Check the test package before updating it.

## Build and update the test app

Run from the repository root with the same debug keystore used for the previous test
installation. These commands stop if that separate app is absent. The explicit build
properties target the benchmark package and enable the trial. They need `adb` but not
`apkanalyzer`.

```bash
adb shell pm path com.metrolist.music.benchmark | grep -q '^package:' &&
./gradlew :androidApp:assembleBenchmark -PbackdropTrial=true -PbenchmarkUseDebugPackage=false &&
adb install -r androidApp/build/outputs/apk/benchmark/androidApp-benchmark.apk
```

Do not use `-PbenchmarkUseDebugPackage=true` for this experiment. Gradle rejects that
combination with `-PbackdropTrial=true`. The test keeps the existing benchmark package,
label and debug signing. It changes no database, login, download or widget storage
policy. Android retains the test app's data when the signing key and version allow the
update. If installation fails, stop. Do not uninstall, clear data or force a downgrade.
If the initial package check fails, inspect `adb shell pm list packages -3` to identify
the old test installation before installing anything.

## What changes

Use the Modern layout on an Android 13 or newer phone. The existing Home/Library and
Search dock circles use Backdrop 2.0.2 lens rendering and a spring press response with
bounded directional stretch and a finger-following highlight. The idle middle pill
also uses Backdrop. The playing mini-player now uses Backdrop for its background,
including the single material layer that follows the existing expansion and fades
out as the full-player chrome appears. Its bounds, corner interpolation, fade timing,
artwork/text handoff, playback controls and gestures are unchanged. No second lens or
whole-pill press animation is added. Touch targets, icon size, dock spacing and
destinations stay the same. This is a renderer/interaction comparison, not a new
sliding-tab navigation layout. It adapts the upstream catalog button rather than importing an official
high-level button component.

Menus, dialogs, Search footer, full-player chrome and widgets retain their current
rendering. Saved Liquid tuning remains untouched. The trial uses the catalog's 2 dp blur and 12/24 dp lens preset rather than pretending
Liquid's numeric settings map directly to Backdrop. Older Android versions use the
existing Liquid/fallback path.

Normal builds select `shared/src/noBackdropTrial/kotlin` and do not add Backdrop to the
dependency graph. The opt-in selects `shared/src/backdropTrial/kotlin` and adds Backdrop
only for that invocation. Only the benchmark host enables it at runtime; debug,
release, desktop and iOS hosts do not enable the trial. A normal build without the
property returns to the existing renderer, including an in-place benchmark update.
No main-app port is enabled by this change.

## Device comparison

- Scroll varied artwork and text behind the dock. The lens should sample that content,
  without stale images after navigation or track changes.
- Tap the Home/Library circle quickly, then hold and move within the circle. Release
  or drag outside to cancel. Verify the highlight and deformation settle without a
  stuck pressed state, and that cancelled clicks do not navigate.
- Tap Search and long-press it to open recognition. Check the accessibility recognition
  action and keyboard activation still work.
- Start playback, expand/collapse the player, enter/leave Search and rotate the phone.
  Hidden or disabled dock buttons must not respond. The playing mini-player keeps its
  existing shape and motion. Check the background under the playing pill while scrolling,
  then slowly drag it open and closed. The same Backdrop layer must follow its bounds
  and fade without a stationary second lens or a renderer switch mid-animation. Repeat
  with quick expand/collapse reversals, track changes, missing artwork and Search.
- Compare scrolling and touch feedback with the normal build. No performance or visual
  improvement is claimed until this device comparison has been done.
- Open **Music** separately and check that its session and current glass
  remain unchanged.

The mini-player extension was inspected statically only. No agent builds, automated
tests or device verification were run for that extension.

## Attribution

Library and catalog source: https://github.com/Kyant0/AndroidLiquidGlass/tree/2.0.2

The adapted button's Apache 2.0 license and modification notice are in
[`androidApp/src/backdropTrial/assets/licenses/backdrop-catalog`](../androidApp/src/backdropTrial/assets/licenses/backdrop-catalog/).
Those assets are packaged in the opt-in benchmark APK only.
