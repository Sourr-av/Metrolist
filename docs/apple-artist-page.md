# Modern Apple-style artist page

Branch: `arena/53e64247-metrolist`. Starting point: `8bcf7c5`.

This is an Android/mobile, non-TV modern-toggle implementation using the supplied visual references for layout and hierarchy, not a pixel-perfect claim. The existing desktop/TV gate is unchanged. Later refinements arrange a compact centered Shuffle / Play / Subscribe-star group matching album controls (40dp sides, 132×40dp Play pill, 12dp gaps) and replace the plain header name with an optional real Apple artist wordmark. Both the name/logo and the listener count are horizontally centered; their bottom offsets and hero height are unchanged. No sandbox Gradle build, install, phone render, Kotlin test execution, GPU benchmark or spring-duration measurement was performed.

## Ordered section checkpoints

1. `ecf1066` — full-bleed square hero slot, existing matched Apple media, neutral fallback and glass back/star/more navigation. Concert badge omitted: there is no concert feed in the current artist model.
2. `35a9ff3` — custom top-only pull stretch. Raw unconsumed downward motion maps 1:1 into extra height, capped at 40%; scale is 1.0–1.10. One return spring drives height and scale. Damping 0.65, stiffness 700, approximately 300ms visual target (not measured). The final integration adds arithmetic helpers/tests. No fixed Nord 4 geometry.
3. `db7db8a` — white SF Display large-title token over a black lower hero gradient, including no-photo fallback. Subsequent refinement overlays the real monthly-listener count in the existing gap beneath the title without changing the title or hero geometry. Recognized counts display in millions; unfamiliar localized units retain their source text rather than guessing a magnitude.
4. `04297d7` — circular neutral Play/Shuffle and subscription control, and retained Mix/Refresh/Unblock routes. Neutral controls intentionally replace Apple's red. Subsequent refinement removes Mix/Refresh from modern actions, initially retaining their old row height; the subsequent proportion refinement removes that empty row to bring the content closer; an error/loading retry remains available.
5. `31a2f98` — Top Songs: horizontally paged two-column preview, 52dp covers, real explicit flags, current-song semantics, like/more/long-press and existing swipe container. Up to eight preview tracks when a full browse route exists; otherwise all supplied tracks remain accessible across two columns. Queue callbacks retain the original server section key and complete host queue. The final integration adds unavailable-item dimming and explicit-badge accessibility.
6. `10eb0be` — Latest Release card, full-size artwork, real year only, plus/check library toggle through existing AlbumLikeState and real loaded album songs, play/menu and album artwork navigation. No new database schema or reset. Save is a user-triggered operation; no phone data has been changed by the agent.
7. `ea4e15c` — album/single shelves, response-provided headings, same AppleFullArtwork 1600 request/key, album artwork transition sources and pagination.
8. `b485aa6` — related-artist shelves when actual ArtistItem sections are present, existing avatar data, navigation/long-press and pagination. These avatars never feed the main hero.
9. Final About/integration commit (hash reported in chat) — real bio, four-line expand/collapse, optional subscribers/monthly audience/views, existing About route; neutral rendering for remaining supplied video/library/mixed shelves so they are not dropped. Adds artist-only neutral theme for caller-provided continuation/swipe content, final integration fixes and static regression checks.

## Files

Under `shared/src/commonMain/kotlin/com/metrolist/shared/`:

- `ui/screens/ArtistScreen.kt`: marked modern dispatch; legacy body and old layout call retained byte-for-byte. Adds optional artist-release save inputs for the modern branch.
- `ui/apple/AppleArtistPage.kt`: modern page assembly/order, media loading and video callbacks, lazy scrolling, top glass navigation and supplied shelf/browse/continuation wiring.
- `ui/apple/AppleArtistHeroStretch.kt`: named motion constants, top-only nested scrolling and one spring; no normal-scroll consumption when not stretched.
- `ui/apple/AppleArtistActions.kt`: neutral actions and existing callback wiring; Mix/Refresh removed; album-sized compact controls and no empty action row, with 12dp top/8dp bottom padding.
- `ui/apple/AppleArtistName.kt`: independently load/decode the verified artist header logo, preserve PNG alpha/colour, fit without cropping, and retain the accessible text name on absence/error.
- `ui/apple/AppleArtistAudience.kt`: conservative monthly-listener count formatting in millions; no subscriber/listener substitution.
- `ui/apple/AppleArtistSongs.kt`: two-column song presentation and row callbacks/status/explicit semantics.
- `ui/apple/AppleArtistLatestRelease.kt`: latest release card, existing real year and library/play/menu buttons.
- `ui/apple/AppleArtistAlbums.kt`: full-artwork horizontal album/single shelves with artwork navigation sources.
- `ui/apple/AppleArtistRelated.kt`: conditional supplied related artists.
- `ui/apple/AppleArtistAbout.kt`: real text/counts and expandable bio.
- `ui/apple/AppleArtistOtherShelf.kt`: neutral preservation of additional supplied shelves and their routes, menus, swipes and pagination.
- `ui/apple/AppleArtistNeutralTheme.kt`: local equal-RGB Material colour scheme; does not modify global tokens or other screens/menus.

Other files:

- `api/artwork/ModernArtistLogo.kt`: bounded Apple artist-page HTML lookup and strict artist-header/ID/storefront parser; HTTPS Apple image PNGs only; runtime-only 15-minute/100-entry cache. No new artist search or popularity fallback.
- `api/artwork/AnimatedArtworkService.kt`: small separate optional-logo loader hook and cache clearing; existing media resolver/disambiguation logic untouched.
- `viewmodels/ArtistViewModel.kt`: expose the optional logo lookup to the modern Android host.
- `ui/apple/AppleArtistPhoto.kt`: pass the already name/ID-verified Apple identity/storefront to the name overlay. Hero image/video selection, native sizing and cache-key construction unchanged.

