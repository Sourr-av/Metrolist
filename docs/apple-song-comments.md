# Modern player: YouTube Music comments and replies

The fork owner explicitly approved overriding AGENTS.md's rejected-comments policy for this feature.

## Source

Comments now come from YouTube Music's own watch-page Comments tab using the pinned InnerTubeX v0.13.1 `next(WEB_REMIX, videoId, continuation)` API. The previous implementation used regular YouTube `WEB` comments, which did not meet the owner's request. That discovery path and its fallback engagement-panel search are removed.

The initial request follows only `contents.singleColumnMusicWatchNextResultsRenderer.tabbedRenderer.watchNextTabbedResultsRenderer.tabs[].tabRenderer.content.sectionListRenderer.continuations[].reloadContinuationData.continuation`. The tab is identified structurally, not by its translated title or array index. Missing/disabled tabs show unavailable. There is no fallback to regular YouTube, search results or a counterpart upload.

Requests use an isolated session that preserves the configured locale and account/browse policy. Ranking is the upstream Music tab's default; no local sorting or merged Song/Video feed is added. This does not guarantee identical ordering to a different account, device or experiment in the official app.

## Song and Video identity

Comment identity follows `uiState.currentSong`, not artwork presentation, which can intentionally retain the previous song during image loading.

- Audio/Song presentation requests the selected catalogue item's ID. A stream resolver's transport-only music-video fallback must not replace its comment section.
- In explicit Video mode, the current video playback resource must match the selected item's identity; its `musicVideoId`, when present, identifies the actual video counterpart. Otherwise its `videoId` is used.
- The sheet labels Song or Video comments from the selected version. It is keyed by target ID and version, so skipping/switching cannot reuse a previous section's pages or reply cursors.
- Comments close during Song/Video resolution. Reopening after the switch starts with the committed target. No speculative counterpart lookup is triggered by opening comments.
- Local files, uploaded-library tracks and non-YouTube IDs show unavailable without a comments network request.

The modern mobile audio player's bottom-centre comments button remains. Comments are also available in the modern player's More menu, including its explicit video/fullscreen presentation. Legacy, desktop and TV do not gain this action. Casting stays in More.

## Comments and replies

The dark rounded sheet uses the existing SF typography, circular avatars, white/grey controls, selectable text and expandable long comments. Comments and replies are read only: no posting, liking or reply mutations. Like numbers are upstream display values.

Threads expose their upstream reply label, or a localized View replies action, only when there is a reply continuation or actual preview replies. Opening one shows the parent comment and its replies in the same sheet. Back returns to the main list and its scroll position; Close dismisses the sheet. Reply requests start only after opening that thread. Show more replies advances that thread alone. Retry retains existing replies and the failed cursor. Leaving the thread cancels its request; reopening can reload it.

`YouTubeCommentsParser` joins comment view models to `commentEntityPayload` through mutation `entityKey`, with legacy payload keys and `commentRenderer` runs also supported. Replies can arrive as Music thread wrappers, bare view models or legacy renderers. Actual preview replies are preserved, without promoting them into the main feed.

Pagination ownership is separate:

- Only direct body continuation items can advance the current comments/replies page. Header and sort-menu continuations are excluded.
- A parent comment's replies cursor comes only from that thread's `commentRepliesRenderer` subThreads/contents or legacy continuations.
- Nested reply cursors never become the next top-level comments page. The parser does not recursively enumerate arbitrary comment entities as visible results.

A header-only initial comments response can bootstrap one additional page. Each load has a 20-second coroutine budget and each response uses the existing bounded JSON reader (4 MiB). Repeated successful page tokens terminate paging, and comment IDs are deduplicated without reordering. Failures show generic retry text. No tokens, comment bodies, account information or raw exceptions are logged.

The sheet and thread request scopes are disposed when closed. Collapsing/leaving the player also clears the sheet flag. No background prefetch, persistent comments database or new dependency is added.

## Schema references and verification

Public schema references inspected for the Music tab, entity keys and replies:

- https://github.com/maxrave-dev/core/blob/main/service/kotlinYtmusicScraper/src/commonMain/kotlin/com/maxrave/kotlinytmusicscraper/YouTube.kt
- https://github.com/maxrave-dev/core/blob/main/service/kotlinYtmusicScraper/src/commonMain/kotlin/com/maxrave/kotlinytmusicscraper/pages/CommentsPage.kt
- https://github.com/maxrave-dev/core/blob/main/service/kotlinYtmusicScraper/src/commonTest/kotlin/com/maxrave/kotlinytmusicscraper/pages/CommentsPageParserTest.kt
- https://github.com/MetrolistGroup/innertubex/blob/v0.13.1/src/commonMain/kotlin/com/metrolist/innertubex/InnerTube.kt

The fork's parser, UI and reduced fixtures are independently written. The existing `YouTubeItemParserTest` covers Music-tab discovery with a non-English label, rejection of WEB-only discovery, unavailable tabs, entity keys, legacy text, separate header/body/thread cursors and reply page variants. Kotlin fixtures have not been executed. JSON syntax, Kotlin syntax, resource references/imports, duplicate named arguments and whitespace are static checks only. No Gradle build, live YouTube request or device/rendering test was run in the sandbox.

Device checklist:

1. Compare a specific Song version against the same Song version in YouTube Music using the same account. Compare the actual upload, not just title/artist. Differences in default ranking remain possible.
2. Switch explicitly to Video and use More > Comments. Confirm the Video label and its own comments, then switch back to Song and confirm its separate list.
3. Open a thread with replies, load another reply page and interrupt the network. Retry must preserve earlier replies; Back must return to the main comments and scroll position.
4. Skip, change mode, dismiss or navigate back during both comment and reply loads. Previous-song/thread results must not appear in the new list.
5. Verify a disabled/missing Music comments tab shows unavailable rather than regular YouTube or counterpart comments. Check local/uploaded items too.
6. Dismiss with Close, Back, scrim and drag; reopen after collapsing the player. Confirm legacy controls, explicit video playback and casting are unchanged.

Music comments are an undocumented upstream contract. A phone check is required before claiming live compatibility with this account and client version.
