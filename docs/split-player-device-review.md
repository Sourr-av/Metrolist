# Split player — device-review handoff

## Baseline and backup

- **Presentation baseline: `90caa0c`**, explicitly selected by the user after the candidate review. This is the full-width sharp-artwork presentation, not the boxed round-4 layout. Its old 70%-height image crop and proportions are intentionally corrected by the new split-layout requirements.
- **Backup tag: `backup/pre-split-ff4edc1`**, an annotated local tag pointing to pre-edit HEAD `ff4edc1`. No reset, force-push, branch switch or history rewrite.
- Implemented as a forward patch on `arena/53e64247-metrolist`. Later typography, artwork-resolution, compatibility and callback fixes remain; this is not a wholesale checkout of the older commit.
- Commit message: **`fix(player): restore split artwork with compact glass controls`**.
- No boxed composition or implementation remains. No tap-to-expand state/handler. Phase 3 is not implemented.

## Visual changes

### Sharp artwork

Full available player width, square, at the window top behind the status area. No status padding is inserted above it. No rounded corners, border, shadow, or playing/paused scale change. Width determines its height; its bottom is therefore near mid-screen in portrait rather than a forced 70%-height crop. The last **40dp** uses an alpha mask into the continuous blurred backdrop.

The existing `AppleFullArtwork` 1600px request and `modern-full:$url:$requestSizePx` memory key are unchanged. `AppleArtwork.kt` is unchanged in this patch. The only shared artwork hook is an explicitly marked modern-only draw-filter selection in CrossfadeArtwork: High when the existing explicit requestSizePx is supplied, otherwise Coil's exact DefaultFilterQuality. URL resolution, decode size, cache key, loading and mini-player sharing logic are unchanged.

### Blurred backdrop

One artwork-only layer fills the whole viewport, centre-cropped and zoomed **1.14x**. It never captures the glass panel or controls. Current and next artwork retain the existing gesture-progress crossfade path.

| Platform | Path | Radius / sampling |
|---|---|---|
| Android API 31+ | androidMain actual: `RenderEffect.createBlurEffect`, wrapped by `asComposeRenderEffect`, applied through `graphicsLayer` | **50 physical px** on both axes, CLAMP. Parent zoom also scales the rendered effect. Device tuning still required. |
| Android below 31 | Independently decode about 256px, then create a bitmap at **1/16 of each decoded dimension** and upscale with `FilterQuality.High` | Usually about 16px for a square 256px source. This is the requested reduced-bitmap approximation, **not an equivalent Gaussian blur**; no unsupported RenderEffect call. |
| Desktop / iOS | Corresponding actual uses Compose/Skia BlurEffect | 50px, Clamp. Not runtime-tested here. |

An independent `modern-split-backdrop:$resolved:256` cache key isolates backdrop decoding from the sharp request. Bitmap preparation runs on Dispatchers.IO. Coil-owned bitmaps are neither mutated nor recycled.

Saturation is **0.8** for chromatic artwork. The existing saturation/chroma check and seed-fallback guard supply a neutral tint for grayscale/low-saturation artwork, failed sampling, or the scorer's Google Blue fallback. Neutral backdrops are explicitly drawn at **zero saturation** with equal-RGB near-black tints; no blue/navy fallback is introduced. Naturally blue artwork may contribute its own muted tone. The original sharp image is not desaturated.

A deterministic procedural **32x32 repeating black/white dither tile**, alpha 8/255 (about **3.1%**), is drawn over the darkened background. It is generated in memory, not an asset, and does not rerandomise each frame.

### Glass panel and controls

One full-width, non-rounded panel begins in the artwork's 40dp fade overlap and extends to the bottom. White fill ramps to **10%**, with an artwork-derived dark tint layered over it for readability. The 1dp 25%-to-5% white top highlight is attenuated to 20% strength in the overlap so it does not become a bright divider. No drop shadow, per-button blur, refraction shader, or control capture.

The panel and artwork use the same physical seam position (derived from actual width), rather than unrelated height fractions. **The seam is masked in code, but whether it is visually hidden has NOT been verified on the user's device.** The highlight/fade may still need tuning after screenshots.

The bottom block has a more compact fixed-dp rhythm, not weighted gaps or fractional per-row placement. Its centres, measured upwards from the actual navigation-safe bottom, are:

| Landmark | dp above navigation-safe bottom |
|---|---:|
| Utility row | 66 |
| Volume | 114 |
| Transport | 188 |
| Seek | 260 |
| Times line-box | 244 |
| Title line-box | 328 |
| Artist line-box | 305 |

Fixed gaps: bottom padding 46dp, utility→volume 12dp, volume→transport 34dp, transport→progress 24dp, progress→title 27dp. This removes the over-stretched earlier gaps. Extra height stays between artwork and title; the bottom block clears actual navigationBars insets. The reference's percentage landmarks are approximate, not exact constraints on every logical window size. Fixed-dp rhythm and exact fractions across different screen heights cannot both be maintained.