- Android `ui/screens/ArtistScreenHost.kt`: observe latest saved state only in modern mode; plus/check delegates to existing AlbumLikeState after loading actual album songs, with error and in-flight handling. Existing playback/download/menu wiring is unchanged. Also injects the optional name-logo loader.
- `shared/src/commonMain/composeResources/values/strings.xml`: new “Top Songs” and monthly-listener resources. Existing labels reused elsewhere; no translation catalogs edited.
- `shared/src/commonTest/kotlin/com/metrolist/shared/ui/apple/AppleArtistHeroStretchTest.kt`: cap, 1:1 pull and zoom-bound regression cases; added, not executed.
- `shared/src/commonTest/kotlin/com/metrolist/shared/ui/apple/AppleArtistAudienceTest.kt`: whole/compact count, missing/unknown input and small-count cases; added, not executed.
- `shared/src/commonTest/kotlin/com/metrolist/shared/api/artwork/ModernArtistLogoTest.kt`: synthetic artist-header fixtures for matching identity, missing assets/schema and rejected URLs; added, not executed.
- This report.

## Data and limitations

- No concerts, ticketing or nearby-show data is fabricated; badge omitted.
- AlbumItem has a year, not a full release date. The card shows only a supplied year. Existing repository latest-release selection is year-based/server-order for ties, not a verified day-level latest release.
- Related sections depend on the actual server response/offline availability. No empty or synthetic related shelf.
- Bio is the supplied YouTube description/host Last.fm fallback. Audience fields are nullable; each is omitted independently when absent. No invented genres, dates or listeners.
- Existing Apple image/video matching, selection, requests and cache are unchanged. Logo retrieval is separate and optional. No bundled media. Cold-start network delay can remain.
- Only album cards use the explicit 1600 request. Song and related-avatar images use the existing thumbnail component.
- Typography uses AppleStyleTypography exclusively; token definitions and font binaries are untouched. Display/Text threshold, tracking, real font weights and no-faux-bold policy stay centralized in AppleStyleTheme.
- Existing source-dependent artist links remain available through the existing item/artist menus, related cards and About route. Artist header star and Subscribe intentionally share the existing subscription callback.
- The new plus/check button saves/removes the album bookmark through the existing save routine. Existing explicit download actions remain in the unchanged menus; no new automatic-download policy is introduced by this button.

## Static validation

Kotlin tree-sitter syntax, resource-reference checks, XML parse/unique names, equal-RGB new colour checks, request/key guards, and protected-file/legacy-body comparisons passed. These are not Kotlin compilation or device verification. Player/mini/Home/bottom navigation/fullscreen video, shared typography/album-artwork helpers and Apple identity-selection logic are unmodified. The artist media result now also carries its verified ID/storefront for the optional logo lookup.

## Phone acceptance checks

1. Pull, build, reinstall, force-stop and launch the isolated debug app.
2. Modern on: check video/photo/missing-media artists, glass controls and title; no avatar/album fallback for missing hero.
3. At scroll top pull down gently, pull to the 40% cap, release, interrupt/repeat the spring, and reverse direction. Check centred zoom, no double bounce/OS stretch, normal upward fling and horizontal shelf/swipe gestures. Exact spring feel and timing need the phone.
4. Check Top Songs two-column spacing, E flags, unavailable rows, like/more/long-press/swipe, full browse and complete queue playback.
5. Check latest plus/check save, error recovery, release play/menu, album artwork navigation/return transitions, related navigation and pagination.
6. Check long/short/missing bios, expand/collapse and optional counts/About route.
7. Modern off: compare legacy rendering, pull-to-refresh, callbacks and menus with the prior build. Test mode switching with an existing list position.
8. Regression-check the existing player, mini player and fullscreen video without changing phone data.

```bash
git pull --ff-only origin arena/53e64247-metrolist && \
./gradlew :androidApp:assembleDebug && \
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk && \
adb shell am force-stop com.metrolist.music.debug.modern && \
adb shell monkey -p com.metrolist.music.debug.modern -c android.intent.category.LAUNCHER 1
```

No logcat is required for the first visual pass. If needed, existing ModernArtwork/ArtworkVideo diagnostics remain available; Control+C exits logcat. No uninstall, data clearing, database downgrade, or device storage operation is part of the handoff.

## Optional artist name logos

The runtime reads `artistLogo.dictionary` from Apple's `serialized-server-data` artist-detail header, **only after** the existing full-name/catalog matching has selected an Apple artist ID. It requires that same ID in both the page intent and artist header descriptor, and checks storefront when provided. It never uses an arbitrary embedded album/related-artist asset. Header PNGs retain their actual branding colours; UI controls remain neutral white/grey. No generated scripts/fonts, guessed URLs, screenshots, local logo catalog or bundled Apple files.

This is an undocumented page-data format, not a guaranteed logo API. Missing logo, changed schema, oversized page, timeout, HTTP/decode failure or unsupported host all leave the ordinary text title. Lookup and PNG decode are independent of the hero; no waiting for the logo before showing photo/video. Artist-image setting OFF also disables logos. Logo decode is capped to a 1600px longest edge for the overlay, with a separate `modern-artist-logo` key; this does not alter the native hero-photo or 1600px album requests. No Apple network response or logo rendering was verified in the sandbox.

Device follow-up: compare a logo-enabled artist (such as the supplied Zara reference) and a plain-name artist; confirm accurate branding and preserved transparency, name fallback while offline/with setting off, monthly listeners still below the name, no prior-artist logo flashing during navigation, and centered Play between working Shuffle/Subscribe-star controls.

## Proportion refinement after phone screenshot

