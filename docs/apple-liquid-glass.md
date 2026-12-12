# Liquid integration for modern Search and navigation pills

The user explicitly requested [FletchMcKee/liquid](https://github.com/FletchMcKee/liquid), authorizing this dependency instead of the earlier custom scene-sampling approximation.

## Dependency and inspected API

- Version catalog pins `io.github.fletchmckee.liquid:liquid:1.1.1`.
- Added to `shared` commonMain via `implementation(libs.liquid)`. Existing Maven Central configuration is sufficient; no repository, SDK, Kotlin or Compose version changes.
- Inspected upstream **tag `1.1.1`, commit `b6131f365a8f7b2658ef17ccb3335fff4d0f6399`**: `Liquid.kt`, `Liquefiable.kt`, `LiquidScope.kt`, getting-started/limitations docs and build/version files. Upstream declares Apache-2.0; no library source is vendored.
- Uses `rememberLiquidState`, `Modifier.liquefiable` for explicit source scenes and `Modifier.liquid` for consuming surfaces.

## Shared material

`AppleGlassSurface.kt` now wraps LiquidState, not a custom GraphicsLayer. The original manually recorded canvas, coordinate translation, scale/offset lens approximation and blur-code sampling path have been removed. Liquid performs frost/refraction/dispersion/edge effects through its own implementation. Material tuning: 18dp frost, 0.10 refraction, 0.18 curve, 0.025 dispersion and 0.045 edge; neutral saturation and slightly increased contrast. Black translucent tint plus a restrained sheen/rim preserve white-text readability. Foreground text and icons stay outside the effect background box.

Existing Search pills/buttons/filters and dock/music/idle pills already route through AppleGlassSurface, so they use the library without replacing their callbacks/layout. Selected filters remain intentionally opaque high-contrast white. Existing capsule/continuous-transition shapes, rounded icons, transparent footer and black Search host/status area are retained. Artist/album/full-player artwork blur and the full-player synchronized artwork pair are untouched.

Upstream documents full refraction/dispersion on Android 13+ and other supported platforms, frost plus edge fallback on Android 12, and no frost on Android 11 or below. We keep an especially strong neutral tint where frost is unavailable. This is the upstream support contract, **not device verification**, nor a claim of Apple's native optics.

## Safe source/effect hierarchy

Upstream explicitly warns that an effect below an ancestor source using the **same LiquidState** can recurse and crash natively. Two stable states are therefore hoisted by the Android host:

1. **Main dock state:** source is the navigation scene on non-Search routes. The dock buttons and music sheet are sibling effect consumers, outside that source.
2. **Search state:** a dedicated `LocalAppleSearchGlassBackdrop` is supplied independently of the active route. Search always overrides its own effect-local with this dedicated state and marks only its list as a source; filters/input/buttons are sibling footer consumers. The raised Search music/idle pill uses the same Search state.

This separation persists while outgoing Search is retained during navigation: the main scene source can contain the outgoing Search subtree, but Search effects still use **Search state**, not the ancestor's main state. Search's own list source contains no same-state glass controls. Source nodes are not recursively tagged; effects themselves are not tagged as sources. No hand-written recursion flag is relied upon to mask an invalid Liquid hierarchy.

## Verification

Static Kotlin/Gradle syntax, TOML/resource checks, inspected upstream API/property names, source/effect wiring guards and `git diff --check` only. **No Maven artifact resolution, Gradle build, Kotlin test execution or Android/GPU rendering test was performed in the sandbox.** Compose binary compatibility and actual rendering/performance must be verified by the user's build/device workflow.

On the Nord 4: rebuild/install (Gradle will download Liquid), inspect scrolling content through Search and dock surfaces; keyboard open/close; idle/no-media; filters/Voice/Home/recognition; player expand/back/stop; repeated Home→Search→results→Home/Library and predictive Back to exercise retained transitions; rotation, foreground/background and large text; check for shader glitches, crashes and acceptable frame pacing. Older Android should be checked separately for the documented fallback. Modern OFF, desktop and rail paths keep their existing rendering gates.

## User demo preset supersedes initial tuning

Following `image-19.png`, the shared material now uses **frost 0dp, refraction 0.25, curve 0.25, edge 0.10, saturation 1.00, corner 30dp and dispersion 0.00**. Default glass shapes use a 30dp rounded corner (automatically radius-clamped on short pills); explicitly circular controls and selected/filter capsule geometry remain intact. Contrast is neutral (1.0). On RenderEffect-capable devices the black tint drops from 40% to 12%, and decorative sheen/rim strength is reduced, so the clear refractive lens is not masked by the previous frosted/dark treatment. Older pre-31 devices retain their stronger readability fallback. API 31–32 still cannot render runtime refraction; tuning cannot overcome that platform limit.

Added preset and shape-outline test fixtures; **not executed**. Syntax/static checks only, no build or device verification. Distortion needs textured/contrasting content underneath: a uniformly black region cannot show visible lens displacement even with these values. No underlying content/artwork is fabricated to make the lens appear active.

## Light readability frost

At the user's request, frost increases from 0dp to **4dp**. All other demo-preset parameters, tint, shapes and source/effect wiring remain unchanged. The preset fixture is updated; static checks only, no build, test execution or device rendering verification. Android 11 and earlier still cannot render frost.

## Page-wide modern button rollout

The user's request to apply Liquid to all the frosted circles/buttons now extends the shared `Modifier.appleGlass` and `AppleIconButton` paths, not only Search/dock surfaces:

- Modern album/playlist: Back, Share/More (merged pill retained), Shuffle, library add/check and Play.
- Modern artist: scrolling hero Back/Share, Shuffle/subscribe, Play, song-row utility buttons, and shared icon actions in expanded shelves.
- Modern full-screen player: More/Like, transport and utility icon buttons (including long-press Lyrics). Existing sizes, glyphs, labels, selected/disabled states and callbacks stay intact.
- Primary Play pills now use glass with white foreground instead of opaque white/black foreground. Touch geometry and spacing are unchanged.

`AppleButtonGlassScope` supplies a **separate page-local LiquidState**, independent of main dock/Search state and stable over recomposition. Its only sources are passive background/artwork leaves: collection base/header backdrop/cover; artist backdrop/hero image-video layer; expanded browse black background; full-player blurred artwork layer. Scrolling content or any parent containing buttons is deliberately **not** recorded into the same state. The shared Share/More pill is one effect, with its inner icon buttons opting out of a second effect. Foreground feedback, controls, lyrics and menus are not sources. No extra decode, URL, artwork cache key, blur strength, playback callback, dependency, or platform API was added.

Both the existing Search/dock surfaces and new page buttons now call one `LiquidScope.appleLiquidMaterial` configurator, retaining **4dp frost / 0.25 refraction / 0.25 curve / 0.10 edge / saturation 1 / dispersion 0** and the same neutral tint/fallback. Round controls retain CircleShape; other existing outlines are retained. Text links/list-row hit targets are not turned into giant glass buttons. Glass over plain black (expanded shelves) naturally has little to refract; no new artwork is fabricated. The old paint-only material remains solely as a fallback for callers outside opted-in page scopes (including legacy paths). Mini-player source/blur handling and Search/dock wiring are unchanged.

Verification remains static syntax/resources, wiring/source placement review and diff checks only; **no build, tests or GPU/device rendering run**. In addition to Search navigation checks, verify album/playlist Back/Share/More, shuffle/play/library, selection/search mode, artist hero scroll/stretch/video, subscribe and row menus, expanded shelves, and full-player More/Like/transport/lyrics-long-press/output/queue. Check bright imagery, neutral/missing artwork, disabled states, text contrast and frame pacing with multiple visible effects. Liquid hardware/fallback support is unchanged.

## Subtle outline, supported capsule lenses and retained-frame guard

User reported excessive white rims, weak refraction and a transient shape/text behind the Search music pill which disappears later. The preceding viewport-only mitigation was not sufficient on their phone.

- Shader `edge` is now **0** to remove the broad highlight band; a single **0.5dp white line at 16% alpha** replaces it. Removed the Search/dock gradient rim and sheen, and the compact music pill's extra PlayerSheetSurface border. Shared page button and fallback outlines use the same hairline. Noncompact mini-player border is retained.
- **Frost stays 4dp; refraction and curve stay 0.25 each.** They were not reduced by the frost change. Dispersion remains 0, saturation/contrast 1 and neutral tint unchanged.
- Upstream 1.1.1 `drawUtil.kt::normalizedCornerRadii` only recognizes CircleShape and RoundedCornerShape, returning zero radii for custom Shape types. The visible custom `AppleContinuousPillShape` is now mapped to an equivalent `RoundedCornerShape(50)` **for the shader only**. Existing clipping stays unchanged. Circles/default 30dp glass already use supported shapes. This corrects capsule lens geometry but does not prove how strong its distortion looks on-device; 4dp frost can still soften visible details.
- Source modifiers register window bounds with a lifecycle-aware Modifier.Node; detaching removes the registration. AppleGlassSurface only mounts Liquid while a nonempty source overlaps its window bounds. Otherwise a neutral fallback is drawn, not a cached effect. A change in source viewport geometry or mini-player track key recreates just the effect node/cache (not artwork, metadata, callbacks or the whole player).
- This addresses the library's no-overlap early return retaining previously recorded pixels. **It does not confirm that the user's artifact was that cache issue**; a rendering capture/device check is still required. Actual content showing through glass is intentionally retained, not hidden by another opaque footer slab.

Added pure shader-outline/overlap/hairline policy fixtures and static guards; no build, Kotlin test execution or phone/GPU verification. Check first Search entry, immediate history/result changes, IME open/close, mini-player track changes, player expand/collapse, navigating away/back, rotation and background/foreground; verify no transient retained shape and a single thin outline. Confirm actual lens displacement against scrolling textured content on API 33+ and the documented older-device fallback.

## Scope correction: only previously frosted controls

The user clarified that “every button” meant **every button that already had the frosted treatment**, not adding glass to previously plain controls. This supersedes the broad rollout description above:

- `AppleIconButton` once again uses glass **only** when explicitly passed `glass = true` (including `AppleRoundButton`). Having a page-local sampling state no longer opts every icon button in.
- Album/playlist, artist and expanded-shelf Play pills return to their original opaque white fill / black foreground. Their exact pre-rollout action implementations are restored.
- Plain full-player previous/play/next, Lyrics/Output/Queue, row menus/likes and other unflagged icon controls return to their original plain styling. Their callbacks, selected states, long press and dimensions are unchanged.
- Previously frosted Back/Share/More, Shuffle/library/subscribe circles, grouped Share/More pill, full-player explicitly frosted More/Like and existing Search/dock glass surfaces keep Liquid.
- Keep page-local passive source scopes, 4dp frost, 0.25 refraction/curve, shader capsule correction, subtle hairline and stale-sample guards. Typography, Search alignment, artwork and playback loading fixes are not reverted.

Static checks compare restored action/control implementations with `ae73911` (before the broad rollout), plus Kotlin syntax/resource/diff checks. No build, Kotlin tests or phone rendering run.

## Milky-glass visual reference (`image-20.png`)

The supplied reference shows translucent, softly frosted glass carrying the background's colours, a light veil and a thin edge—not smoked/dark bubbles or a broad white bevel. The existing material is tuned in that direction:

- Replace the hardware glass's 12%-black tint with a **14%-white neutral veil**. Do not paint the reference's green: actual underlying content still provides colour.
- Add a very restrained vertical material sheen (white alpha 6% / 1% / 3.5%), applied **before** foreground content. Shared page buttons and Search/dock surfaces use the same finish, rather than different materials.
- Keep **4dp frost, 0.25 refraction, 0.25 curve**, saturation/contrast 1, dispersion 0, shader rim disabled and the **0.5dp / 16%-white hairline**. No additional wide bevel/glow/shadow is introduced.
- Retain existing shapes, white/grey app foreground, solid primary Play pills, plain buttons, callbacks and dimensions. The reference's dark glyphs on a bright scene are not imposed on this predominantly dark UI. Legacy/fallback material remains contrast-filled when sampling/effects are unavailable; no fake refraction is substituted.
- Keep source-overlap/cache guards, capsule lens mapping and Search background/field work unchanged. This styling pass does not claim to resolve the previously reported transient artifact.

Updated material policy fixture plus static syntax/resource/diff checks only. No build, test execution, phone/GPU rendering or pixel-perfect/native-Apple optics claim. On-device comparison is needed against dark history/results, bright album/artist artwork, video, empty backgrounds and larger text to check the lighter veil's contrast. Only previously frosted controls receive Liquid.

## Original clear preset restored, live settings and local foreground contrast

This supersedes the previous paused/milky material tuning. The requested defaults are now persisted settings: **Frost 0dp, Refraction 0.25, Curve 0.25, Edge 0.10, Saturation 1.00, Corner 30dp, Dispersion 0**. The white veil is removed in favour of the original 12% black tint and restrained clear sheen. The existing 0.5dp hairline remains; no extra controls were converted to glass. Solid Play buttons and plain transport/row controls remain plain.

**Settings → Appearance → Liquid Glass · Preview and sliders** (modern layout enabled) exposes all seven parameters, numeric values and Reset original preset. Settings persist across launches and feed `appleLiquidMaterial` for existing glass scenes. The preview uses that production material, with a fixed 260dp independently scrollable light/dark/coloured patterned scene *behind* stationary pills. Source and effect are siblings with their own preview LiquidState. Corner controls default glass radii; circles and fixed continuous capsules retain their geometry.

`AppleGlassContrast` adds a throttled 64×64 background-only luminance readback (capped at one capture per 200ms, with a 250ms draw refresh only while a composed glass consumer overlaps that source, including when child RenderNodes move without parent redraw). It samples the footprint of each glass control, accounts for the clear material tint and picks pure black or white at the contrast crossover. Unchanged luminance maps do not publish new state. The refresh pauses below lifecycle STARTED; detached sources remove samples. Pixels are neither saved nor transmitted. Search field/placeholder/cursor, Search and dock icons/labels, compact mini-player content, frosted icon buttons and grouped Share/More consume this scoped foreground. Plain controls outside glass retain their existing colours. Unsupported/opaque fallback material keeps white content. This is a coarse local contrast policy, not Apple's private rendering algorithm or a claim of guaranteed contrast over every fine-detail background. Frost/refraction may move colours differently from the un-refracted contrast thumbnail.

Reviewed AndroidX's `rememberGraphicsLayer`, DrawScope `GraphicsLayer.record(size, block)` and suspended `toImageBitmap` signatures. Static parsing, resource/symbol/duplicate-argument checks and contrast/preset wiring checks only; no Gradle build, Kotlin test execution, phone install, GPU sampling/performance or screenshot verification was run. Updated common fixtures cover original defaults, persisted tuning and black/white contrast selection; unrun.

Device checks: move bright/dark content behind pills in the preview and real Search/dock; verify colour switches, seven live sliders, reset/persistence, corner clamp, independent scrolling, keyboard/navigation, source detach, modern-off/TV and older-device fallback. Check frame pacing and battery/thermal behaviour with moving artwork before treating the sampling path as verified.

## White glass foreground (supersedes adaptive ink)

The user reversed background-dependent black text/icons. All glass-control text/glyphs now retain white (including selected Search filters, whose selection background is translucent rather than solid white). The contrast thumbnail readback, draw-refresh ticker, source consumer bookkeeping and related file were removed entirely; no GPU/CPU background sampling runs for this feature. Existing grey/disabled white opacity remains. Solid non-glass white Play buttons intentionally retain their black labels/icons. The original clear preset, persisted seven sliders, reset and independently scrollable preview remain unchanged.

Static syntax/resource/symbol and wiring checks only; no build or device rendering/performance test.

## Modern player morph and root-header diffusion

The modern phone dock now uses one live Liquid surface whose measured bounds interpolate from the actual mini-player surface to the viewport. The mini-player no longer paints a separate stationary lens over a growing panel. Its foreground hands off to the actual full-player artwork, title, artist and play glyph recorded in reusable Compose GraphicsLayers. The sheet overlay interpolates their measured endpoints using the same physical progress as the container, including reversed/interrupted drags. Text scales uniformly instead of stretching its glyph widths. Only secondary chrome/background fades, with a smooth ramp starting at 22% of travel. Recording happens before that fade, not after a mid-transition visibility threshold. Queue/lyrics header destinations participate when those modes are retained. No separate timer or second bounds animation owns these elements.

The recordings use the current full-player leaves, not retained mini-player screenshots. Track changes therefore do not deliberately animate an old cached title/cover back into view. Layers are remembered/released with their composables; hidden full content is placed with an empty clip and remains inaccessible while collapsed. Existing media requests, full-player 180px backdrop blur, controls, gestures and playback owners are unchanged. Rendering behavior and layer costs still require device verification.

The subsequent motion review follows Apple's public [Designing Fluid Interfaces](https://developer.apple.com/videos/play/wwdc2018/803/), [Animate with springs](https://developer.apple.com/videos/play/wwdc2023/10158/) and [Build a SwiftUI app with the new design](https://developer.apple.com/videos/play/wwdc2025/323/) sessions: source-to-destination continuity, interruptible velocity-preserving springs, projected gesture endpoints and whole-control glass feedback. This is a Compose implementation of those behaviours, not Apple's proprietary transition/shader implementation or a claim to know Apple Music's constants.

Modern sheet motion now has a dedicated spring, separate from small controls: 0.50s response at unit mass gives stiffness 158, with damping ratio 0.86 and a 0.1dp settling threshold. These are app tuning values. A released gesture projects its endpoint using deceleration rate 0.99 and hands the actual density-converted velocity to the settling spring. Tap/reverse operations continue on the existing Animatable. Modern drag deltas start undispatched instead of queuing a new coroutine for a later dispatch. The physical expanded anchor remains viewport height, with 64dp animation headroom above it. Translation and a top-anchored vertical stretch cover overshoot without exposing a bottom gap. Drag input stays capped at the physical anchor. Legacy callers retain their existing motion/placement/material defaults.

The previous chrome modifier explicitly re-recorded the full expanded subtree in a new display list on every progress draw and did not draw it at all while collapsed. Chrome now fades through a retained graphicsLayer property; placement, empty collapsed hit-test clip and accessibility guard remain. Its leaves can record into their own layers while hidden. The shared-leaf moving flag and source-overlap flag use structural derived-state policies, so their consumers only change when the Boolean changes. Glass corner radius is read inside graphics/shader/draw scopes rather than composition. Source bounds still guard overlap, but moving valid bounds do not destroy/recreate the Liquid effect. The single lens still measures its actual interpolated bounds, rather than stretching a small raster or substituting a separate fullscreen panel. These remove identified redraw/recomposition costs; frame pacing and GPU costs remain unmeasured.

Dock height now starts at 48dp rather than 56dp. Both side-circle diameters use exactly the same density/font-aware height function; the host derives the reserved side insets from that diameter. Compact artwork and play/pause glyphs are both 32dp. The cover has a 12dp leading inset, moving it inward from the previous 6dp inset, and is vertically centred. Large fonts can increase all three surfaces together.

Home/Library keep a dedicated header source on Scaffold's navigation-content Box and sibling consumers in topBar. The header now measures the actual title bottom, keeps 32dp frost at full strength through the first 12dp below it, and fades into the clear bottom lens over the remaining skirt. The skirt is 32dp; title/account positions and navigation-content padding are unchanged. Both material shapes are rectangular and flush with the display edges, replacing the previously requested 30dp lower corners. The lower boundary retains **frost 0dp, refraction 0.25, curve 0.25, edge 0.10, saturation 1.00 and dispersion 0.00**, with a straight 1dp neutral rim. The temporary no-source fallback is translucent, not the previous near-opaque black gradient. These header values do not overwrite the user's persisted control sliders. Unsupported rendering paths still cannot supply runtime refraction.

Modern button response now collects raw Press/Release/Cancel events instead of collectIsPressedAsState, which can conflate a complete quick tap before a frame. A 0.48-damped, stiffness-450 spring and short-release velocity impulse drive up to 10% horizontal / 6% vertical expansion at pressure 1, with a white highlight. Glass/icon buttons, navigation/Search circles, collection/artist Play, lyrics, Library/profile controls and modern playlist/comments/credits/Replay sheet buttons share the response. Search filter pills now animate the entire material, not only their text; the search text field shares its input interaction source with its glass surface. Modern themes provide the elastic indication for other default clickables; custom controls with their own indication remain owned by those controls. Callbacks, enabled/selection state and hit-target layout are retained. Foreground remains white except for the existing solid white Play action's black label.

Home refresh retains its independent `refreshGlass` state, a leaf content source and sibling 52dp glass-circle consumer. Its modern reveal/clip origin moves 24dp up into the header diffusion, rather than revealing against a hard boundary below the title. The indicator container remains transparent; legacy refresh positioning is unchanged. Do not point header, refresh, dock or button effects at their own ancestor's LiquidState. No source/effect same-state nesting is introduced for the expanding material.

Validation is limited to source inspection, Kotlin syntax parsing with the parser's existing annotated-function-type limitation normalized in memory, API-signature inspection and `git diff --check`. The obsolete dock-height UI constant test was removed rather than repinned, following this repository's no-UI-test rule. The user subsequently confirmed that shared Android compilation passed at `734e2c5`; Android compilation then reported a missing interaction-source import, fixed in `f1a88d5`. No Gradle build, Kotlin test run, frame-time measurement or Android/GPU rendering verification was performed for this follow-up. On-device checks must include tap-expand, slow drag, interrupted/reversed drag, fling, collapse/Back and dismiss/stop; track changes while expanded; queue/lyrics/video/guest modes; large fonts; textured artwork scrolling across both header edges; short taps versus long presses; refresh; and Modern OFF. This is a reference-inspired transition, not Apple's native glass or a verified performance/pixel-perfect claim.

## Compact, uniformly frosted Home/Library header

This supersedes the split clear-lens/diffusion header above. The Home/Library row remains 64dp plus its status-bar inset, but its 32dp lower skirt is removed. Title/account/action positions do not move. There is one rectangular, screen-flush frosted material over the entire bar, with no downward diffusion mask or separate clear bottom strip. A 0.5dp low-opacity separator replaces the previous pronounced rim. The header uses 32dp frost, 0.18 refraction, 0.25 curve, 1.08 saturation, zero dispersion and a restrained dark tint/neutral sheen. It does not overwrite the persisted preset for other glass controls.

The material is measured 40dp beyond each vertical edge and then clipped to the visible header. This lets nearby scrolling content contribute real sampled colour to the blur, rather than painting an artificial coloured glow or clamping the blur at the visible bottom edge. The effect is still a sibling of the full navigation-content source. That source includes page text and images, so both pass through the same effect when scrolling behind the header. The header's own title and actions are drawn afterwards and intentionally remain white and sharp. At this revision, smaller button scenes still used artwork/background-only leaf sources. The text-sampling follow-up below supersedes that limitation. No text-only exemption exists in the shader itself. Supported paths provide sampled frost/refraction; older devices retain the library's existing limitations.

## Opening-only preparation and shared-leaf availability

The closing spring is unchanged. Source review found that the retained player restarted its presentation StateFlow collectors together when opening left the collapsed anchor. Modern phone player presentation subscriptions now stay current while the host screen is visible, including while collapsed. This changes observation of existing state, not playback ownership or data-fetch requests. The previous activity gates for position, lyrics fetching, marquee, canvas and explicit video presentation remain in place. Legacy/desktop/TV callers without the morph context keep their previous collector activation policy.

The shared overlay also retains the live mini-player leaves in small GraphicsLayers. If an expanded leaf has not recorded yet, or the full artwork frame has not decoded, the source leaf continues along the same measured geometry instead of disappearing until a destination draw. Full artwork reports readiness only when its matched frame exists. Layers are remembered/released with their owners, and stale callbacks from a disposed/alternate mode cannot overwrite another owner's bounds. There is no bitmap readback, fabricated artwork, fixed delay, extra animation clock or spring-duration change. These changes address concrete opening-only preparation/availability costs, but do not establish the cause of every dropped frame.

Validation for this revision is source inspection, Kotlin syntax/resource/import/argument checks and `git diff --check` only. No Gradle build, Kotlin tests, phone rendering, frame-time or GPU measurement was run. Device comparison must check the first expansion after playback starts, repeated opens versus closes, opening immediately after a skip, a cold/unavailable cover, retained queue/lyrics modes, background/resume, scrolling small text and bright artwork behind the shortened header, refresh emergence, large fonts, and Modern OFF. A smooth/opening performance claim still requires that comparison.

## Include underlying text in local button glass scenes

The page-local button scenes now register passive text content alongside their existing artwork/background sources. Album/playlist titles, subtitles, metadata, footers, track numbers and track-label columns participate. Artist names/verified wordmarks, biographies, audience metadata, section headings, release/shelf labels and browse-row text participate. The full-player title/artist block, lyrics header/body and queue labels use passive source regions as well. Home/Library headers, Search and the navigation dock already use complete page/viewport sources, so those paths are not given duplicate text sources.

Sources are text leaves or passive content regions, never a wrapper around the glass controls that consume that same scene. A local source still draws the original content normally; only its sampled copy passes through a glass consumer's refraction/frost settings when the regions overlap. Control-owned foreground labels/glyphs remain sharp and white, while underlying text is eligible for the same effect as artwork. No fonts, layout geometry, persisted material values, foreground contrast sampling, bitmap readback or playback/motion behaviour changes. Outside a local modern button scene the source helper is a no-op.

Static syntax/resource/import/argument checks and `git diff --check` only. No build, test execution, device rendering or performance measurement. Device checks should scroll small and large text across glass edges on album/playlist and artist pages, compare with artwork at clear/frosted presets, check lyrics/queue/player labels, and verify that control glyphs remain sharp without recursive/doubled glass content. Layer costs and older-device effect limitations still apply.

## Home capture opacity

The Android dock source used a transparent Column over the navigation scaffold's opaque background. Home rows leave transparent gaps around their artwork and text. Blurring that transparent sample and compositing it over the unchanged page can leave sharp original content visible underneath. Search already records its black background inside its source.

The dock and Home/Library header captures now include the navigation background inside their recorded content. This replaces the sharp underlay with the sampled material instead of adding a translucent blurred copy over it. The header keeps its requested fixed frost; dock controls still read all persisted glass settings. Foreground text/icons, dimensions, source/effect separation and player morph geometry are unchanged.

Validation is static only. No build or device rendering was run. On the phone, compare Home, Search and Library with the same nonzero frost setting, scroll artwork and text behind the dock/header, and check clear frost, expansion/collapse and Modern OFF.

## Song long-press feedback: no white wash

The shared modern `AppleBouncyIndication` no longer paints its pressure-driven
white gradient over song/card content. Its existing spring, enlargement scales,
release impulse and cancellation remain unchanged. Keyboard-focus and mouse-hover
feedback are retained, as are the separate sheen effects owned by dedicated glass
buttons. This removes the white overlay during a held song press without removing
the enlargement animation or disabling the row's interaction indication.

Static source inspection only; no builds/tests or device rendering verification.
