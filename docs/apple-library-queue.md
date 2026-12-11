# Modern offline Library, expanded lists, and queue

## Scope

- Modern portrait phone Library opens an album grid backed by **Metrolist** downloads. It does not import or read official YouTube Music app downloads.
- The grid reads all stored album headers, not just bookmarked/liked albums. Complete collection keys come from the existing DAO completeness query, using song IDs validated by Android's `AudioCacheManager` against actual files/content URIs. Ordinary playback cache and partial albums do not qualify. Blocked content remains filtered.
- Room/download changes update the grid. Lifecycle-aware collection revalidates files when collection restarts after leaving the foreground. Existing local album loading and playback remain responsible for opening/playing tracks offline.
- The Library button in the grid opens the existing full library, retaining artists, playlists, search, multi-selection, imports, exports, and menus. System Back returns to the downloaded-album grid. Legacy/TV/desktop/tablet/landscape Library uses its existing screen.
- Modern expanded Browse lists reuse `AppleArtistBrowsePage`, including Home shelf expansions such as Song mixes. Home song-only shelves supply the same Play/Shuffle callbacks. Existing custom headers, pagination, retry, enabled/offline rows, row menus, and navigation remain wired.
- Modern portrait queue is embedded inside the existing modern player: compact current song header, title/overflow, flat artwork rows, trailing reorder handles, and the player's existing progress/transport/volume/footer. No infinity/automix/top chips. Queue options are in overflow instead.
- Queue session/event machinery remains shared: guest restrictions, queue lock, multi-select, reorder acknowledgement, swipe removal/undo, downloads, playlist actions, menus, shuffle/repeat, sleep timer, and navigation. Locked queues show dimmed handles; unlock through queue overflow to drag. Normal modern row taps play; selection-mode taps select.
- Legacy/TV/landscape queue sheets remain on their existing presentation. No glass parameters, artwork source keys, fonts, dependencies, database schema/version, or translation catalogs were changed.

## Verification

Performed static Kotlin parsing, resource/icon references, diff whitespace, and isolated in-memory SQLite completeness fixtures (complete unbookmarked album, partial album, stream-cache-only track, zero-byte download, unavailable tracks). Added `DownloadedAlbumLibraryTest` for metadata visibility, validated-ID completeness, and ordered offline loading; **not executed**.

No Gradle build, Kotlin tests, Android installation, device playback, or screenshot comparison was run in the sandbox.

## Device checks still required

1. Download an unbookmarked multi-track album in Metrolist. Confirm it appears only after all playable tracks finish, then enable airplane mode, open it, and play/skip every track.
2. Partially download another album; confirm it stays out. Remove a download or revoke custom-folder access, leave/re-enter the foreground, and confirm it disappears.
3. Open the full library from its button; verify existing saved collection/search/playlist operations, then Back.
4. Expand Home Song mixes and other song/album/artist shelves; verify shared rows, play/shuffle, pagination, retry, menus, and navigation.
5. Open Queue; verify compact header, no top pills, player controls below, footer toggle and Back. Unlock in overflow and reorder, including duplicate songs. Check selection/actions, remove/undo, shuffle/repeat/sleep timer, guest mode, landscape, TV, and modern-off behavior.