Artist controls now match the existing album action dimensions and spacing without modifying the album implementation: Shuffle 40dp, Play pill 132×40dp, subscription star 40dp, 12dp between controls. A noninteractive right slot preserves Play centering only when subscription is unavailable. Removed the former empty Mix/Refresh row entirely; Unblock still appears only for blocked artists. Reduced outer action padding to 12dp top/8dp bottom. Centered both text-name fallback and real logo, plus the monthly-listener label, without changing the hero height or their bottom offsets. Static checks only; the new proportions still require phone verification.

## Inline bio, scroll-safe sharing and artist-origin full lists

- `ui/apple/AppleArtistBio.kt`: supplied description directly beneath the centered name/monthly-listener block and before playback actions; three-line preview with Show more/Show less. The lower About metadata section no longer repeats the biography.
- `ui/apple/AppleArtistPage.kt`: top-right artist star/menu removed. A single native Share action is anchored to the hero and hidden once scrolling starts; subscription stays beside Play. The persistent Back bar becomes opaque black on the first nonzero scroll offset, rather than waiting for the entire hero to disappear. Its blank area intercepts taps to prevent activating hidden underlying controls.
- `ui/screens/ArtistScreen.kt` and Android `ArtistScreenHost.kt`: optional share callback for the modern branch, using the existing artist share URL and Android chooser. Legacy artist/menu calls unchanged.
- `ui/navigation/Screen.kt`: `Browse.artistStyle`, default false for existing/restored non-artist routes. Android `MetrolistApp.kt` sets it on artist-to-browse navigation and carries it through nested browse destinations, without changing browse IDs, params, titles or video flags.
- Android `BrowseScreen.kt`: forwards the origin flag and existing play-all/shuffle/like callbacks. Its menus, swipe wrappers, request/view-model and per-section queue callbacks remain in use.
- `ui/screens/BrowseContent.kt`: early modern branch only when both artist-origin and the existing mobile modern-layout gate are true. The prior browse rendering body is unchanged for other routes, toggle OFF, desktop and TV.
- `ui/apple/AppleArtistBrowsePage.kt`: pure-black full artist lists, SF title/row tokens, opaque independent back bar, neutral compact Play pill/Shuffle, 52dp art, separators and more buttons. Song rows reuse the modern artist style (real explicit flag, artists/duration when supplied, likes, current-song semantics, unavailable dimming/tap feedback, custom display metadata). Albums, artists, playlists, episodes and browse items use matching neutral artwork rows. Existing native album artwork request/helper remains in use. Empty/loading/error/retry and load-more/retry states are wired to existing callbacks; no synthetic data.
- `ui/apple/AppleArtistSongs.kt`: exposes the existing row internally for full-list reuse, supports optional menus/enabled state and supplied duration metadata, plus secondary-click/unavailable tap handling.
- `shared/src/commonTest/kotlin/com/metrolist/shared/ui/navigation/ArtistBrowseRouteTest.kt`: old route defaults and artist-origin serialization cases; added, not executed.

Static checks do not establish compilation or runtime behavior. No Gradle build, Kotlin test run, install or phone test was performed. Phone follow-up: expand/collapse bio; tap Share at rest and return from the chooser; scroll slowly through the hero/action boundary and confirm no controls show or receive taps through the opaque Back bar; return to top; open Top Songs, albums, related artists and any mixed/video shelves; check black styling, play/shuffle, complete section queue, likes, long press/more, swipes, load-more/error retry, and Back restoration. Check a non-artist browse route and toggle OFF to confirm the legacy path remains intact. The player, mini player, bottom navigation, existing media matching/requests, and the last album framing adjustment are untouched by this refinement.

## Header-scroll correction

The subsequent user clarification supersedes the opaque/persistent artist Back bar described above. Both Back and Share now live inside the first lazy-list hero item, over the top of the photo/video. They scroll offscreen naturally with that item and reappear when returning to the top. There is no viewport-pinned artist toolbar, collapsed title, black bar, first-pixel hide rule, or invisible tap blocker. The existing system-bar visibility callback follows whether the hero has left the list viewport. Expanded browse-list navigation is unaffected by this correction. Only the artist-page composition changed; static syntax/source checks only, no build or device test.

## Apple profile photos across artist surfaces

Artist portraits now use one shared opt-in profile source across shared grid/list cards, search result/recommendation/top-result views (including their matching background), related-artist and mixed shelves, expanded artist lists, library grid/list, Home artist cards, Speed Dial, statistics artist rows/cards with source identity, and artist menu thumbnails. These are image-source overrides only: existing sizes, clipping, card layouts, callbacks, player, album artwork and source metadata/database contents remain unchanged. Podcast/channel-only portraits are not treated as music artists.

- `ui/apple/AppleArtistProfileImage.kt`: shared source resolver/image; modern mobile layout plus Apple-artist-images setting gate. When enabled, loading/missing/unverified matches never briefly show the source YouTube photo. Missing images use a neutral placeholder. OFF/legacy retains the prior source image path.
- `api/artwork/ModernArtistProfileCache.kt`: shared duplicate-card lookup cache, three concurrent profile lookups, 15-minute positive/one-minute missing TTL, approximately 200 retained entries, cancellation-aware caller-owned jobs. Cache key includes source artist ID, normalized name, storefront and language.
- `api/artwork/ModernArtistMediaCache.kt`: read a warm verified hero-photo result for that exact source identity/name/storefront/language; no unrelated name-only reuse.
- `api/artwork/AnimatedArtworkService.kt`: separate profile lookup path, no video or logo request; existing normalized full-name and catalog-disambiguation code unchanged. Only when an exact-name lookup is ambiguous, the UI supplies real songs from that source artist page for the same unique-highest/at-least-two-title matching rule. Equal-top ties, incomplete/missing catalogs or missing identity fail closed. Profile requests do not hold the hero-cache network lock.
- `ui/components/YTItemCards.kt`, `ui/screens/SearchContent.kt`, `ui/screens/LibraryContent.kt`, `ui/components/SpeedDialGrid.kt`, Android `ui/components/HomeScreenItems.kt`: conditional artist-only photo hooks. Non-artist artwork rendering is unchanged.
- `ui/apple/AppleArtistRelated.kt`, `AppleArtistBrowsePage.kt`, `AppleArtistOtherShelf.kt`: use the shared profile component rather than response thumbnails.
- `ui/menu/MediaMenuModel.kt`: resolve artist portrait using its actual source name/ID before constructing the menu model; no alias-name lookup or persisted thumbnail replacement.
- `ui/screens/StatisticsScreen.kt`, Android `ui/screens/settings/StatsScreen.kt`, `ui/mobile/MobileStatisticsScreen.kt`: carry actual artist identity separately from ranked/aliased display titles and use it for visible artist portraits. Generated statistics share images are not changed.
- `shared/src/commonTest/kotlin/com/metrolist/shared/api/artwork/ModernArtistProfileCacheTest.kt`: duplicate-call reuse, concurrency cap, identity/storefront separation, negative expiry/clear and validation fixtures; added, not executed.

