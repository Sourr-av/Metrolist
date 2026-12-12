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

## Scope isolation after the first follow-up

The user reported that player opening and Search entry still showed only about three or four visible animation frames after the first follow-up; player closing remained smooth. The smaller invalidation changes above did not resolve that report. There is no new device capture of the scope-isolation change yet.

Further source inspection found that the Android root `NavigationContentProvider` put the complete scaffold, dock, mini player and expanded player under `NavSharedTransitionLayout`. That layout creates a Compose shared-transition/lookahead scope. `PlayerScreen` also unconditionally created a second shared-transition layout around the modern player, although only the legacy portrait artwork branches used that scope. The modern pill morph uses its own retained layers and progress, not those legacy shared elements.

On modern portrait phones, the root now retains popup/input-source bookkeeping without creating a shared-transition scope around the whole app. The existing page-level `NavSharedTransitionLayout` around `NavDisplay` owns navigation's shared-element scope instead. Album/artist page shared elements remain inside that scope; the sibling player and dock no longer belong to it. This selection depends on the layout mode, not on the current route, so opening Search does not switch the player's parent layout implementation.

The modern audio player also uses a plain Box for its presentation host. Legacy, TV, desktop legacy and explicit video/fullscreen player branches still get their shared-artwork scope. No animation is disabled, no frame-clock delta is clamped, no artificial delay is added, and neither opening nor closing spring parameters change.

This removes unnecessary lookahead membership and narrows layout coupling; it is not proof that every missed frame has been fixed. Static syntax/import/call-site checks are the available sandbox validation. Device checks must include repeated player open/close, Search entry, Home/Library/album navigation, album-artwork expansion, popup origins, queue/lyrics and explicit video/fullscreen switching. A repeat trace is needed if entry still skips frames.

## Category removal and transition-boundary work

After scope isolation, the user reported that most of the player-opening motion was smooth, with a short initial hitch still visible. Search entry and exit remained choppy. The user explicitly chose removal of the idle genre/mood category tiles, not the result-filter chips.

Modern Search no longer creates the category producer, observes category/session updates, fetches `FEmusic_moods_and_genres`, renders category rows or decodes their images. Recents, suggestions, mixed results, result filters, video selection and pagination remain. The obsolete category-mapping helper and its corresponding presentation test were removed; no UI/motion test was added or run. Other platforms' legacy Search paths were not changed.

The Android host now supplies stable Search dock metrics whenever the modern dock layout is in use, rather than withdrawing them immediately when Search stops being the current route. Outgoing Search remains composed by navigation during exit, so dropping those metrics previously changed its footer reservation and list padding during the exit transition. The mini player's route-specific Search lift still behaves as before.

The modern dock's side controls remain composed while the player moves, but are not placed while hidden. This avoids tearing down their glass/press nodes on the first moving frame and prevents hidden pointer targets. Hidden semantics and focus entry are also disabled. The dock returns at the collapsed endpoint; it is not painted over the expanded player. Route changes, immersive content and PiP keep their existing dock-presence gates.

Modern player motion no longer switches the opaque navigation layer to forced offscreen compositing at its first moving frame. The existing graphics layer and underlying glass source remain, with the same covered/visible alpha; the legacy compositing branch is unchanged. This removes one avoidable render-target request at motion start, not all offscreen rendering used by glass.

These are targeted changes to the remaining entry/exit work, not a measured frame-rate result. Sandbox validation remains static. Check Search entry/exit with and without media and with the keyboard, repeated pill expansion/collapse, side-control input/accessibility, and audio/video/fullscreen transitions on the phone.

## Opening feedback and material measurement

The user confirmed the Home frost correction, but still reported fewer apparent frames during player opening than YouTube Music. This comparison does not establish the actual frame rate or which thread is limiting it.

The modern Android mini-player no longer sends PRESS haptics for tap or directional expansion. Playback, skip, swipe, dismissal and legacy-player feedback are unchanged.

The morph material host has fixed viewport dimensions. It previously read progress and measured the changing glass child in its measure policy, requesting host remeasurement every animation frame. The host now returns its fixed size without reading progress. Its placement block reads the current bounds/progress, measures the glass child once at its actual interpolated size, and places it. Compose permits child measurement during placement; this confines animation-driven sizing to that child and the host's placement phase rather than the host's measurement phase. It does not remove glass rendering costs or full-player work triggered by other state changes.

The same spring, interruption/gesture behavior, bounds interpolation, frost settings and foreground handoff remain. No raster-scaled glass substitute, duration increase, frame interpolation or startup delay was added. Static syntax/import/argument and diff checks only; no build, UI test, device trace or measured smoothness claim. Check first/repeated tap openings, slow/reversed drags, collapse/Back, Home/Search dock positions, rotation and explicit video/legacy paths. If frame skips remain, capture a fresh trace using the existing script below, after this revision, before changing more animation code.