For clarity, the common test's **synthetic** 800dp-high window with a 24dp navigation inset yields title ~56%, artist ~59%, seek ~64.5%, times ~66.5%, transport ~73.5%, volume ~82.8%, utilities ~88.8%. **These are arithmetic fixture values, not logged Nord 4 measurements**, and no such window size is hardcoded into the UI.

- Transport x centres retain 26/50/74% of available player width. Targets 48dp; previous/next glyph slots 40x22dp; play/pause 30x38dp and solid white.
- Volume retains the 24dp end glyphs aligned to the 32dp seek-column inset, 8dp gaps, flexible shorter 4dp track, and existing slider callbacks/target.
- Utilities retain 22dp glyphs, 40dp targets, white 60%, no circles; Android cast callback and lyrics long press are unchanged.
- Title remains 22sp SF Pro Display Semibold, -0.3sp tracking, one line. Its marquee is keyed to track/title/active state so it restarts at its rest position with the existing 3-second delay. Text and text column are clipped separately from the right-hand button group. No negative starting offset is added. Needs a long-title device check.
- Artist, explicit marker, favourite/more callbacks and 36dp glass circles remain. No new font binary/style investigation or change.

## Logging and actual readings

Tag: **ModernLayout**.

- `state=Split screenWidthDp=… screenHeightDp=… density=… fontScale=…`, status and navigation insets.
- `artworkBox … bottomPx=…`, including actual width/height, top/bottom/left/right coordinates.
- `dominantColourArgb=… mutedTintArgb=… neutral=… backdropBlurPath=android_api_<level>:… radiusPx=50.0 saturation=… zoom=1.14 decodePx=256 fadeDp=40.0`.
- Existing row measurements report actual window coordinates and centres relative to both the window bottom and navigation-safe bottom. Applied dp gaps/offsets are logged too.

The initial tint may be neutral while asynchronous artwork sampling is pending; a changed sample logs again. The colour reported is the sampler's selected seed, not a runtime colourimeter reading. Blur-path reporting identifies the selected platform branch, not proof of successful visual rendering.

**Actual logged device values: unavailable.** No phone is connected to this sandbox, and the screenshot alone cannot establish configured Android density/logical dp. No dimensions, colour reading, API level or successful blur result has been fabricated.

```bash
./gradlew :androidApp:assembleDebug
adb logcat -v brief -s ModernLayout:D '*:S'
```

Capture logs with the player open in gesture navigation and 3-button navigation, identifying which mode is active manually. Common WindowInsets does not reliably identify the mode, so the log does not guess it.

## Files

- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtworkBackground.kt`: sharp square, alpha seam, blurred backdrop, dither, flat glass panel and colour/path diagnostics.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleSplitBlur.kt`: expect boundary.
- `shared/src/{androidMain,desktopMain,iosMain}/kotlin/com/metrolist/shared/ui/apple/AppleSplitBlur.<platform>.kt`: platform blur and bitmap preparation actuals.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleBoxedArtwork.kt`: deleted; boxed presentation superseded.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/ApplePlayerContent.kt`: split presentation wiring and marquee rest/reset containment.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/ApplePlayerControls.kt`: solid-white play/pause.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleStyleTheme.kt`: compact fixed-dp metrics; removed boxed-only background helper.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/ApplePlayerDiagnostics.kt`: split label and revised declared centres.
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/components/CrossfadeArtwork.kt`: small modern-only sampling hook; legacy default unchanged.
- `shared/src/commonTest/kotlin/com/metrolist/shared/ui/apple/AppleSplitLayoutTest.kt`: centre reconstruction and synthetic reference-fraction regression tests.
- This report. Previous round reports are historical, not descriptions of the current presentation.

## Validation / limitations

- Touched Kotlin syntax trees and git whitespace checked. Source checks verify unchanged full-artwork request/key and that the shared component differs only by its opt-in modern sampling hook.
- Common layout regression tests added, but **not executed**: no lengthy sandbox Gradle build, Android install or device render test was performed. Static parsing is not compilation.
- No dependencies, translation catalogs, font binaries, docs/rendering.md, screen hosts, playback/seek logic, bottom navigation, fullscreen-video logic, downloads, sleep timer, queue or menu logic changed in this patch. Modern OFF keeps the exact prior sampling default; no new backdrop subtree is composed there.
- Playing/paused artwork and control geometry have no playback-state branch. Existing loading indicator and guest mute/unmute semantics remain.
- Before API 31 the 16px-style upscale can look softer/coarser than RenderEffect. Blur, panel opacity, seam highlight, long-title rest position and grayscale banding require device inspection.
- Short/landscape windows or large text scaling can compress available artwork-to-title space; this patch does not silently resize the artwork or stretch internal gaps to conceal that. The existing fullscreen-video and lyrics paths remain separate.
- **This is a visual approximation of iOS liquid glass, not refraction. No pixel-perfect match is claimed. The user's device review is the only acceptance check.**