The full-resolution artist hero request/key and album 1600px request/key are unchanged. Profile slots use the existing constraint-sized image component; the chosen URL comes from Apple's profile artwork metadata, never an album or editorial-video preview. Runtime/network verification remains pending: check search top result/artist tab/recommendations, related artists, library grid/list, Home/Speed Dial and menus, including an ambiguous name such as Drake, missing/network-error cases, artist navigation, and setting/toggle OFF. No Gradle/Kotlin tests or device install was run in the sandbox.

## Strong album blur continuation

Modern album pages now fill the 16dp area above the lowered cover with reflected artwork, using the same platform blur and vertical-mirror technique as the player, but an album-only uniform **180px** blur. A separately cached 256px backdrop decode is shared across that header's top and lower extension; older Android uses the existing downsample fallback at divisor 32. The sharp cover still uses its unchanged 1600px request/key and is not blurred as a whole.

- `ui/apple/AppleAlbumArtworkBackdrop.kt`: mirrored/overscanned continuation, strong blur, existing smoothstep edge-mask helper (64dp top / 96dp bottom blend), and a smooth 32-interval transition to the exact list background. Blur affects artwork only, not title/metadata/actions. Missing/failed backdrop stays on the existing collection background; cancellation is propagated. No source-URL/error-payload logging.
- `ui/apple/AppleCollectionHeader.kt`: optional album-only background slot behind cover and metadata/actions; replaces the album's old dark lower-cover gradient with an alpha blend into the blurred image. Preserves 16dp cover offset/title overlap; playlist keeps its original gradient/default framing and does not invoke the backdrop slot.
- `ui/components/AlbumComponents.kt`: injects the backdrop only from the modern album hook. Legacy body remains unchanged.

The player implementation/tuning and artist/playlist artwork requests remain unchanged. Static checks only; no compilation, Kotlin test execution, GPU timing or device verification. Phone checks: inspect bright/contrasty and monochrome covers for a filled top strip, natural top/cover join, strongly softened lower continuation, readable unblurred controls, no line at the header/list boundary, no previous-album backdrop during navigation, and acceptable scrolling performance.

## Artist hero lowered, scroll blur and full-page continuation

User-selected scope: blurred artwork continues **behind Top Songs and album shelves**, not just the header. This supersedes the earlier pure-black main artist-page backdrop; expanded artist browse pages remain black. All controls/text stay neutral and sharp.

- `ui/apple/AppleArtistBackdrop.kt`: artist-only 16dp top inset; independent 256px decode from the verified Apple photo with `modern-artist-backdrop` key; vertically mirrored, 180px-blurred continuation across the visible artist page with a neutral 60% dim for white-text readability. The backdrop tracks the hero's scroll phase until the hero leaves, then stays softly in place behind further shelves. No duplicate video player and no per-scroll CPU image decode. The native hero-photo request/key is unchanged.
- Clear media uses a smooth 48dp upper / 112dp lower alpha blend into that backdrop, rather than a black lower band. A mild readability scrim belongs to the media layer and fades out with it. This fills the newly exposed area at the top and prevents a sharp cover/background join.
- Scroll progress uses a smoothstep ramp from clear at rest to fully soft at 55% of the base hero height. The media layer requests 0–80px platform blur and crossfades into the preblurred matching still-photo backdrop. This also supplies the visual softening fallback on older Android without RenderEffect; it is a still-artwork continuation, not a sampled live video frame. If the backdrop is unavailable, the hero isn't faded away just to reveal an empty surface.
- `ui/apple/AppleArtistPage.kt`: lower media/header by 16dp, compose the persistent backdrop behind the lazy list, and apply scroll blur only to media pixels. Back/Share remain inside the scrolling hero; no sticky toolbar or black bar. Existing top-only pull stretch, centered name/logo/listeners, biography, compact playback buttons, shelves and callbacks remain wired as before.
- `ui/apple/AppleArtistPhoto.kt`: carry the existing verified photo URL for the independent backdrop request, including before the native decode finishes. Matching, native dimensions/cache key, source selection, video resolution and legacy photo renderer are unchanged.
- `shared/src/commonTest/kotlin/com/metrolist/shared/ui/apple/AppleArtistBackdropTest.kt`: source-only ramp tests for rest/midpoint/cap, monotonic bounds, size-relative behavior and zero-height arithmetic; added, not executed.

No Gradle build, Kotlin test execution or device rendering/GPU verification was performed. Specifically check Android TextureView video blur/compositing on the Nord 4: start at rest, slowly scroll through the hero, reverse the scroll, fling, return to top, interrupt a pull stretch, and confirm sharp text/controls with a smooth media-only transition and no image flash or ruled seams. Check bright/dark portraits, video failure/photo fallback, image setting OFF, and missing photos. The player, album blur implementation, legacy screen and artist lookup logic are unchanged. This is a reference-inspired mobile adaptation, not a pixel-perfect recreation of the desktop screenshots.

