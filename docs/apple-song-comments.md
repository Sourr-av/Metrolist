# Modern player: YouTube comments

The fork owner explicitly approved overriding AGENTS.md's rejected-comments policy for this feature.

## Presentation and scope

The modern mobile audio player's bottom-centre output button is now an original outline comments glyph. It opens a dark, rounded sheet with the existing SF typography, circular avatars, white/grey controls, subtle inset separators, selectable comment text and expandable long comments. Comments are read only: no posting, likes or reply mutations. The like numbers are YouTube's display values, not interactive buttons. Show more requests another page; Retry keeps already loaded comments.

Casting remains available through the player's More menu. The legacy player and explicit fullscreen video presentation are unchanged.

## Data and lifecycle

`YouTubeComments` uses the pinned InnerTubeX v0.13.1 `next(WEB, videoId, continuation)` API and an isolated session that preserves the configured locale/account. It discovers the comments continuation only inside the exact upload's comments section or comments engagement panel. It does not substitute an official music video when an audio upload has no comments. Local files, uploaded-library tracks and non-YouTube IDs show an unavailable state without comments network requests.

`YouTubeCommentsParser` supports legacy `commentRenderer` text runs and current `commentViewModel` plus `commentEntityPayload` mutations. Only page-level continuation items supply pagination; nested replies and related-video tokens are excluded. A header-only first response can bootstrap one additional page. Each load has a 20-second coroutine budget and each response uses the existing bounded JSON reader (4 MiB). Upstream failures show a generic retry message; no tokens, comment bodies, account details or raw exceptions are logged.

The sheet is composed only after a button press. Its request scope and list are keyed by current song ID, so skipping disposes the previous requests/list. Closing the sheet disposes requests; collapsing/leaving modern audio presentation also clears the open-sheet flag. No background comment prefetch or persistent comments database is introduced.

## Verification status

Kotlin syntax, resource references, duplicate named arguments, XML and whitespace can be checked statically. Parser fixture cases are added to the existing `YouTubeItemParserTest` for entity-backed text, legacy runs, unavailable messages and exclusion of reply/recommendation continuations. These Kotlin fixtures have not been executed. No sandbox build or live YouTube/device verification was performed.

Device checklist:

- Open the middle utility button while a public upload with enabled comments is playing; verify scrolling, avatars and text expansion.
- Load more, then retry after a network interruption; earlier comments should remain and repeated page tokens should terminate pagination.
- Skip while loading; the title and list must move to the current upload, never retain the old comments.
- Check a comments-disabled upload, local file and uploaded-library track.
- Dismiss with Close, Back, scrim and drag. Collapse/reopen the player and confirm comments do not reopen automatically.
- Confirm casting remains in More and legacy/fullscreen-video controls are unchanged.

WEB comments are an undocumented upstream contract and may change. A device check is needed before claiming live compatibility.
