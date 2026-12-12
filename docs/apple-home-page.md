# Modern mobile Home structure

The user paused Liquid Glass work and supplied Home/New reference screenshots, explicitly asking for content/layout hierarchy only, removal of unnecessary Home controls and History in the account area. No glass material or bottom-pill work is included here.

## Opt-in and host

Android modern portrait phones (<600dp wide, not TV) use the new feed. The host also requires the modern mobile navigation dock. Modern OFF, landscape, rail/tablet and desktop retain the existing renderer/header/FAB behavior. A large SF Home title and the existing account avatar/menu replace the modern Home toolbar's History, Listen Together/friends and developer shortcuts. Home's background is black to match the established modern pages rather than copying the reference's light palette.

History is available in Settings, reached from the compact account menu, using the existing History route. No history data, database, login or logout behavior is changed. Other routes' toolbar actions are unchanged.

## Content structure

`AppleHomeContent.kt` presents existing `HomeShelfCache`/`HomeShelfBuilder` data, after existing section-visibility/settings filters:

1. Lead with the first supplied song-only shelf, rendered as compact four-row pages. Listen Again is eligible; its name is not a reason to demote it.
2. Keep the remaining shelves in their original relative order. The first non-song shelf below the opening rows retains the large-card treatment.
3. Never force a song-only opening shelf into artwork cards. If the feed has no song-only shelf, use ordinary small cards rather than inventing rows or leading with oversized cards.

No fabricated Top Picks, favourites playlist, editorial descriptions, artwork, account identities or counts. If no collection shelf exists, the actual first content shelf is shown; empty feeds produce no fake cards. Existing title/subtitle data and content identities are retained. The speed-dial/surprise launcher, chip shortcuts and Wrapped promotional card are omitted from this modern Home presentation, as are voice-recognition and shuffle floating action buttons. Playback/menu/recognition functionality elsewhere remains available. No settings are changed to hide or delete content globally.

## Existing behavior retained

Entering the modern layout clears an existing in-memory chip selection through the existing toggle callback, so hiding the chip controls cannot leave Home stuck in an invisible filter. No persistent setting or history is cleared. The original HomeContent outer lazy list, list state, pagination connection/revalidation, loading/retry/offline headers and Android pull-to-refresh remain. Tile taps and long presses use existing item/video callbacks and HomeItemMenu; section chevrons use existing local shelf navigation (with its actual browse params/continuation). Song rows retain current-playing semantics and controls use existing offline availability checks. Album/playlist/artist/podcast navigation uses existing callbacks; dock/mini-player placement and reserved bottom insets are untouched. No new dependency, resources, translations or fonts.

## Verification and limits

Removed the previous UI-order fixture, which encoded the rejected large-card-first/search-first behavior; repository policy excludes UI/order tests. Static touched-Kotlin syntax/resources, protected-source gates, callback wiring, API signatures and diff checks only. **No Gradle build, Kotlin test execution, device/rendering or pixel-perfect claim.**

On the phone check: Home large title/account/History, signed-in/out, first load/restore, empty/offline/retry, pull-to-refresh/pagination, actual feature/recent order and hidden sections; card/song tap, long-press menus and overflow anchor, disabled offline items, video/podcast/album/artist navigation; font scaling, small screen, rotation into legacy landscape, modern OFF, tablet/rail/desktop; dock/mini-player overlap and scroll-to-top. Current sources and per-item metadata govern what cards are available.

## Header alignment/pinning and Listen Again revalidation

Home header now has a black, fixed **64dp content row** below status-bar insets. Title and profile each occupy a centered **48dp slot**. Modern Home's visible avatar grows from the legacy 24dp to 40dp to match the large-title scale; legacy avatar sizes and update badges retain their defaults. The modern Home Scaffold no longer attaches the collapsing top-app-bar nested-scroll connection, and its header has no scroll behavior. Only feed content scrolls; the opaque header prevents rows drawing through it.

**Superseded return-refresh behavior:** Home no longer launches a full refresh when its retained page becomes active or the activity resumes. The previous `LifecycleResumeEffect` replaced/reordered shelves on ordinary returns, which could move the visible lazy-list anchor. Initial loading, session/account changes, network reconnection and explicit pull-to-refresh/retry still use the existing ViewModel pipeline. The retained list state is unchanged. Listen Again is refreshed with that pipeline rather than forcing a full feed reload on every navigation return.

The Home navigation button only emits scroll-to-top when Home itself is already the visible route, not when returning from an album/artist/other detail route inside Home's stack. Switching back from another tab already avoided that event. Intentional Home reselect still scrolls to the top; Library behavior is unchanged.

Static checks only; no build/device or Kotlin-test execution.


## Home order correction

The earlier request was about oversized cards being first, not about excluding
Listen Again from the top. No title matching or recent-search prioritization is
used now. This changes presentation only: shelf data, visibility, callbacks,
pagination and stored history remain unchanged. Validate compact opening rows,
large cards below them, sparse feeds and retained scroll position on device.

### Loading and card text

Home's initial loader now fills its page viewport with black and the shared centered 52dp glass loading circle. It uses the same indicator component as glass pull-to-refresh. Featured and ordinary card titles use single-line marquees. Featured cards reserve the same subtitle and two-line description space, including when metadata is absent, so title wrapping or missing descriptions cannot change card heights within a shelf.


## Return-position correction validation

Static inspection traced the automatic resume/root-active refresh and Home-stack reselect event. Removed only the former and narrowed the latter, preserving initial/network/session loads, explicit refresh, saveable list state, stable shelf keys and pagination. No builds/tests run. On device verify a scrolled Home → album/artist → Back, detail → Home button, Home → Search/Library → Home, background/resume, and a deliberate Home-button reselect while already on Home; verify pull-to-refresh still works. Background network/account changes and already-running loads may legitimately update content.

## Remove account eyebrow and normalize reordered shelf spacing

Modern Home no longer displays source shelf eyebrow labels (`shelf.label`), which can contain the signed-in account name. Each shelf now starts directly with its actual section title (e.g. Listen again). This is presentation-only: source metadata, account identity, visibility rules, title/browse callbacks and legacy shelf rendering are untouched. Card artist/author subtitles are retained.

The large gap was cumulative: the preceding shelf added **20dp bottom padding**, the outer lazy list added **8dp spacing**, then the next shelf's eyebrow added its own **16dp top padding + a text line**, followed by the section title's normal **16dp top padding**. Reordering kept that entire stack attached to the former opening shelf.

The modern renderer now has no shelf-bottom padding or outer inter-item gap; its existing section-title component alone provides **16dp clearance** at every section boundary, matching the first section title below the fixed Home bar. Song rows retain their internal 6dp touch/layout padding. The fixed Home header inset, first-title padding, title-to-content spacing, shelf order, card sizes, nested horizontal paging, stable keys, list state and pagination remain unchanged. Non-modern list spacing is unchanged. No label/title string matching or account mutation is used.

Static Kotlin syntax, duplicate import/named-argument/resource checks and `git diff --check` only; no builds/tests. Device follow-up: signed-in/out, Song mixes → Listen again gap, additional shelves, long titles/fonts, horizontal paging, retained scroll on return, loading/error headers and legacy/landscape layouts.