### Artist framing correction: artwork up, content down

Supersedes the 16dp media inset above: photo/video now start at the original top edge with the original square height (plus existing pull stretch). The mirrored backdrop phase starts at the same top edge. The header instead has a 32dp content-only extension, placing the centered artist name/listeners and all following biography/actions/shelves **16dp lower than the previous revision** (32dp below the pre-blur layout). No extra gap is inserted between the name and following sections. Back/Share stay at their existing inset within the scrolling header. Smooth edge fades, progressive scroll blur and full-page blurred continuation are retained.

The user's screenshot suggests that some alternate Apple artist images appear after video loops in a battery-saving state. This correction does not change loop counts, video playback lifetime or source/image selection; that observation is reference context, not a verified source contract.

Validation: static Kotlin syntax, framing/source guards and `git diff --check` only. No build, Kotlin test execution or phone rendering verification.

### Expanded list controls and removal of upper hero blur

- Artist-origin expanded lists now show their title once, as the large content heading, not again beside Back. Matching section headings are also suppressed. Back remains accessible in its existing status-bar-safe row.
- Expanded-list actions use a dedicated centered two-button row: Play pill on the left, Shuffle circle on the right, both 40dp tall and vertically centered with a 12dp gap. There is no invisible subscription placeholder. Main artist-page actions retain their existing order/behavior.
- Artist hero no longer blurs/crossfades to the backdrop on scroll, nor fades into blur at its top edge. The lower smooth artwork fade and persistent blurred background behind shelves remain. Content-only downward spacing and hero-bound Back/Share are unchanged. The former scroll-ramp tests are replaced with source-only lower-mask tests.
- Static syntax/diff and source guards only; no compilation, test execution or device rendering checks. Home, search, library, mini-player and tabs are deferred and untouched.

### Correction: retain scroll blur; left-aligned expanded actions and balanced gaps

Restored the artist's media-only progressive scroll blur/crossfade (0–80px, full softness at 55% hero scroll) and added back source-only ramp coverage. The upper edge remains opaque at rest: no static top-edge fade into blur. Lower-edge fade and full-page blurred continuation remain unchanged; text/controls are outside the media blur.

Expanded-list Play → Shuffle now starts at the same 20dp leading inset as the title and song artwork instead of centering the group. Top Songs layout gaps are equal at 20dp: title bottom 12 + actions top 8; actions bottom 13 + first song row top 7. This sits between the previous 28dp title-to-buttons and 15dp buttons-to-artwork spacing. The existing song-row padding/queues and main artist action order are unchanged. Static syntax/source/diff checks only; no build, test execution or device rendering verification.

### Top Songs horizontal-column row alignment

Top Songs preview columns now use identical row slots: max(52dp artwork, scaled title + subtitle line heights + 10.5dp divider spacing) + 14dp vertical padding. The slot is applied inside the existing swipe/action container, and the shelf reserves the subtitle line even when metadata is empty, so text/dividers do not shift between columns. Explicit badges are single-line to avoid growing a row at narrow widths. System font scaling is included instead of hard-clipping all rows to a fixed device-independent height. Expanded-list callers retain their existing natural-height sizing and subtitle behavior. Playback, queues, likes, menus, paging width and horizontal spacing are unchanged.

Validation: touched Kotlin syntax, source guards, slot arithmetic and diff whitespace only; no build, Kotlin tests or device rendering verification. On-device check: swipe halfway between columns and compare all four artwork/text rows, including missing-subtitle and larger-system-text cases.

## Top Songs swipe-host alignment follow-up

The prior equal height was applied only to `AppleArtistSong`, inside an externally supplied swipe container. The preview now constrains **the outer swipe-host slot as well**, using the same font-scaled required height in every column, and clips overshooting children to that slot. The inner row retains that same required height and reserves the subtitle line. This prevents a swipe action's minimum size changing the column's row spacing independently of its song content. Existing artwork size, column widths/order, callbacks, menus, likes and swipe actions remain. Expanded lists retain their natural-height path. Added pure normal/large-font row-slot arithmetic fixtures; not executed. Static checks only; actual alignment still needs phone verification.

### Coordinated initial loading and album controls

Initial artist loading now uses the shared black loading page instead of composing the artist silhouette. The verified Apple hero request publishes one settled result, not separate video URL, backdrop URL and decoded-photo stages. The page waits for that result, initial biography metadata, the optional backdrop and the optional wordmark before revealing its layout. Initial Last.fm metadata has an 8-second limit, runs alongside artwork preparation, and releases its gate on failure. Biography text reserves three collapsed lines and the Show More control space so the first text measurement does not move the shelves. The wordmark/text area reserves 80dp in either case. Catalog reference titles are captured from the loaded artist page so later pagination does not restart the hero request. Optional lookup/decode work has bounded waits: 20 seconds for hero resolution/decode, then up to 8 seconds each for backdrop and wordmark in parallel. Failure or disabled images releases the loading gate; cancellation still propagates. These are time limits, not minimum display delays.

Album top reflection and its 64dp upper cover blend are restored. The 96dp lower blend and 180px backdrop blur remain. Modern album playback now displays the localized Pause label and SF pause glyph while that album is playing. Pause uses the existing playback toggle; pressing Play on the paused current album resumes without rebuilding its queue.

Artist shelf and Replay card titles are single-line marquees. Album shelf metadata reserves a line even when absent. No new motion blur was added. Validation was static only; artist reveal timing, video first-frame behavior, artwork failures, controls and scrolling still need device verification.

### Two coordinated reveal phases (supersedes the all-assets gate)

