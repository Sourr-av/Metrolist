# Search and player interaction traces

Search entry and player expansion can stall even when their animation paths are simple. Expansion and collapse already use the same spring and geometry path. Reversing that path does not remove work that happens only on entry.

Source inspection found synchronous settings reads, history decoding/migration and recent-song restoration in the shared Search ViewModel constructor, which Android invokes during Search composition. The supplied device capture measured that constructor at about 3.2 ms, so it was not the dominant entry stall in that recording. Restoration remains unchanged: moving it to another dispatcher would need to preserve ordering with history deletion, new searches and remote session changes.

The player retains its destination UI, but its glass surface changes measurement bounds during the morph. The supplied capture shows large main-thread composition/layout costs; it does not isolate every composable or rule out additional rendering costs.

## Supplied capture and follow-up changes

The supplied debug capture contained a 234 ms Search measurement and a 136 ms Search measurement on re-entry, including composition nested inside those measurements. One full-player measurement took 182 ms. The main-thread frame containing the first Search measurement took about 595 ms. Decoded scheduler records show the main thread executing for most of these long spans. These are pre-change measurements from one capture, not a release benchmark or proof that a particular modifier accounts for the whole delay.

The follow-up removes avoidable entry work without changing spring timing or visual metrics:

- Android modern Search skips the outer legacy Scaffold and constrained-width subcomposition. Legacy/TV sizing, nested scrolling and floating actions stay on their original path.
- The legacy recognition FAB is not composed for modern Search. Previously, even while invisible, its modifier read `floatingActionsBottomInset.value` during composition, subscribing the Search content to player-sheet motion.
- The modern Search footer is measured by its Scaffold before list composition, instead of publishing its height through `onSizeChanged` and recomposing the list. The full-size source still extends underneath the footer; the measured footer height remains list content padding, not viewport padding. Search-row height reporting to the dock remains for keyboard/font-size changes.
- The dock metrics object and callback are remembered. Its composition local tracks readers instead of invalidating the entire provider subtree when the metrics change.
- The modern player's transport and utility rows use normal measurement for their proportional side padding instead of two `BoxWithConstraints` subcompositions. Their fractions, dp offsets, heights, button sizes and relative placement are unchanged.
- Player title identity no longer includes the active/settled flag. Its text and morph endpoint stay alive when visibility changes; the existing marquee modifier updates its iterations in place, keeping the same delay and speed.

No history/network work was moved onto another dispatcher, no content is delayed until after an animation, and no glass/text source was removed. The player morph path and spring, collector visibility gates, artwork decoding keys, legacy player and explicit video behavior are unchanged.

Validation of this follow-up is static only in the sandbox. An on-device comparison using the same interactions is still needed to establish how much frame time improves, and to check footer/keyboard geometry and uninterrupted opening/closing gestures. Keep the debug trace sections for that comparison.

## Capture on the phone

Build/install the modern debug APK normally without clearing app data. Connect the phone to the Mac and enable USB debugging. If several devices are attached, set `ANDROID_SERIAL` first.

Start on Home with a song already loaded and the player collapsed. Then run from the repository root:

```sh
bash scripts/capture_android_interaction_trace.sh
```

During the 35-second recording, manually open Search, return Home and open Search again. Then expand/collapse the player twice. Leave short pauses between interactions. Do not type personal queries or open account/login pages. For a cold Search comparison, force-stop/relaunch the app before recording, then enter Search for the first time during the capture. A repeat capture without relaunching helps distinguish first-use setup from steady-state costs.

The script saves `interaction.perfetto-trace` and `framestats.txt` under `build/performance/`, which is ignored by Git. It does not clear storage, uninstall, change animation settings, capture screenshots, read logcat or upload anything. Perfetto and its FrameTimeline source must be supported by the device; FrameTimeline is available on Android 12 and newer. The script has not been run against a phone in the sandbox.

Review the artifacts before sharing. System traces can contain process/window names, thread names and timing metadata, even without logcat or network payload capture. Frame statistics cover the app window and do not by themselves identify which composable caused a missed frame.

## Read the evidence

Open the trace in Android Studio's system trace viewer or a trusted local Perfetto viewer. Correlate missed frames with the app main thread, RenderThread and SurfaceFlinger FrameTimeline. Debug APK timings are diagnostic, not release-performance benchmarks.

Debug-only app sections are:

- `Metrolist.search.restore`: synchronous shared ViewModel construction, including collectors started inline. It is not a JSON-only measurement.
- `Metrolist.search.refreshDispatch`: the synchronous call that dispatches history refresh, not the asynchronous network request duration.
- `Metrolist.search.measure`, `.place`, `.draw`: work reached through the Search root modifier.
- `Metrolist.player.measure`, `.place`, `.draw`: work reached through the full-player root modifier, not the outer sheet's glass surface.

The rendering sections measure CPU work only and may be absent when a retained layer is reused. A short draw section does not prove the GPU is idle. These sections also do not instrument every composition. Release builds return the original modifier and skip app trace sections.

Compare first and repeat entry before changing code. Long Search construction suggests separating restoration from navigation while preserving history mutation ordering. Main-thread measure/draw bursts suggest reducing invalidation or repeated measurement. RenderThread/GPU stalls with short main-thread work call for examining glass-layer size and sampling, not changing the spring. Keep the current smooth closing path and visual design while testing a targeted change.