## Initial mini-to-overlay handoff

The user localized the remaining visible hitch to the first handoff: the mini cover became square in place and the dock's side circles vanished before the otherwise smooth expansion. The overlay previously chose the expanded leaf immediately whenever it was recorded, even at arbitrarily small positive progress. Its rectangle was interpolated, but its artwork corners, edge masks and text rendering were already those of the destination. Side controls were unplaced for any positive progress.

The shared overlay now blends the retained mini and expanded leaves with sheet progress instead of replacing the source immediately. Source and destination still follow the same measured rectangle and use the existing uniform text scaling. If a destination frame is unavailable the recorded mini remains the fallback. Missing destination bounds retain the source bounds rather than omitting the leaf. This is a rendering handoff change, not an extra preparation frame, animation clock or delayed expansion.

Artwork records its image without baking the caller's corner mask into that recording. Native mini/lyrics/queue artwork keeps its existing 8dp/10dp/6dp mask when drawn in place. The moving overlay interpolates those endpoint radii in sheet coordinates, toward the full artwork's square edge or the retained lyrics/queue radius. This avoids both the initial square-corner snap and magnifying a baked mini-corner mask. Leaf-layer opacity is restored for native endpoint drawing. The full player's existing artwork zoom, edge fades and background blur are unchanged.

Home/Library dock side controls stay at their original measured positions and fade continuously using smoothstep of the same expansion progress. They are unplaced only when fully expanded, not on the first moving frame. Tap, long-press, custom accessibility actions and focus are disabled while transitioning, so visible fading controls cannot navigate or recognize accidentally. The Search-specific dock layout remains unchanged.

Validation is static syntax/import/argument checks, API-source inspection and diff review only. No build, UI/motion test, frame-time measurement or phone rendering was run. Check the very first moving frame, repeated expansion, closing/reopening midway, slow reversible drags, next/previous tracks, cold artwork, lyrics/queue retention, side-control visibility/input, Search position and Modern OFF. This addresses identified visual discontinuities; it does not prove that all frame stalls are gone.

## Capture on the phone

Build/install the modern debug APK normally without clearing app data. Connect the phone to the Mac and enable USB debugging. If several devices are attached, set `ANDROID_SERIAL` first.

Start on Home with a song already loaded and the player collapsed. Then run from the repository root:

```sh
bash scripts/capture_android_interaction_trace.sh
```

During the 35-second recording, scroll Home, open Library and scroll, then return Home. Open/close Search twice, then expand/collapse the player. Leave short pauses between interactions. Do not type personal queries or open account/login pages. For a cold Search comparison, force-stop/relaunch the app before recording, then enter Search for the first time during the capture. A repeat capture without relaunching helps distinguish first-use setup from steady-state costs.

The script saves `interaction.perfetto-trace`, `framestats.txt` and `build-info.txt` (installed version and package flags) under `build/performance/`, which is ignored by Git. `METROLIST_PACKAGE` selects the installed package; it defaults to `com.metrolist.music.debug.modern`. A debuggable APK prints a warning. It does not clear storage, uninstall, change animation settings, capture screenshots, read logcat or upload anything. Perfetto and its FrameTimeline source must be supported by the device; FrameTimeline is available on Android 12 and newer. The script has not been run against a phone in the sandbox.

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


## Persistent scrolling/navigation investigation

The latest report concerns ongoing stops in scrolling text, apparent list updates during scrolling, Home→Library and Search entry/exit, including repeated interactions. It is not being treated as a first-use-only issue. The description of movement blur is not a request for a blur effect; none was added.

### Source changes

- Modern Home cards and Search history, recents, suggestions and results now use identity-based keys instead of absolute positions. Keys include an occurrence ordinal for repeated identities, without removing duplicate content. Inserting an unrelated item no longer changes every following item's key. Truly identical duplicates still cannot be individually tracked across removal/reordering without an upstream occurrence ID.
- Home's horizontal four-song pages now have keys, and their chunking/key calculations are remembered outside the lazy-content builder. A page is anchored to its first song; regrouping after an insertion can still legitimately replace a page.
- Home distinguishes featured, card and song-page shelf types. Search distinguishes query/media/heading/loading/message rows, and the modern downloaded Library grid distinguishes albums, playlists and the standalone tile. This prevents unrelated layouts from sharing the same reuse type.
- The capture script accepts a validated package name, so its app trace filter and gfxinfo target can both use the existing optimized benchmark APK. It records installed build flags to distinguish debug from non-debug captures.