The modern artist page no longer holds its entire layout behind optional Apple art or Last.fm work. Phase one renders immediately after the existing **single artist browse response** is published: the real name, listeners, actions, and browse sections arrive together. Existing text biography is included if already available. No artist silhouette or fabricated content is shown, and no arbitrary minimum loading delay is added. A cold API request/subscription resolution still takes its actual network time; this is not a measured latency claim.

Phase two commits **one immutable optional-visual group** after the verified hero-photo lookup/decode, small mirrored backdrop, optional wordmark and initial biography enrichment have all settled (success or bounded failure). The photo, backdrop and wordmark share a 320ms reveal; the plain artist name is immediately readable in phase one and crossfades to the optional wordmark inside the same reserved 80dp area. Late biography joins this group rather than popping in at the Last.fm completion time. A pending biography reserves the existing three-line + Show More-control slot from phase one, without shimmer/fake text, so it cannot push the actions/song shelves when it arrives. This reserved slot remains if metadata fails, trading a stable small empty area for no layout jump.

The square hero frame, name/listener positions, stretch/scroll behavior, stable lazy keys/list state and browse sections do not change size at artwork reveal. While a refresh or policy relookup is pending, the last completed visual group stays in place rather than reverting the page to a loading screen or partially replacing header assets. New artist IDs reset the group. Video still uses the established still/neutral fallback until its first frame; permission filtering and error fallback remain, and no video-first-frame wait is added to core content. Existing timeout/cancellation, verified identity rules, native-photo decode sizes, caches and fallback policies are unchanged. Legacy/TV/desktop renderers are untouched.

Static Kotlin syntax/import/argument/resource checks and `git diff --check` only; no builds/tests/device/network timing measurements. Device checks: cold/cached artist, slow/missing art, slow/missing biography/logo/backdrop, image/video settings, manual scrolling before art arrives (no jump), title-to-logo transition, artist A → B, refresh with existing content, offline/error/back navigation, Top Songs playback and section pagination. Confirm one usable core reveal followed by one coordinated header-art update rather than unrelated initial pop-ins.

### Short biography: lower the identity block into unused space

When the real nonblank biography fits in its collapsed three lines, the modern
artist page lowers the name/wordmark, monthly listeners and biography together
by **24dp**. This reuses 24dp of the otherwise empty 32dp Show More action slot:
the hero's content-only extension grows by that amount and the short bio's empty
action reservation shrinks by exactly the same amount. The actions and song
shelves therefore retain their overall start position rather than acquiring a
new gap. Name/listener spacing, reserved biography lines and text styles remain
unchanged. The photo/video square, pull stretch, backdrop and scroll-blur basis
do not grow or move; only the identity content sits lower over the continuation.

Classification uses TextMeasurer with the actual caption style, available width
minus the existing 24dp side insets, current font scale and three-line ellipsis
layout. There is no character-count heuristic. Missing/pending bios do not
borrow space, and overflowing/expandable bios retain their previous layout and
Show More/Less behavior. When a short optional biography arrives with the visual
group, its redistribution animates over the same 320ms as that reveal rather
than appearing as a one-frame padding change. No additional metadata request or
independent loading phase is added.

Static Kotlin syntax/import/named-argument, parameter/call-site and whitespace
inspection only; no builds or tests. Device review: one/two/three-line bios,
long expandable and absent bios, late metadata, wordmarks, narrow screens and
large text; confirm name/listeners/bio move together and Play/Top Songs do not.

## Faster coordinated hero and lettering preparation

The artist lettering PNG now starts loading as soon as the media resolver returns
the verified Apple artist ID/name/storefront, while the native hero photo downloads
and decodes. This early state carries identity only and remains marked loading. It
does not reveal a partial header. The page still commits the photo, wordmark,
backdrop and biography as one optional visual group after all required work settles.
The existing wordmark metadata cache and Coil image cache remain in use, with the
same identity/storefront keys, time limits and ordinary text fallback. No speculative
lookup or download is started for offscreen artist cards.

The blurred continuation is now a 256px centre-square thumbnail prepared on the
background dispatcher from the decoded hero pixels. This removes its separate
image request, decode and post-photo loading stage. Android requests a prepared
software image to avoid copying a newly decoded hardware bitmap just to prepare
the backdrop. Existing cached hardware images still use the safe conversion path.
The full-resolution hero URL, dimensions, cache key, matching rules, video settings,
blur strengths and layout remain unchanged. A backdrop-preparation failure retains
the valid hero with a neutral background. New artist keys still reset the header,
and pending refreshes retain the last completed visual group.

These changes remove duplicate work and overlap lettering with photo loading; they
do not establish a measured speedup. Static Kotlin syntax/import/reference and
whitespace checks only. No builds, tests, live Apple requests or device timings were
run. On device, compare cold and cached artists, artists with/without wordmarks,
rapid artist A/B navigation, refresh, image/video toggles, offline/failure cases and
scrolling. Confirm lettering/photo/backdrop still reveal together without a wrong
artist flash, and ordinary text remains visible while optional assets load.

## Retained artwork for starred library artists

Modern mobile artist pages retain a lossless PNG of the successfully loaded hero
photo and lettering for artists bookmarked with the library star. Retention uses
the existing library database flag, not just an optimistic button state or a
remote subscription label. Existing starred artists are populated lazily on their
next successful page visit; there is no bulk background download of the library.
Starring an already loaded artist also schedules retention. A write that has
started outlives navigation away from the page. Failed/missing assets are not
fabricated, and a missing wordmark can be added after a later successful lookup.

