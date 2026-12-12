# Modern mobile bottom navigation dock

The requested dock replaces the separate bottom tabs + full-width mini-player stack on opted-in modern **bottom-navigation touch layouts**. It uses a left navigation circle, compact centre music pill and right search circle. Foreground controls remain neutral white/grey; no red selection tint is introduced. Desktop, TV/automotive, navigation-rail layouts and explicitly desktop-style tablet mini-players keep their existing UI. Modern OFF keeps the previous bottom navigation/mini-player paths.

## Route policy

The left icon describes its **destination**, not the currently selected screen:

| Current route | Left button opens |
| --- | --- |
| Home | Library |
| Library | Home |
| Album | Library |
| Artist | Library |
| Anything else (including expanded artist shelves and Search) | Home |

This uses the actual visible route, not the originating tab. Navigation calls `navigateToRoot` so Library/Home buttons land on those root pages rather than a retained album/artist in that stack. Search opens the real Search root. Long-pressing Search retains a recognition shortcut and exposes the same action to accessibility. Existing More/settings routes remain accessible through their existing screen controls; optional extra tab buttons are not duplicated into the new three-part dock.

## Layout and player behavior

- Shared `ui/apple/AppleNavigationDock.kt`: 48dp default side circles, 12dp outside margins and 8dp clearance from the player. The centre player reserves the measured circle diameter plus 20dp on each side. Pill height and circle diameter share one function, starting at 48dp and increasing together for large SF text. Compact artwork and play/pause glyphs are 32dp; the cover has a 12dp leading inset.
- Shared `AppleMiniPlayer`: `compactDock` defaults OFF. The dock variant uses 32dp artwork, compact spacing, Play/Pause (or the existing listen-together guest mute/unmute action) and a round loading spinner. It omits the visible Next button to preserve title space, matching the reference. Next/previous by swipe stay wired in the existing Android gesture host. Full-width/non-dock mini-player behavior is unchanged.
- Android `MiniPlayer`: optional dock sizing passes through to the existing Apple card, without replacing playback, artwork/video source, queue logic, live state, casting/listen-together controls, stop accessibility action or the player-sheet expand callback.
- The side circles are a sibling overlay outside the player's morph clip. Only the centre PlayerSheetSurface registers the compact bounds and expands into the existing full player. Full-player transport callbacks and tint are unchanged; measured artwork/text/play endpoints participate in the shared morph. Side circles disappear during full-player expansion/while expanded.
- Without media, the dock still offers navigation and a neutral **Not Playing** centre placeholder. Its play glyph is decorative, not a fake enabled action. No session is loaded or playback started by the placeholder.

## Insets and visibility

The host suppresses its former bottom/floating navigation when the dock is active and removes that old navigation inset. It reserves the compact dock height, existing 6dp modern bottom spacing and safe system-bottom inset both with media and without media. No separate old tab row is left below it. Horizontal safe bars are applied by the host once; the compact mini-player skips its old extra inner horizontal inset.

The dock hides for the IME, full-player expansion, immersive content, PiP or obscured content. Modern Search's bottom text field then remains above the keyboard, rather than a music dock floating over the keys. With the keyboard closed it honors the updated dock occupied inset. Hiding for the IME may briefly animate the existing player-sheet collapse anchor; this needs device verification, especially opening/closing the keyboard repeatedly.

## Validation

Added source-only `AppleNavigationDockTest` fixtures for Home/Library/Album/Artist/other-route destination policy. The obsolete height-constant test was removed with the subsequent matched-diameter revision, per the repository's no-UI-test rule. They have **not been executed**. Static Kotlin syntax, XML resources, protected-source/wiring guards and `git diff --check` were used; no Gradle build, Kotlin compilation or device rendering/gesture test was run.

Device checks: Home→Library→Home; open album/artist from either tab and verify Library action; open playlist/browse/settings and verify Home action; Search and long-press recognition; no-media placeholder before first playback and after stop; long titles and large system font size; play/pause/loading/live/listen-together guest controls; next/previous swipe on the centre only; expand/drag/back/dismiss sheet with unclipped side circles; keyboard open/close with and without media; safe gesture/three-button nav insets; rotation/rail/desktop mini-player setting; PiP and immersive video; modern OFF. This is reference-inspired geometry, not a claim of native Apple glass or pixel-perfect rendering.

## Search-specific stacked layout and continuous pill corners

Search now has an explicit exception to the one-row dock: full-width music above **Home · search input · Voice**, with filters above the music row. Root metrics lift the existing player sheet by the measured input row and retain its true PlayerSheetSurface bounds. Active media therefore does not compose another set of navigation circles; no media uses only the full-width placeholder in the raised music slot. Other routes retain the original three-part dock and route policy. See `apple-search-page.md` for details.

Modern pill surfaces use the original shared G2 continuous-corner construction; actual circular buttons remain circular. The compact music pill opts into that outline through an optional, default-OFF PlayerSheetSurface style flag so its morph stays consistent. Search has room for visible Next again; other dock routes still use swipe-to-skip. No claim of exact Apple-private geometry or device-tested rendering.

## Expansion and press follow-up

The full-player morph uses a separate, longer-response spatial spring, projected release endpoints and actual release velocity, rather than the small-control spring. Full-player chrome now uses a retained layer alpha, and dynamic glass corners no longer read progress in composition. Raw interaction events replace the conflating pressed Boolean for dock/Search circles; their whole surface expands, springs back and highlights even for quick taps. Search filter glass and the text field share that response. See `apple-liquid-glass.md` for source references and validation limits. No frame-time/device verification has been run for this follow-up.

The next opening-only revision leaves that spring unchanged. Modern phone presentation StateFlows remain subscribed while the app screen is visible, so opening does not restart the collectors together. The morph can use the live mini leaf until a destination layer/artwork frame is available. Position, lyrics fetching, video presentation and other active-only work keep their prior gates. No device/frame-time verification has been run for this revision.
