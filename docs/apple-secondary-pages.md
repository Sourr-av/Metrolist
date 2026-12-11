# Portrait phone and modern secondary pages

## Scope

This pass follows the fork owner's Replay, milestone and playlist-sheet references. It is scoped to modern mobile presentation except for the explicit Android portrait-only request. It adds no dependencies, bundled images or fonts, changes no translated catalogs and does not migrate or clear the database. The new labels live in the base English catalog only.

Recognition, login and Listen Together are not redesigned. Podcast-specific flows are retained rather than deleted. Existing desktop/TV layouts are retained because they share components with the phone app.

## Library and downloads

- The downloaded-album Library has a Downloads-manager entry above albums and a Downloaded Songs collection below albums.
- Downloaded Songs is a computed collection, not a separately maintained playlist. It uses durable DOWNLOAD records with validated files/content URIs, not streaming cache records.
- Complete multi-track albums are resolved through the same completion query used by the Library. Their song IDs are excluded using both `song_album_map` and `song.albumId`. Tracks from incomplete albums and one-track releases remain in Downloaded Songs. This groups by actual complete availability; old records do not prove whether the original download was initiated with an album button or several individual buttons.
- The new DAO query reads album mappings; no table, schema version or download-origin metadata is added.
- The mini-player star now invokes the existing song download/removal action, including its permission gate. The expanded modern player's star uses the same action. Liking remains available in song menus and Liked Songs remains separate.
- Downloads manager keeps pause/resume/retry/cancel and batch controls. Modern rows add artwork, separators and the same actual-byte/state ring used by album downloads. No progress is simulated.

## Portrait-only phone

Android's non-TV activity requests portrait at startup. Player window effects request and restore portrait rather than landscape/unspecified, including on fullscreen entry/exit. The shared player's landscape branch is disabled on non-desktop, non-TV hosts, including short/wide phone windows. Shared desktop/TV landscape code is deliberately not deleted. Android large-screen platform orientation overrides are not claimed to be defeated.

## Secondary presentation

`AppleSecondaryTheme` supplies the existing SF typography, neutral dark palette and rounded shapes only inside the modern mobile subtree. Modern-off, desktop and TV keep their previous themes.

- Settings and utility settings subpages use neutral grouped surfaces with static grouped corners instead of pressed-corner morphs. Their existing search, navigation, toggles, sliders and custom settings remain.
- History keeps its search, sort, grouping, selection, edit/delete, refresh and pagination, with flat neutral rows, modern type and horizontal More glyphs.
- Liked Songs and other auto-playlists use the existing modern album/playlist layout and its Back/More actions; selection and sort/reorder callbacks remain owned by the host.
- Song, album, artist and playlist menus use inset separated action groups, trailing icons, selection marks and the existing enabled/loading/long-press callbacks. The queue sheet follows the same presentation, preserving Like separately from Download. Player-menu groups reuse these rows; its volume and playback-speed controls remain.
- Add to Playlist has a searchable plain list, New Playlist action, actual membership/completed/error labels, selection and the existing Add/cancel workflow.
- New Playlist has a cover carousel using artwork from the actual songs being added, a centred name input and Close/Save controls. The selected artwork URL is saved as the existing local custom-thumbnail override after creation; it is not claimed to upload cover artwork to YouTube. No decorative preset selector or camera button is shown without a working backing action. Busy state prevents dismissal and duplicate creation.
- Library Create/Rename use the same modern sheet with their existing callbacks and destination control. Empty-library creation has no source cover to choose from; its existing asynchronous error reporting is retained.
- Normal playlist pages already use the modern collection/album-style presentation and continue to do so.

## Replay and milestones

Statistics keeps its real period/mode/custom-date controls, detail navigation, playback, menus, charts, refresh and export. Modern presentation adds a large listening-time hero and tall ranked artwork shelves.

Modern Wrapped uses a vertically scrolling current-year Replay report backed by the existing history/Last.fm aggregation. It retains sync/coverage notes, share/export and explicit playback of real ranked songs. The old chapter presentation remains for legacy/desktop.

Milestones are original vector medallions computed from the selected report's measured minutes, distinct-artist count and available ranked-song count. Only attained thresholds are shown, with a grid accessible from the milestones heading. They are report-scoped, not persisted lifetime achievements. No attainment dates, historical years or extra counts are invented. The UI intentionally omits the reference's “Reached” dates until reliable attainment-date data exists.

## Song credits

Song, player and queue menus expose Song Credits in modern mode. The sheet requests YouTube Music's `MPTC<videoId>` browse page through the pinned InnerTubeX WEB_REMIX client. It preserves upstream role headings and contributor names from `dismissableDialogContentSectionRenderer` sections. Writers/producers are never inferred from the artist, title, lyrics or video description.

Requests are bounded, use an isolated session that is closed in `finally`, and run through the existing decoding dispatcher. Closing/changing tracks disposes the sheet's request effect. Local/uploaded-library tracks show an unavailable state. Empty and retry states are distinct, and raw exceptions/URLs/credentials are not logged. The existing technical Song Details view remains separate.

Endpoint/schema research: https://github.com/Yigder/Prism/blob/main/app/src/main/java/com/prism/music/data/innertube/YouTubeMusic.kt (credits browse ID and upstream JSON field names). Rendering and parser code in this fork are original.

## Validation and device checklist

Only static checks are permitted in the sandbox for this fork: Kotlin syntax, resource references, duplicate named arguments/imports, reduced fixture JSON syntax and whitespace. A reduced credits parser case extends the existing parser fixture file but has not been executed. No Gradle compilation, Kotlin tests, live YouTube request or device/rendering checks were run.

On the phone, verify:

1. Individual download appears in Downloaded Songs; finishing a multi-track album removes its tracks from that collection; removing one album track restores the remaining individually available tracks there. Cache-only/missing-file entries must not appear.
2. Both stars download/remove the displayed song without liking it. Confirm permission denial and in-progress requests remain recoverable from Downloads.
3. Rotate before opening the player, while playing and around fullscreen entry/exit. Phone navigation and audio player must remain portrait.
4. Settings values persist; History selection/edit/delete and auto-playlist sorting/reordering still work.
5. Every menu retains Share (including long-press alternate Share), queue, library, download and navigation actions.
6. Add/create playlist remotely and locally, filter the chooser, handle duplicates, retry failures and reopen the resulting playlist to check the saved cover override.
7. Switch Statistics periods/custom dates, open details and export; compare displayed totals against the existing data. Open Replay, milestones and play/share its actual songs.
8. Open credits from a song, the player and the queue. Check a known credited song, unavailable credits and network retry; no previous-song credits should leak across skips.