These changes address item identity/reuse, not a measured root cause of all frame stalls. Home's existing live feed, refresh, shelf promotion, pagination and playback updates remain enabled. No content is frozen during scrolling, no sort order or row geometry is changed, no spring is slowed, and no animation is disabled. In particular, content updates can still change the first/featured shelf's role. A new trace is needed to distinguish that from CPU/layout, scheduling or GPU stalls.

### Android guidance used

Android recommends measuring an R8-optimized release build, stable lazy keys/content types, remembering expensive calculations, and reading rapidly changing animation state in the layout/draw phase that needs it rather than recomposing the whole screen. [1](https://developer.android.com/develop/ui/compose/performance) [2](https://developer.android.com/develop/ui/compose/performance/bestpractices)

Smoothness depends on meeting the display's frame deadline, not just choosing a different animation curve: roughly 16.7 ms at 60 Hz and 8.3 ms at 120 Hz. System traces should correlate missed deadlines with the main thread, RenderThread and GPU/FrameTimeline before changing another animation mechanism. Repetition alone is not evidence of a fix. [3](https://developer.android.com/topic/performance/issues/render) [4](https://developer.android.com/studio/profile/jank-detection)

### Optimized device capture

The existing `benchmark` build inherits release shrinking/optimization, is non-debuggable and shell-profileable, and is signed with the local debug key. Build it separately from debug verification tasks:

```sh
./gradlew :androidApp:assembleBenchmark
adb install -r androidApp/build/outputs/apk/benchmark/androidApp-benchmark.apk
adb shell am force-stop com.metrolist.music.benchmark
adb shell monkey -p com.metrolist.music.benchmark -c android.intent.category.LAUNCHER 1
```

This is a **separate installation and database** from `.debug.modern`, not an upgrade or downgrade of that installation. Its initial account/library/image-cache state may differ. Complete onboarding and use comparable content before capturing; do not clear, uninstall or copy the existing app's database. Only the selected package is traced by the app filter. Existing debug-only `Metrolist.*` sections are absent from this optimized APK, but scheduler, framework and FrameTimeline data remain available.

```sh
METROLIST_PACKAGE=com.metrolist.music.benchmark bash scripts/capture_android_interaction_trace.sh
```

Capture a first interaction and then a separate repeat run with the same screen refresh setting, content and thermal conditions. Record where the stops occur, including whether list order/height actually changes. If only the current debug installation reproduces the problem, its capture remains useful diagnostically, but is not a release-performance comparison. Keep traces local until reviewed for timing/process/window metadata.

Validation for this follow-up is static only: Kotlin syntax/import/named-argument review, shell syntax and diff checks. No Gradle build, UI/motion tests, phone capture, measured frame-rate improvement or resolved-stutter claim is made.


## Sign-in browser input follow-up

The optimized guest installation was reported smooth, including the player. The next report was severe sign-in-page stutter that prevented typing. Empty guest Search/Library content and the optimized build remain confounding factors; the guest result does not establish signed-in performance.

The modern root's dock sampling modifier previously wrapped every non-Search page, including Login's native Android WebView. It remained attached while the keyboard hid the dock. Login, Switch channel and Token login now omit this recording source. Dock/mini-player controls keep their existing geometry and use their existing unsampled material fallback on these routes. Home, Search, Library and player motion/sampling are unchanged. This removes an unnecessary credential-page recording path; no device trace establishes it as the only cause of the typing stalls.

Login's browser viewport now applies Compose IME padding, so the keyboard reserves space instead of covering the bottom of the browser. This does not recreate the WebView, reload its URL or request focus on every keystroke. Login redirects, trusted-origin checks, cookie extraction, account selection, credential validation, screenshot blocking and TV-specific focus handling remain unchanged.

Validation is static Kotlin syntax/import/named-argument review and diff checks only. No Gradle build, UI test, WebView/IME device reproduction or measured speedup. Check email/password-field responsiveness without sharing their contents, keyboard show/hide, Back, verification and channel selection in the same optimized installation. Also check TV input and return to Home/player. Do not capture credentials, account URLs, browser contents or sign-in traces while entering email, passwords or verification codes.


## Player proportions and artwork-source inspection

The user reported a vertically stretched player and was unsure whether a different cover image caused that impression. Source inspection found vertical-only scaling of the entire sheet while the modern spring exceeded its expanded anchor. The overshoot now applies the same scale to both axes, with the existing top-centred origin and translation. This preserves image/text proportions during that portion of motion. Spring parameters, anchor range, artwork handoff, clipping and resting layout are unchanged. At rest the scale remains one; a persistent distortion after settling needs a player screenshot/device inspection rather than attribution to this transient scale.

`LocalArtworkProvider` still defaults to `YouTubeArtworkProvider`, which passes through the song's display thumbnail. No replacement provider is wired in the current sources. The default provider file is unchanged since its introduction at `532bc14`, so the recent performance revisions did not switch it away from Apple. Apple artist imagery and the separate animated-cover machinery do not establish an Apple still-cover source for this player. No artwork-source policy, lookup request or cached cover was changed in this follow-up.

Static Kotlin syntax/import/named-argument and whitespace checks only. No build, UI/motion test, device screenshot comparison or performance measurement. On-device checks must cover opening overshoot, reversed gestures, fully settled square artwork, lyrics/queue, landscape, legacy player and the sign-in keyboard fix above.


## Keep the optimized build in the original installation

After the sign-in/proportions update, the user reported smooth animations and requested the same optimized build in the original app, which already contains downloaded playlists and configured settings. The benchmark variant now accepts `-PbenchmarkUseDebugPackage=true` to target `com.metrolist.music.debug.modern` with local debug signing. Without that flag it continues to target `.benchmark` separately. Release shrinking, non-debuggable execution, benchmark source sets and all player/UI changes remain the same.

Use the [in-place update instructions](development.md#optimized-update-of-a-local-modern-debug-installation), with the original local debug keystore. This is an APK replacement, not data import from the guest benchmark app. It does not copy, delete or migrate either installation's files. If Android rejects the replacement, preserve both installations and report the error instead of uninstalling or clearing anything. Database version validation remains enabled.

Validation is static Gradle/Kotlin syntax and diff review only. No Gradle configuration/build, APK inspection, Android update, data-retention or device performance check was run here. On the device, verify that the original app retains settings, account and downloaded playlists, plays a downloaded track offline, and retains the smooth motion with the populated library.


## Status-area frost, pause glyph and app haptics

Home and Library now pass the raw Android status-bar inset into `AppleRootGlassHeader`. The header reserves this space inside its outer material bounds, with the content row below it. It no longer depends on a child's consumption-aware status-bar padding to determine the frosted height. The same sampled material, overscan, blur and tint cover the status area and toolbar. This is limited to the modern Home/Library header and does not add a second fullscreen capture or paint over the system clock/icons.

The modern play/pause button's 36 by 44 dp foreground could intersect the edge of its 48 dp circular clip. Both the button and press-response modifier previously clipped all child drawing. Play/pause now opts out of foreground clipping in the full and mini player. Its press highlight remains circular, its touch target and glyph dimensions are unchanged, and glass buttons retain their material masks. Springs, player morph endpoints and playback actions are unchanged.

The Android platform haptic callback is now silent for every app-requested event, including when the saved haptic preference is true. The Android Appearance page no longer offers an ineffective haptic switch; the stored setting is not rewritten, and the iOS control and implementation remain intact. The theme's Compose haptic provider still routes app/framework-widget requests through the silent callback. Android's own navigation, keyboard and native system feedback are not disabled or replaced with a custom Back vibration.

Validation is static Kotlin/import/named-argument and diff inspection only, alongside a source search for direct app vibration calls. No build, UI/motion test, screenshot, physical vibration check or device performance measurement was run. Check bright scrolling covers behind the clock and toolbar on both tabs, cutout/rotation changes, paused/playing transport glyphs at rest and during morphs, app taps/long presses/sliders/swipes, and system Back/keyboard feedback under the phone's own settings. The pending Home refresh/artist-shelf changes are documented separately in [InnerTube integration](innertube.md#home-refresh-and-artist-recommendation-shelves).


### Header top-edge alpha follow-up

The status-bar inset alone did not fix the reported clear strip. The header's material was also placed 40 dp above its source viewport. Liquid 1.1.1 records sources at their actual screen coordinates into the effect layer and uses a CLAMP blur on Android. A layer starting above the viewport therefore contains transparent rows before the first source row. Blurring those rows reduces output alpha near the visible top, allowing the unblurred page beneath the header to remain visible.

The Home/Library header now places its material at its own top edge and overscans only below the visible strip. This lets the blur clamp the filled first source row instead of transparent padding. An opaque black backing and pre-sampling fallback also prevent partial or missing material samples from revealing sharp artwork. The 32 dp frost, status-area height, toolbar geometry, bottom sampling margin and foreground controls are unchanged. This is a header-background correction, not motion blur.

Validation is static inspection against Liquid 1.1.1 source and Kotlin/diff checks, not a build or device test. On the phone, scroll bright cover art behind the clock and title on both Home and Library, including the first frame after switching tabs, and verify there is no clear top strip. Source/effect placement while an import progress card is visible remains a separate layout case.