Files live outside Coil's evictable image cache: Android uses its private
no-backup data directory; iOS uses Application Support excluded from backup. The
shared implementation has a desktop storage/encoding actual for source-set
completeness; modern mobile retention requires the app's registered MusicDatabase.
No database migration, new permission, source-thumbnail overwrite or backup
format change is involved. Images survive restarts and ordinary image-cache
clearing. App-data deletion, uninstall, failed/oversized writes, a different
artist identity/name/storefront/language or missing/corrupt files can still require
a new download. There is no expiry or automatic remote replacement of pinned
images. Storage grows with the successfully retained library; unstar artists to
release their files. This is persistent library data, not a zero-storage cache.

Each entry is keyed by source artist ID, normalized source name and current
content country/language, with the verified Apple artist ID/storefront in a small
manifest. The manifest references one complete generation of photo and optional
wordmark files and is published atomically after the files finish writing. PNG
encoding happens off the UI thread, one writer at a time, without blocking local
reads behind the encoding step. Individual files are capped at 64 MiB; disk-full
or encoding failures leave the page/subscription usable. Library membership is
rechecked before committing, and unstar removes all retained variants. Interrupted
writes without a published manifest are never loaded.

On a cache hit, the hero and lettering decode from local paths without first
performing Apple search, identity resolution, a lettering-page lookup or image
HTTP requests. The backdrop is rebuilt from the same local hero pixels, and artist
profile slots also prefer the retained photo. Complete cached visual assets do
not wait for a remote biography refresh; the reserved biography area remains
stable while metadata updates. Photo and lettering still settle together. A
missing lettering file may use the ordinary optional lookup. Corrupt hero or
lettering decodes invalidate the pin and allow normal online repair.

Animated hero videos are not retained here. When enabled, their metadata/URL
resolution runs separately after the saved still is ready and only the same
verified Apple artist can supply that video. Artist browse sections, biography
and other page data may still need network requests. Local file read/decode and
the existing reveal animation still take time, so this does not promise an
instant/offline artist page or a measured speedup.

Validation was limited to static Kotlin syntax/import/reference, expect/actual
and whitespace inspection. No builds, tests, device installation or network
measurements were run. Device checks: star an artist whose photo/lettering are
loaded, leave/reopen and restart; clear only the normal image cache and confirm
the images remain; compare library profile slots; test a previously starred
artist's first visit, an artist without lettering, image/video settings, locale
changes, corruption/missing-file repair, unstar while a write is pending, disk
exhaustion, and coordinated reveal with slow biography metadata.

## Phone investigation: missing/late hero assets

The separate phone-test workflow can enable `artistArtworkDiagnostics=true`.
Only the separate benchmark package accepts this flag. Debug, release, ordinary
benchmark builds and other platforms keep the panel off. It appears just below
the artist hero in Modern layout, with selectable text and a Retry artwork action.
It shows local read hit/miss/decode failure, hero stage/reason/HTTP status and total
elapsed time, Apple identity and catalog-match scores, runtime lookup-cache hit,
lettering attempt/status/time, the star flag versus actual retained files, and
video first-frame status. No account identifiers, headers, tokens, URLs, payloads,
file paths or exception messages are exposed. Values such as `null` and
`not_checked` mean that stage has not supplied a value, not a network verdict.
Hero time includes lookup/decode/backdrop work; it is not a full page-render time.
An outer hero deadline can report `lookup/timeout` without the exact inner request.
This is diagnostic information, not proof of the causes of the reported Khalid,
Don Toliver or Doja Cat failures.

Hero metadata and lettering metadata requests now coalesce per identity, rather
than holding a shared cache lock during network IO. Distinct artists no longer
queue behind those locks. Identity/name/storefront validation, TTLs and bounds
remain; clearing a cache does not let an older in-flight load repopulate it.
Successful lettering metadata is cached, but missing/failed lettering is not
negatively cached for fifteen minutes. An absent wordmark therefore makes at most
two bounded lookup/decode attempts during a page visit. The second begins after a
one-second delay, does not hold the initial coordinated reveal, and can update the
visible lettering without leaving the page. A genuinely absent logo still falls
back to ordinary text. Requests are cancelled on navigation/key changes.

Retained stills can reveal without waiting for an absent/late lettering file, as
well as without biography refresh. Native photo resolution/quality, matching,
video settings and rendering are unchanged. Reference titles now update when the
browse sections change, rather than being frozen to their first snapshot. The
diagnostic retention read happens after the independent write job finishes; it
does not equate an online star with a successfully stored local photo. No new
subscription/database synchronization policy is introduced here.

Phone verification: compare Zara Larsson, Khalid, Don Toliver and Doja Cat. After
assets settle, screenshot the diagnostic panel. For Don Toliver, leave/reopen and
then restart the app, checking `localRead=hit` rather than just the star. Check a
missing wordmark stays readable, a late retry updates in place without restarting
video, rapid artist changes do not leak assets, and ordinary non-diagnostic builds
have no panel. These device results are still pending.

## Persistent identities, portraits and online-star backfill

A confirmed online subscription is now backfilled to the local artist bookmark
before publishing the artist page. Only a positive authenticated browse result
can backfill; a generation/revision check inside the database write transaction
rejects stale browse results after a local toggle. Existing names, thumbnails and
bookmark timestamps are preserved. No subscription network request, migration or
blanket library import is added. This closes a concrete mismatch between the online
star and retention's local-bookmark eligibility check. Other disk/encoding failures
remain possible, so diagnostics now report the safe retention result such as
`not_starred`, `invalid_metadata`, `photo_too_large`, `encode_failed` or `write_failed`
instead of only `not_stored`. A failed optional lettering encode no longer discards
a valid still. Reopen a starred artist after its assets settle to check a real
`local read: hit`; the star alone is not evidence of retained pixels.

