# Remembering the last widget song

Android playback widgets now restore the current entry from the existing saved
playback queue rather than replacing it with "Not playing" whenever the service
is absent. This applies to Turntable, Music, Expressive and the playback portion
of Playlists. The recognizer and playlist quick-pick selection are unchanged.

## Source of truth

`RememberedWidgetPlayback.kt` reads `persistentPlaybackState` and the matching
`persistentPlaybackPosition` checkpoint on IO. It uses the same decoder and
`restoredPlaybackState` filtering/index/shuffle logic as service and player
preview restoration. The restored current song supplies title, displayed artist
names, artwork URI, like state, duration and saved position. Current metadata
edits/artist aliases apply. Live streams have no saved progress display.

There is no widget-specific expiry, timestamp, separate queue, duplicated song
preference or dependency on the service remaining alive. The existing durable
playback checkpoint survives app process death and device restarts; idle widget
refreshes, resize and theme changes reconstruct its paused presentation. Cover
loading still uses the existing image loader and its retained/offline artwork
support. The widget cannot recover image bytes that the user deleted.

The existing **Restore queue on startup** preference is respected. It is enabled
by default. If disabled, the widget does not resurrect a queue the user chose not
to retain. A missing, empty, unreadable or unusable saved queue keeps the existing
localized empty presentation. Restoration does not write, clear or repair saved
playback data and cancellation is rethrown. Blocked entries are filtered by the
same policy used when resuming playback.

## Publication and playback

- All idle music/turntable/expressive refreshes and theme refreshes use the saved
  song. Playlists uses the same reader, retaining its "Choose something below"
  empty-state text when no song is restorable.
- An active service can temporarily report a null song during startup, queue
  restoration or teardown. Such a publication now uses remembered paused
  metadata instead of overwriting the widget with generic empty art/text.
- Real current-song snapshots take precedence immediately. Only a real current
  song gets the song/instance progress-publication token. Remembered metadata
  cannot accept progress from an old player instance.
- Remembered presentation always shows Play, not a persisted "playing" state.
  Previous/Next/Like remain inactive until there is a real player snapshot;
  service snapshots still respect the guest play/pause restriction.
- Widget Play keeps its existing command path. `PlayerConnection` binds and
  waits for playback restoration before delivering the deferred toggle, so the
  displayed saved queue entry matches the queue that will actually resume.

The existing queue checkpoint writer already saves queue/index changes, paused
positions, periodic playback checkpoints, background transitions and normal
service teardown. This change fixes widget consumption of that durable state;
it does not add a keep-alive service, alarm, boot receiver, timer or extra
periodic disk writes.

## Validation

Static syntax/import/call-site review and `git diff --check` only. No builds,
tests or device execution performed.

On a device, play a song and pause, dismiss playback, remove the app from Recents,
then leave widgets overnight and resize/change theme while the service is idle.
Repeat after process recreation/reboot. The same title, artist and cover should
remain with a Play glyph, and tapping Play should resume the restored queue.
Check a middle queue entry, shuffle, saved position, startup before queue restore,
new track selection, offline retained art, no history, disabled queue restoration,
blocked/unavailable entries, corrupt stored data, guest restrictions and progress
updates after a new playback instance. Multi-day display and actual launcher
behavior remain unverified until device testing.
