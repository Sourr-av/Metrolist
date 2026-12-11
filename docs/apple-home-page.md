# Modern mobile Home structure

The user paused Liquid Glass work and supplied Home/New reference screenshots, explicitly asking for content/layout hierarchy only, removal of unnecessary Home controls and History in the account area. No glass material or bottom-pill work is included here.

## Opt-in and host

Android modern portrait phones (<600dp wide, not TV) use the new feed. The host also requires the modern mobile navigation dock. Modern OFF, landscape, rail/tablet and desktop retain the existing renderer/header/FAB behavior. A large SF Home title and the existing account avatar/menu replace the modern Home toolbar's History, Listen Together/friends and developer shortcuts. Home's background is black to match the established modern pages rather than copying the reference's light palette.

History is available inside that account menu on modern Home, using the existing History route and existing account menu item (already used from Library). No history data, database, login or logout behavior is changed. Other routes' toolbar actions are unchanged.

## Content structure

`AppleHomeContent.kt` presents existing `HomeShelfCache`/`HomeShelfBuilder` data, after existing section-visibility/settings filters:

1. Promote the first actual album/playlist-bearing shelf to a large featured-card carousel (near-page width, 16dp corners, inset square art, real title/author/description when supplied).
2. Put existing `keep_listening` next when available; retain its actual source title rather than calling it "Recently Played" without proof of that meaning.
3. Keep remaining real shelves in their original order, with SF section headings/chevrons, 156dp square covers (artist images circular), and four-row horizontal pages for song-only shelves below the featured shelf.

No fabricated Top Picks, favourites playlist, editorial descriptions, artwork, account identities or counts. If no collection shelf exists, the actual first content shelf is shown; empty feeds produce no fake cards. Existing title/subtitle data and content identities are retained. The speed-dial/surprise launcher, chip shortcuts and Wrapped promotional card are omitted from this modern Home presentation, as are voice-recognition and shuffle floating action buttons. Playback/menu/recognition functionality elsewhere remains available. No settings are changed to hide or delete content globally.

## Existing behavior retained

Entering the modern layout clears an existing in-memory chip selection through the existing toggle callback, so hiding the chip controls cannot leave Home stuck in an invisible filter. No persistent setting or history is cleared. The original HomeContent outer lazy list, list state, pagination connection/revalidation, loading/retry/offline headers and Android pull-to-refresh remain. Tile taps and long presses use existing item/video callbacks and HomeItemMenu; section chevrons use existing local shelf navigation (with its actual browse params/continuation). Song rows retain current-playing semantics and controls use existing offline availability checks. Album/playlist/artist/podcast navigation uses existing callbacks; dock/mini-player placement and reserved bottom insets are untouched. No new dependency, resources, translations or fonts.

## Verification and limits

Added pure shelf-order fixtures for featured/recent promotion, exclusions, stable remaining order and empty/sparse data; **not executed**. Static touched-Kotlin syntax/resources, protected-source gates, callback wiring, API signatures and diff checks only. **No Gradle build, Kotlin test execution, device/rendering or pixel-perfect claim.**

On the phone check: Home large title/account/History, signed-in/out, first load/restore, empty/offline/retry, pull-to-refresh/pagination, actual feature/recent order and hidden sections; card/song tap, long-press menus and overflow anchor, disabled offline items, video/podcast/album/artist navigation; font scaling, small screen, rotation into legacy landscape, modern OFF, tablet/rail/desktop; dock/mini-player overlap and scroll-to-top. Current sources and per-item metadata govern what cards are available.

## Header alignment/pinning and Listen Again revalidation

Home header now has a black, fixed **64dp content row** below status-bar insets. Title and profile each occupy a centered **48dp slot**. Modern Home's visible avatar grows from the legacy 24dp to 40dp to match the large-title scale; legacy avatar sizes and update badges retain their defaults. The modern Home Scaffold no longer attaches the collapsing top-app-bar nested-scroll connection, and its header has no scroll behavior. Only feed content scrolls; the opaque header prevents rows drawing through it.

A modern-Home `LifecycleResumeEffect` revalidates on returning/resuming while active and connected, unless an initial load/refresh/revalidation/content load or chip reset is already in progress. This calls the existing refresh pipeline (API home plus fresh local most-played query) rather than only displaying the retained first snapshot. Existing pull-to-refresh remains. No DB data is modified and no fake/random reshuffle is added: the server can legitimately return the same Listen Again songs. No promise of a different ordering per request. Verify resume/navigation and playback→return→Home with signed-in/out accounts and offline states.

Static checks only; no build/device or Kotlin-test execution.