Successful modern artist resolution also stores a separate verified identity/photo
record for starred and unstarred artists, keyed by source ID, normalized name and
content country/language. Up to 200 records live under `resolved-v1` inside the
artwork data directory, with a 30-day validity period and a bounded in-memory index.
Metadata files are size-limited and atomically published; only trusted artwork URLs,
positive Apple IDs, matching full names and valid dimensions are accepted. Video
URLs and credentials are never persisted. Ordinary artwork URL-cache clearing
removes these records and their tiny portraits, not library-owned full heroes.
Failed persisted-photo loads invalidate that mapping so a later retry can resolve
again. This is an expiring performance cache, not an everlasting source of truth.

Profile metadata includes a 256-pixel URL derived directly from Apple's artwork
template. Composed/visible artist cards begin warming that image before a tap, with
at most three concurrent portrait image preparations. The decoded square is stored
as a small PNG alongside its verified mapping and reused from a synchronous memory
index or disk on later visits/restarts. Successful hero loads prepare the same tiny
portrait in the background. New full-quality library generations also include a
256px portrait; old generations without it remain readable and can use their full
photo. The circle's extra image does not replace or downsample the hero. At most
200 cached portraits of at most 1 MiB each are indexed separately from retained
library data; no whole-library or offscreen video prefetch is introduced.

A ready full-quality still no longer waits for lettering, biography or optional
video resolution. Existing text and reserved biography/name geometry remain while
those assets update in place. Video metadata uses the persisted identity when
available but still requires online requests and decoder startup; its failure
keeps the still visible. A first-ever artist, local image decode and a first video
frame cannot be guaranteed instantaneous.

The eight-catalog cap remains for exhaustive catalog comparisons. Larger same-name
sets, such as the reported 23-candidate Khalid result, use at most four exact-track
searches with two in flight at once. Only songs with the exact normalized full
artist name/title and an ID from the original candidate set count. Two distinct
source-linked titles must support exactly one identity; competing qualifiers,
truncated searches and incomplete/error responses fail closed. That candidate's
own catalog must independently pass the existing two-track requirement before
artwork is accepted. This is a separate evidence-based narrowing policy, not a
claim that all omitted candidate catalogs were compared. No popularity ordering,
first-result selection, hardcoded artist IDs or weaker name matching is used.
A failed/nonguaranteed search still needs inspection on the phone; Khalid's success
is not established by source changes alone.

Focused verification extends the existing catalog-evidence and database transaction
suites. The phone workflow builds the optimized separate APK, checks resources and
string generation, and runs those focused desktop tests. Device verification is
still needed for star backfill versus rapid unstar, retained hit after restart,
profile circles on search/library surfaces, first-ever ambiguous matching, artwork
cache clear, offline/corrupt/oversized storage, identity/locale changes and late
lettering/video appearance without a wrong-artist flash.

## Isolated lettering repair and explicit failure reasons

Persistent identity reuse, runtime catalog-result caching, matching rules and cache
labels are unchanged by this repair. A cached `catalog_unique_match` remains a
valid fast path, not evidence that catalogs ran again.

A failed retained-lettering decode previously removed every retained asset for the
artist. It now atomically clears only the matching generation's lettering entry
and removes only that PNG, preserving the full-quality hero and small portrait.
The repair is guarded by identity and generation so a stale page cannot clear a
newer generation. A subsequent successful lettering lookup can fill the missing
asset through normal retention. Unstarring and corrupt-hero cleanup retain their
existing whole-artist behavior.

Lettering lookup now propagates safe outcomes through the modern artist loader:
HTTP failure/status, request timeout/error, missing serialized schema, malformed
JSON, unverified page/header, invalid logo/dimensions, rejected URL, or a genuinely
absent logo in the verified selected header. Parser identity/storefront/URL checks
have not been relaxed. Only the verified-header absence stops the automatic second
attempt early. Transient failures still get at most one delayed retry without
blocking an already-ready still or video. Successful decode is labelled
`image_ready`, not `network_ready`, because Coil may have reused an image cache.
No raw URLs, payloads, exception messages, headers or credentials enter the panel.

The existing parser fixture suite now distinguishes absence from unsupported or
mismatched data and remains in the focused cloud checks. The build does not prove
that every Apple artist has a logo or that an unsupported live schema is fixed.
Phone checks should cover a known lettering artist, an absent-logo artist and a
corrupt local lettering file while the retained hero/portrait remain readable.

## Keep verified hero playback mounted during section updates

The reference-title list can grow while visible songs receive metadata or shelves
paginate. Previously it was a key of the entire media producer, so each such change
could resolve/decode again, publish a still without a video URL, then add the same
video URL. That removed the running video composable and recreated playback at its
start. This is a source-confirmed restart path, not a captured device trace proving
every reported jump has that cause.

The page now holds a reference snapshot per artist/name, retry and artwork settings.
Once the producer has verified an Apple ID, later reference-list changes do not
restart that producer. Unresolved requests can adopt new evidence after failure, or
when a previously insufficient list gains enough tracks. Explicit artwork retry,
artist/locale/video-setting changes and lifecycle/navigation disposal still work.
No matching rules, identity-cache policy, stream selection, normal repeat behavior
or global player lifecycle are changed. Lettering/biography updates continue to
leave a running video mounted. Phone verification is required for the first seconds
of playback while song metadata arrives, pagination, ambiguous-artist resolution,
manual retry, artist navigation, background/foreground and genuine clip endings.

All shared artist improvements also ship in the normal Music configuration. Only
the diagnostic panel is controlled by the test-build flag. The phone workflow now
also assembles `benchmarkUseDebugPackage=true` with diagnostics and Backdrop trial
disabled, and verifies `com.metrolist.music.debug.modern`. The `music-apk` artifact
now contains that Music-branded APK as an explicit fresh-install/migration option.
It is not an in-place update to a differently signed installation: the original
laptop debug signing key is required to preserve direct access to that installed
app's existing data. Back up and verify data before migration; the artifact does
not transfer app data or provide a stable signing key for future updates.
