# Modern offline Library, expanded lists, and queue

## Scope

- Modern phone Library opens an album grid backed by **Metrolist** downloads. It does not import or read official YouTube Music app downloads.
- The grid reads all stored album headers, not just bookmarked/liked albums. Complete collection keys come from the existing DAO completeness query, using song IDs validated by Android's `AudioCacheManager` against actual files/content URIs. Ordinary playback cache and partial albums do not qualify. Blocked content remains filtered.
- Room/download changes update the grid. Lifecycle-aware collection revalidates files when collection restarts after leaving the foreground. Existing local album loading and playback remain responsible for opening/playing tracks offline.
- The modern phone Library has only the downloaded-album grid, with no link or toggle to the old Library page. It uses Home's fixed black 64dp header with “Library” and a 40dp account avatar; there is no Albums/Downloaded subheading. Phone rotation does not expose the old page. Legacy/TV/desktop/tablet Library retains its existing screen.
- The action beside Play on modern Android album pages is Download (checkmark when complete), not bookmark/save. It completes the album pagination and queues all playable tracks through the existing permission-gated download manager, independently of the visible sort/search or blocked-content projection. Album metadata/track maps remain stored by the repository; Library observes actual full-download completion. Playlist favorite actions and legacy album favorites are unchanged.
- Modern expanded Browse lists reuse `AppleArtistBrowsePage`, including Home shelf expansions such as Song mixes. Home song-only shelves supply the same Play/Shuffle callbacks. Existing custom headers, pagination, retry, enabled/offline rows, row menus, and navigation remain wired.
- Modern portrait queue is embedded inside the existing modern player: compact current song header, title/overflow, flat artwork rows, trailing reorder handles, and the player's existing progress/transport/volume/footer. No infinity/automix/top chips. Queue options are in overflow instead.
- Queue session/event machinery remains shared: guest restrictions, queue lock, multi-select, reorder acknowledgement, swipe removal/undo, downloads, playlist actions, menus, shuffle/repeat, sleep timer, and navigation. Locked queues show dimmed handles; unlock through queue overflow to drag. Normal modern row taps play; selection-mode taps select.
- Legacy/TV/landscape queue sheets remain on their existing presentation. No glass parameters, artwork source keys, fonts, dependencies, database schema/version, or translation catalogs were changed.

## Verification

Performed static Kotlin parsing, resource/icon references, diff whitespace, and isolated in-memory SQLite completeness fixtures (complete unbookmarked album, partial album, stream-cache-only track, zero-byte download, unavailable tracks). Added `DownloadedAlbumLibraryTest` for metadata visibility, validated-ID completeness, and ordered offline loading; **not executed**.

No Gradle build, Kotlin tests, Android installation, device playback, or screenshot comparison was run in the sandbox.

## Device checks still required

1. Use the Download button beside Play on an unbookmarked multi-track album (including an album with multiple pages). Confirm it appears only after all playable tracks finish, then enable airplane mode, open it, and play/skip every track.
2. Partially download another album; confirm it stays out. Remove a download or revoke custom-folder access, leave/re-enter the foreground, and confirm it disappears.
3. Verify Library shows just its clean title/account header and album grid, with no old-page link or Albums/Downloaded subheading. Rotate the phone and confirm it cannot expose the old page. Verify account actions work.
4. Expand Home Song mixes and other song/album/artist shelves; verify shared rows, play/shuffle, pagination, retry, menus, and navigation.
5. Open Queue; verify compact header, no top pills, player controls below, footer toggle and Back. Unlock in overflow and reorder, including duplicate songs. Check selection/actions, remove/undo, shuffle/repeat/sleep timer, guest mode, landscape, TV, and modern-off behavior.

## Album per-track download feedback

Modern Android album rows accept a title-adjacent accessory without replacing row menus, selection, numbering, explicit labels or playback gestures. It observes `SongDownloadManager.requests` plus the durable DOWNLOAD ID flow: pending tracks show an empty ring, running tracks an animated byte-progress ring (or indeterminate ring if total size is unknown), paused/failed states an appropriate neutral icon, and downloaded tracks a checkmark. A historical COMPLETED request alone is not enough to retain a check after a download is removed. Rendering is modern-only; legacy rows remain unchanged. Static wiring/syntax checks only, no build or device download test. Verify a multi-page album download, progress, completion, pause/failure/retry, removal, sorting/search and navigation away/back.

## Playback-state album action label

Modern album Play displays “Playing” while the actual playback state is playing a track belonging to that album (album ID or track membership, independent of visible sorting/search). Pausing or switching to another album restores Play. This is not a sticky optimistic click flag, and existing playback/queue actions remain unchanged. Legacy actions keep their existing label. Device verification remains required.
