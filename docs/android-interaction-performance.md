# Search and player interaction traces

Search entry and player expansion can stall even when their animation paths are simple. Expansion and collapse already use the same spring and geometry path. Reversing that path does not remove work that happens only on entry.

Source inspection found synchronous settings reads, history decoding/migration and recent-song restoration in the shared Search ViewModel constructor, which Android invokes during Search composition. This is a candidate, not a measured cause. Moving that restoration to another dispatcher needs care: history deletion, new searches and remote session changes must not race with a late restoration and resurrect removed entries.

The player retains its destination UI, but its glass surface changes measurement bounds during the morph. The cost of layer recording, glass sampling, allocation and GPU work still needs a device trace. No measured attribution or performance fix is claimed by this diagnostic change.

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
