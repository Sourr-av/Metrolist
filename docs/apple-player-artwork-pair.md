# Full-screen player: strong blur and coherent artwork transitions

The user clarified that the reflected-artwork screenshot concerns the **full-screen player only**, not the mini-player artwork treatment.

`AppleArtworkBackground` retains its full-width square geometry, 1.04 zoom, existing upper/lower edge mask, typography/control geometry, distance tint and lower readability panel. Its formerly near-sharp 8/45/110px reflection layers are replaced by a **uniform 180px blur**, matching the strong album/artist backdrop radius. Vertical overscan/mirroring remains an implementation detail for filling the viewport, but no lightly blurred reflected figure is intentionally left visible. Lyrics use the same stronger backdrop; foreground lyrics/controls are not blurred. The full-screen transport's loading indicator is now a round progress ring rather than an expressive cookie shape.

`ApplePlayerArtworkFrame` performs one existing-contract 1600px source decode using `modern-full:$resolved:1600` (same sized source, Precision.EXACT and Scale.FILL). On a background dispatcher, it prepares the full cover plus a centre-cropped 256px thumbnail from **that exact decoded bitmap**; the thumbnail uses the existing platform fallback divisor 32 on old Android. Only the completed `PlayerArtworkFrame(url, cover, backdrop)` is published. There is no independent faster network image for the background to switch to first.

While a requested cover/thumbnail pair is pending, both displayed layers retain the last coherent pair. On success both switch together; on failure both become neutral instead of retaining stale artwork forever. Missing artwork also becomes neutral. Next artwork can preload through the same request/cache contract; audio-crossfade progress is used only when that pair is ready, and the sharp/background layers use the same progress. A ready next frame can be promoted on track change. Metadata and playback still follow the actual track; retaining a coherent previous picture during loading does not imply the old audio is playing.

No shared CrossfadeArtwork behavior, mini-player artwork decoder, album/artist decode or source matching pipeline was changed. Prepared frames are composition-lifetime values, not a new disk cache or DB entry. Cancellation is propagated; failures do not log raw exception payloads/URLs. Preparing a full bitmap can temporarily retain the prior pair and a prefetched next pair; inspect memory/frame pacing on device.

`ApplePlayerArtworkFrameTest` adds source-only pending/ready/failure/missing-source fixtures. Tests were not executed. Static syntax/resource/protected-source and diff checks are not compilation or rendering verification. No sandbox Gradle build/device test. On the Nord 4 check rapid next/previous (cold and warm cache), audio crossfades, offline/failure artwork, lyrics, neutral/bright images, repeated player expand/collapse and acceptable memory/frame pacing. The expected visual outcome is a coherent cover/background pair with strongly diffused continuation; not a claim that images load instantly or match screenshots pixel-for-pixel.

## Tap-to-toggle inset cover

The modern expanded player's artwork now toggles between the existing edge-to-edge,
soft-edge presentation (default) and a centered inset square with an 8dp corner radius.
The change animates over 300ms; inset mode removes the edge mask and 1.04x zoom,
adds a subtle shadow, and leaves the cover's pixels untinted over the blurred backdrop.
Its size is bounded by the status-bar/collapse area, horizontal insets, and the measured
normal controls block, so shorter screens shrink the cover rather than overlap controls.
The lower edge-to-edge glass panel fades away in inset mode.

Single tap uses the existing artwork gesture recognizer (including its accessibility
and keyboard action), retaining double-tap seek and swipe navigation. The presentation
choice is now the persistent `Settings.shared.modernPlayerSquareArtwork` preference,
shared by every track; lyrics, queue and app restarts do not reset it. Both modes use
the same atomic artwork frames, track crossfade, seek feedback, and mini/full-player
morph endpoints, with the morph corner following the cover shape.
Title-row actions now read Star then More; Star still downloads/removes a download,
and More retains its popup anchor. Legacy player layouts are unchanged. Modern video
now shares this player shell with a full-width, non-inset video frame only. Video taps
cannot change the saved song-artwork preference, and returning to audio restores it.
The cover-only zoom crop, edge fade and artwork morph capture do not apply to video.
Video fullscreen buttons are removed; PiP remains available and retains valid video
dimensions across surface handoffs. See [Rendering](rendering.md#artwork).

Validation: static source/resource inspection only; no builds or tests run. Device
verification of cover fit, gestures and collapse/expand transitions remains necessary.
