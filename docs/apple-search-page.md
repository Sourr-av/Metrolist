# Modern mobile Search

## Scope and user decisions

The opt-in modern mobile Search replaces expressive/scalloped surfaces with circular icon buttons and artist photos, pill search/filter controls, rounded category tiles and rounded-square album/song art. The user chose real browse categories and a bottom search field. The legacy setting-OFF, TV and desktop layout paths remain in place. Home, Library, artist/album pages, mini-player, full player and bottom tabs are not redesigned here.

`ui/screens/SearchScreen.kt` makes an early `modernCollectionLayoutEnabled()` branch to the search-only implementation in `ui/apple/AppleSearchScreen.kt`. The legacy body and shared legacy SearchBar are otherwise unchanged. SF typography comes from AppleStyleTheme; the existing scoped neutral colour scheme keeps controls white/grey rather than red, primary-coloured or artwork-tinted. The modern search content is black, following the two dark reference states; this is not a new app-wide light/dark theme.

## Three states

- **Before typing:** large Search heading and a two-column category grid (20dp side inset, 12dp spacing, 1.75 aspect, 14dp corners). The real `FEmusic_moods_and_genres` browse endpoint supplies titles, IDs and params through the existing repository/parser. Only BrowseItems are used, deduplicated by ID + params. Real source thumbnails display where present. Navigation-button categories currently often have **no thumbnail**, so their tiles remain neutral rather than pretending to have Apple editorial photography. No generated images, Apple-exclusive category names, fabricated profile avatar or fake Library scope switch is introduced. Category loading, empty/failure retry, session-change cancellation and blocked-content filtering are supported. Grid rows are lazy; data loading is remembered at the screen level rather than tied to a tile's visibility. Categories are not persisted to the DB or a new disk cache.
- **While typing:** compact query suggestions followed by the source's recommended items; no oversized Suggestions/Recommended cards. Query rows can submit or insert a suggestion, and artist rows use the existing verified Apple profile resolver. Every edit on modern mobile opts into `onModernQueryChange`: requests begin with one nonblank letter, retain the existing 300ms debounce, cancel superseded work and verify the current query/submission before publishing. Previous-letter suggestions are cleared immediately. This is a suggestion request, not a full search per keypress. Source matches depend on the response; the UI does not synthesize recommended items.
- **After Enter:** horizontally scrollable neutral pill filters and flat, separated 52dp-artwork result rows. All source filter types remain available subject to existing hide-video/hide-podcast preferences. Unfiltered source summaries are flattened in rank order and deduplicated by type + ID; filtered pages use only their filtered results. Loading, empty, retry and continuation loading remain wired. Source ranking is retained, not recomputed by the UI.

The Apple Music/Library segmented scope control is intentionally not shown: there is no new Library-search mode in this change. The existing online catalog remains the data source. Album/song art stays square; only artist photos are circular. Existing enabled-miss neutral Apple-artist fallback and image-setting-OFF behavior are unchanged.

## Input, actions and insets

The bottom pill uses the existing query, submit, clear, voice input and focus callbacks. Android passes its existing max(IME inset, mini-player inset); the field sits above that space with 8dp breathing room and reserves its own height from the list. The mini-player and tabs keep their own existing placement. This does not claim a replica of Apple's unified player/search dock. The keyboard is no longer automatically opened on an empty modern Search screen, so the browse state is visible first. Existing initial-query/link/voice submit routing and submitted-search keyboard dismissal remain.

Music recognition is accessible through a circular button beside the field, replacing the modern screen's floating rounded-square recognition button. The microphone's voice-search/recognition preference remains wired. Close returns from submitted results or clears/dismisses active input. Existing long-press/More menus, menu anchors, swipe containers, current-song semantics, source navigation, queues and hide preferences remain available. Source category navigation carries browse params verbatim. SongMetadataState is applied for displayed song metadata. Recent history/items remain below categories, including existing removal/clear callbacks and confirmation before deletion. Existing menus retain library/save/download actions; there are no fake new actions.

## Validation and device handoff

Added source-only fixtures:

- `AppleSearchPresentationTest`: rank-preserving deduplication, distinct item kinds with identical IDs, no unfiltered-results leakage while loading a filter, and real category params/artwork preservation.
- `ModernSearchQueryStateTest`: clear previous-letter suggestions without submitting and reject responses from an obsolete query/submission.

**No Gradle build, Kotlin compilation/test execution, live source fetch or device rendering test was run.** Tree-sitter syntax, referenced-resource, modern-gating/protected-source and whitespace checks are static only and cannot catch all Compose/API/type issues.

