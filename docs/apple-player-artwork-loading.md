# Modern player artwork loading follow-up

## Observed report and code findings

The user reports a current queue thumbnail appears immediately while the full player can retain the preceding track's art for 40–50 seconds. This was not reproduced on a sandbox device. The full player's former loader requested a separately keyed exact 1600px image and deliberately kept the previous sharp/backdrop pair until that request completed. The shared sizing interceptor can verify/refresh cached undersized artwork before returning it. Those code paths explain how an already-available small image could fail to help the full player; they do not prove the duration or network cause of every reported delay.

## Changes

- Current artwork can publish a queue/memory-cached still immediately, followed by a cache-only disk preview. If uncached, a separate queue-sized still request has a four-second budget.
- The 1600px request runs independently as a quality upgrade with an eight-second budget. Its existing `modern-full:$resolved:1600` key and exact decode contract are retained.
- A narrowly scoped `modern-player-preview:` interceptor path preserves the selected small URL and cache-only policies without source verification/refetch. Still-image YouTube URL fallback is retained; it does not fetch a video.
- Each quality level prepares both sharp cover and backdrop from the same source before publication. The existing 180px blur, geometry, sources, mini-player and artwork keys are not redesigned.
- A lower-quality late result cannot overwrite a completed HD result. Changed URLs cancel their jobs; publication checks cancellation and identity. `produceState`'s prior value cannot leak across URLs. Another track's art is never deliberately retained while the current one loads; a neutral background is preferable until the correct preview is ready.
- Upcoming full-player artwork only reads cache; it does not start another competing high-resolution download. Existing queue thumbnail preloading remains available.
- In modern mobile layout, automatic song canvases, song artwork video, and animated album covers are gated off at selection, visibility, fetch and preloading. Legacy/desktop preferences remain stored; modern-off restores their prior availability. Artist hero image/video policy and its resolution/network settings are independent and unchanged. Explicit user-selected music-video playback is not removed.
- The separate adaptive glass sampling introduced previously has been removed at the user's request; white foreground no longer triggers bitmap readbacks.

## Verification and limitations

Static Kotlin parsing, resource/duplicate-argument checks and targeted state/policy wiring review only. Common fixtures updated for no-stale-art display, preview-to-HD promotion/no downgrade and song-video versus artist-hero policy; **not executed**. No Gradle build, Android playback, network timing, memory/performance test, or screenshot comparison was performed.

Device checks: rapid next/previous and queue selection across unrelated albums; cached and uncached images; slow/offline network; HD completion/failure while skipping; closing/reopening the player; no incorrect previous artwork; synchronized sharp/background updates; 180px blur; no automatic song/album video lookup/player while artist hero video still works; white glass text/icons and unchanged live glass settings. If uncached thumbnail and HD both fail, the player stays neutral rather than showing a different song's cover. A source with only a small available still may remain at preview quality after the upgrade budget expires.