On the Nord 4, rebuild/install and check: empty Search with keyboard closed; category loading/navigation with params and retry; typing one letter, rapid edits/backspace and immediate Enter; late-response rejection; keyboard open/close and bottom-field visibility with/without a mini-player; suggestions insert vs submit; all result filters including video/podcast, continuation and retry; playback/menu/swipe/recognition/voice actions; history removal confirmations; missing category thumbnails and Apple artist image miss; font scaling and landscape cutouts. Confirm modern OFF still uses the old search layout. Actual source/category availability and dock spacing require device verification.

## Search footer refinement: recents first, bottom filters and stacked music

Supersedes the original ordering/recognition/Close description above:

- Recent queries and recently searched items now precede the category grid. Confirmation before removal/clear remains.
- Submitted filters sit at the bottom of the content area. Below them is the music pill, then the input row: **Home circle · search field · Voice circle**. The small in-field clear action remains; the outer X and standalone recognition icon are removed. Voice launches the existing speech-search flow even if the older voice-vs-recognition preference was OFF; long-press Voice still opens music recognition.
- On Search only, the Android music sheet becomes full-width (12dp side margins) and is lifted by the **measured** input-row height. Shared `LocalAppleSearchDockLayout` carries platform-free bottom inset/player-space metrics to avoid counting the old dock inset twice. The search footer reserves the player footprint exactly once. The Search-specific player shows Next again because it has the width; other pages retain the three-part dock and the existing contextual left-button policy.
- Keyboard open: the music row remains hidden, the footer reserves no player footprint, and Home/search/Voice sit above IME. No-media Search uses a full-width Not Playing placeholder above the input row without duplicating another set of side circles.
- Home uses real `navigateToRoot(Screen.Home)`. Back remains the platform/navigation gesture; it is not replaced by a fake Home icon.

### Continuous corners

`AppleContinuousShape.kt` supplies an original continuous-corner path for modern search/filter, dock music/idle and modern collection/artist action pills. Each corner uses two symmetric cubic Beziers, zero curvature at straight-edge joins, and matching tangent/curvature at the cubic midpoint (G2 geometric continuity). Real circular icon buttons and artist photos remain circles. This is **not Apple's proprietary path**, native Liquid Glass, or a claim of exact screenshot rendering.

`PlayerSheetSurface` gains an optional `continuousCorners` flag, default false. Only the modern compact dock opts in; its existing morph uses the same curve with a shrinking corner radius and ends square at full expansion. Legacy/expressive surfaces retain their old shape branch. Approved full-player controls, colours, typography and geometry are unchanged. Static source checks and analytic curve arithmetic only; new `AppleContinuousShapeTest` fixtures were added but not executed. No compilation, build, device/pixel or GPU verification.

Device checks: recents order; bottom filters and reachability; Home/Voice/clear and voice unavailable handling; one music row above the search row (not another music/side-button row below it); loading/Next/swipe/expand/back/stop; empty player; keyboard open/close; large system text and landscape/rail fallback; smooth border clipping and morph; modern OFF. Footer/player vertical alignment needs verification on the Nord 4.

## Glass readability, capsule correction and transparent footer

Supersedes the hand-drawn two-cubic G2 corner approximation above. Research reference: [phamfoo/figma-squircle](https://github.com/phamfoo/figma-squircle), specifically `src/draw.ts` and `src/index.ts` at commit `45622dc2e9b23d69a44be673d15d1152c50df8d8` (MIT, Copyright 2021 Tien Pham; notice preserved in `docs/licenses/figma-squircle-MIT.txt`). The equal-radius Compose adaptation budgets smoothing against available corner space. At the half-height radius used by a pill, smoothing falls to zero and uses a normal circular-ended capsule. Smaller-radius sheet transitions use Figma-style cubic/arc smoothing. The previous forced-squircle endcap was visibly too square. Neither Figma nor this approximation establishes Apple's private implementation or exact native Liquid Glass geometry.

Search now renders its list across the viewport and overlays the footer without an opaque strip. The list has footer-sized end padding so the last row remains reachable. `AppleGlassSurface` samples a recorded scene graphics layer at each surface's measured root-relative position, blurs only those sampled pixels (~24dp platform blur), mildly magnifies/displaces the sample as a lens approximation, and adds neutral dark contrast fill, graduated sheen and a highlight rim. Foreground text/icons are rendered separately and remain sharp. The selected filter is deliberately an opaque high-contrast capsule. Home/Voice remain real circles. No claim of physically accurate refraction, chromatic dispersion, native Apple optics or an OS-provided material.

The glass scene is recorded from Search's list (excluding its own footer), or from the normal navigation page for the other bottom dock routes. Recording guards prevent recursive self-sampling during retained-page transitions. The existing platform blur boundary is used; pre-31 Android avoids sharp text bleeding through an unblurred sample and uses a high-contrast filled fallback. No added dependency, screenshot polling, pixel readback per frame or Android API in commonMain. Graphics layers live with the remembered host composition. This path needs Android rendering/performance verification.

Search, Home, Library, Voice and placeholder music icons initially used original rounded-stroke 24-unit drawings (`AppleChromeIcons`). Those drawings are superseded by the requested [SF Symbols subset](apple-sf-symbols.md). Modern Search's host navigation/root background is explicitly black so its status-clock region no longer reveals the theme's different surface colour. Legacy/desktop/rail paths retain their existing rendering.

The compact music pill gets the same sampled glass surface, but **its artwork source/blur treatment is not changed**: the user clarified that the reflected artwork problem belongs to the full-screen player. No mini artwork request or playback behavior was replaced.

Static syntax/resources/protected-source/diff checks only. Replaced corner fixtures with capsule/budget/morph-outline tests; not run. Device checks must include busy light/dark content under the footer, pill contrast while scrolling, no dark rectangular bar, capture alignment after navigation/rotation, recursion/flicker, pre-31 fallback, keyboard/Voice/Home, and player expansion/morph. No build, compilation, GPU/frame timing or phone rendering validation was performed.

## Liquid library replaces custom glass sampling

The user supplied FletchMcKee/liquid. `AppleGlassSurface` now uses pinned Liquid **1.1.1** (`rememberLiquidState` / `liquefiable` / `liquid`) rather than the previous custom recording/scale approximation. Search uses its own stable source/effect state, separate from the main navigation dock, including while pages are retained during transitions. Existing rounded pills/icons, Home/Voice actions, transparent footer, black status region and player artwork fixes remain. See `apple-liquid-glass.md` for the source graph, shader parameters, upstream API/fallback support and required device checks. No dependency resolution, build, tests or phone rendering were run here.

## Search pill ghosting and vertical alignment correction

The glass source is now the **full-height content Column**, with `clipToBounds()` and an explicit black background inside the recording. It includes the heading/list and empty viewport pixels, but not the sibling footer or mini-player. Previously only the transparent LazyColumn was registered. This supplies valid, opaque, correctly bounded pixels across the floating player/control area rather than relying on a partial/transparent source. This does **not** restore an opaque footer bar: actual list content still scrolls behind the controls. Search/main/page button Liquid states remain separate.

Upstream Liquid 1.1.1's `recordLiquefiablesIntoLayer` can return without recording a new layer if no source overlaps the effect; a previous effect layer can therefore remain when sources stop overlapping. Providing a complete viewport removes that source gap in this screen. This is a source-level mitigation, **not confirmation that the screenshot's blurred shape was a retained frame**: real underlying list text can also show through 4dp-frost glass. Check by scrolling and changing history/results, then navigating/rotating/opening the keyboard. No app data/history is cleared or hidden as a workaround.

The bottom field now has a centered Row and one minimum-52dp, vertically centered decoration slot for both the hint and editable text. The previous outer 14dp field padding is removed; icon, hint, entered text and clear control share the same center. The slot can grow for large fonts. Mini-player metadata and its per-line marquees are explicitly clipped to prevent text drawing beyond its assigned area. Artwork loading/background blur, player metrics, actions, filters and insets are unchanged.

Typography: body/Search row style requests real Regular (400) rather than Medium; mini-player title requests real Medium (500) rather than Semibold. Headings remain Bold. See `apple-typography-audit.md`. Static checks and added policy fixtures only; no build, test execution or phone rendering verification.


## Bottom-pill icon sizing

Navigation, mini-player and Search-footer glyphs now share a 24dp icon box. This includes Home/Library, Search, microphone, clear, play/pause, Next and the idle-player icons. Album artwork remains 32dp in the compact dock and 40dp in the standalone mini-player. Pill geometry, touch targets, playback callbacks and full-player controls are unchanged. The mini-player play/pause glyph remains unclipped.

Static Kotlin parsing, sizing/caller inspection and `git diff --check` only. No build, tests or device rendering checks were run.

## Coordinated dock transition and compact spacing

The Android modern dock now shares one spring-driven progress state with the Search footer. The existing music sheet rises by the measured search-row height while its side insets interpolate to 12dp; the input row fades/slides into the space underneath. Side navigation circles stay at their original bottom position and fade out instead of jumping upward. Sheet anchors still update only for the destination/metrics, not on every animation frame; a layer translation compensates for the anchor change and tapers away as the player expands. Standard Compose duration scaling applies. Keyboard-open and no-media paths retain their existing layout behavior.

The compact music pill keeps 32dp artwork, 24dp controls and 48dp control touch targets. Its 12dp artwork inset matches the final control's 12dp glyph inset inside that target, rather than adding another 8dp to the control edge. The standalone mini-player is unchanged.

Collection loading returns before the toolbar scaffold. Its glass indicator samples a dedicated, current black loading scene through Liquid instead of explicitly clearing the backdrop; it does not sample the previous destination or its own spinner. Home featured cards no longer reserve two empty description lines; nonblank playlist descriptions remain, with natural height.

Static Kotlin parsing/argument inspection and whitespace checks only. No build, tests or device rendering checks were run. Verify Search enter/exit, rapid direction changes, expanding/dragging the music sheet mid-transition, IME, no media and system animation scale zero on device.


## Search controls match the Home dock height

Search's field, Home circle and Voice circle now use the same `modernNavigationDockHeight(LocalDensity.current)` as the Home dock instead of independent 52dp surfaces. At default font scaling all are 48dp tall; they share the existing font-scale-aware height policy at larger text sizes. The single-line field's outer surface, inner row and text/hint slot use that same height, retaining centered text and the existing 24dp glyphs. The 8dp gaps and 12dp outer margins are unchanged. The host's first-frame row-height estimate now uses this dock height plus the existing 14dp vertical footer padding; measured row height still drives the player lift and footer reservation. Input, clear, Home and Voice callbacks and keyboard behavior are unchanged. No menu changes while awaiting the user's iPhone reference. Static checks only, no builds/tests/device verification.


## Search Home touch-routing correction

The home-screen navigation circles used alpha to fade away on Search but remained placed in a higher-z sibling dock over the Search footer. Alpha alone does not remove a pointer hit target. Once the Search transition reaches its endpoint, that dock is no longer placed when media is present, so its invisible side controls cannot intercept Search's real Home/Voice controls. It remains composed for a smooth reverse transition and still draws during the entry fade. The Search Home callback continues to use the existing `navigateToRoot(Screen.Home)`; no new navigation stack is created. Verify with media, without media, IME open/closed and after repeated enter/exit. Static inspection only; no build/tests/device verification.


## Idle section order

The modern mobile Search landing page shows **From recent searches** (recent media) before **Recent searches** (query history), beneath the existing Search title. The recent-media visibility setting, stable lazy-list keys, clear/remove actions, playback actions and query insertion behavior are unchanged. Empty/hidden sections remain omitted. Submitted results and live suggestions are unaffected. Validated by static source inspection and Kotlin syntax checking only; no build/tests.


### Horizontal recent-media shelf

“From recent searches” is now a horizontally scrollable lazy shelf of 144dp artwork cards, with titles and media/artist subtitles beneath. Artist art remains circular; other artwork is rounded-square. The shelf stays above the vertical recent-query history. Stable media keys, current-song semantics, unavailable-state dimming, explicit labels, tap-to-open and long-press/secondary-click menus remain; the 40dp remove control is a sibling overlay rather than part of the open target and retains its confirmation. Hide/clear behavior is unchanged. Search suggestions and submitted-result rows remain vertical. Static inspection/syntax checks only; no build/tests.

## Lower Search backdrop and Play-column alignment

The Search footer now has a separate, non-interactive backdrop **sibling** above its full-page glass source and below floating controls. It samples the page with 28dp frost, no lens distortion or rim, and a smooth top alpha mask plus progressively stronger black readability shading. Its height follows the measured Scaffold footer (including the mini-player reservation/IME inset) plus 48dp top transition, so sharp list text no longer competes with the mini-player/search controls. The search field, Home/Voice pills and mini-player remain sharp and independently glass-rendered; none are captured into this blur effect. Fallback shading remains on unsupported blur paths. Bottom content padding still lets all history/results scroll above the footer. No pointer handler is added to the backdrop.

On the Search dock, the mini-player's Play/loading centre now matches the recent-query Plus centre: **76dp from the logical trailing page edge**. History: 16dp row margin + 40dp remove + half 40dp plus. Player: 12dp host margin + 4dp inner margin + 40dp Next + half 40dp Play. Search actions use contiguous 40dp targets and retain 24dp glyphs; non-Search dock/legacy spacing, targets and glyph sizes are unchanged. Play/pause, loading, Next enabled state and player morph endpoints are preserved.

Static checks only, no build/tests. Check alignment on a settled Search page, playing/paused/loading, Search transitions, RTL, fonts, keyboard and no-media state; confirm the frosted footer transitions smoothly, controls stay sharp/clickable, the last search item scrolls clear, and Home/Voice/mini-player gestures still work.

### Two-line recent-card metadata correction

Recent-media cards now keep the title to **one non-wrapping marquee line**. Line two contains the media type/artist subtitle with the explicit marker inline after it; the marker no longer occupies a third line. The subtitle also marquees within its allotted width, leaving the explicit marker visible. The 144dp artwork/cards, media keys, remove overlay, tap/long-press actions and unavailable/current-song semantics are unchanged. This applies only to the horizontal recent-media shelf, not vertical suggestions/results. Static validation only; check a long explicit song title, long/multiple artists, non-explicit tracks and other media types with large fonts.
