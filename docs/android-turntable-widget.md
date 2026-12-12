# Circular turntable widget

The existing **Turntable** Android launcher widget is restyled in place; its
provider name, widget IDs and play/pause action are retained. It now shows:

- A transparent square containing the current cover, center-cropped into a true
  circle, with a restrained record rim/groove and no center spindle dot.
- One overlapping play/pause circle at the **physical southwest** (lower-left),
  including RTL locales. No previous/next/like clusters or rectangular backplate.
- Cover tap opens the app; the distinct playback target uses the existing widget
  playback/resume path and follows requested playback during buffering.

## Placement and resizing

Provider metadata still requests **2×2** cells and 110dp minimums, but now allows
horizontal and vertical resizing with the same 110dp minimum resize bounds and
no fixed maximum. Launchers can offer **3×3 and larger**. The actual launcher owns
cell sizing and resize-handle availability; existing placements may need to be
removed/re-added if a launcher caches the former nonresizable provider metadata.
The existing options-change receiver republishes the requested sizes. Android
12+ gets the existing responsive size map, older versions portrait/landscape
RemoteViews. Non-square placements center one square rather than stretching the
record into an ellipse.

The reference is the **top YouTube Music widget in the supplied screenshot**, not
the lower Metrolist widget, which was captured before the latest build was tested.
The cover now fills the entire centered square with no internal dp padding or
northeast offset, apart from a one-render-pixel antialiasing margin. Launcher
padding and cell dimensions remain controlled by the host, so identical physical
pixel size cannot be guaranteed across launchers or placements. Default 2×2 and
3×3-or-larger resizing are retained. Rectangular placements stay centered/square.

The playback circle is now larger than the screenshot reference, at **32% of
the square's side, clamped to 60–104dp** (previously 24%, 48–88dp). It retains the
southwest placement and circular glass style, without the reference's Like
control or rounded-square shape. It grows inward when the larger diameter needs
more room. A small inset of at least 6% of the control diameter reserves space
for its press pulse without clipping against the widget bounds. GPU and CPU
lens sampling use the same geometry as the control.

The control is no longer measured solely from bitmap intrinsic density.
Android 12+ receives explicit dp width/height setters for both the hit container
and image. On API 24–30 the wrap-content hit container receives minimum pixel
width/height, while the image has `adjustViewBounds=true` and maximum pixel
width/height equal to the computed button size. The image is centered in its
hit box. These max bounds prevent a density-scaled bitmap from expanding to
album size; bitmap density remains only a sizing aid on older hosts. Initial
RemoteViews and picker previews have the same 60dp default image bounds.

## Control-only press motion

A launcher-inflated XML StateListAnimator is attached **only to the playback
ImageView**, not its clickable FrameLayout. The ImageView inherits pressed and
enabled state through `duplicateParentState`; the parent keeps a fixed size,
position and click target. While enabled and pressed, the image's X/Y scale grows
to 1.10 over 110ms; on release/cancel it returns to 1.0 over 260ms with a small
overshoot. The circle and glyph scale around their own center. Repeated presses
interrupt the current animation; disabled state cannot grow the image. System
animator duration scale applies. There is no polling, bitmap frame stream or
delayed playback action. The glass texture scales during this brief pulse rather
than being re-shaded every frame.

Neither root nor control uses **`android.R.id.background`**. Moving that special
ID onto the control was an unsuccessful launcher-targeting experiment, followed
by a report of an album-sized control, and has been removed along with the
transparent oval background/outline workaround. The root and control use
separate application IDs, and only the control ImageView has a scale animator.
No animation acts on the cover, root, or hit container.

The runtime layout now has a **new resource identity**,
`widget_turntable_stationary`, used by the provider, previews and publisher. This
forces a fresh inflation instead of reapplying new view-ID actions to a cached
hierarchy from the previous layout, where the special background ID referred
to different view types/roles across versions. Existing widget provider identity
and widget instances remain unchanged.

The cover remains a static sibling with the same bitmap/dimensions across
play/pause, and the center dot remains removed. Cover-open and playback callbacks
are unchanged. Whole-widget movement was still reported after the previous
attempt, so no claim is made that it was a verified launcher fix. The new
explicit sizing and clean hierarchy need device verification. A third-party
launcher can animate its host independently of child StateListAnimators; if
whole-host motion remains with a correctly sized control, collect the launcher
name/version and a recording rather than add more unverified background-ID
workarounds.

The square-padding helper is shared with Expressive, whose existing 2dp inset
is preserved. Only Turntable opts into zero internal padding.

## Requested glass preset and platform limit

The fixed preset is **Frost 0, Refraction 0.25, Curve 0.25, Edge 0.10, Saturation
1.00, nominal Corner 30dp, Dispersion 0**; app/menu glass sliders do not alter it.
On **Android 13+**, the widget publisher now runs a real **AGSL RuntimeShader**
on an offscreen hardware canvas using RenderNode, HardwareRenderer and an
ImageReader surface. It reads back one software bitmap for RemoteViews. It does
not attempt to run RuntimeShader on a software Canvas, which is unsupported.
The GPU lens now uses the **Liquid 1.1.1 shader used by the app**, adapted from
[`LiquidShader.kt`](https://github.com/fletchmckee/liquid/blob/1.1.1/liquid/src/commonMain/kotlin/io/github/fletchmckee/liquid/internal/LiquidShader.kt).
Its source and Colin McKee's copyright notice are retained in
`TurntableLiquidShader.kt`, with the Apache 2.0 license in
[`licenses/liquid-LICENSE.txt`](licenses/liquid-LICENSE.txt). Changes to that
source preserve premultiplied transparency and composite its edge lighting over
transparent scene pixels. This is not the native Apple material or a hosted
Compose view.

The previous widget-specific shader only applied a slight radial scale by
multiplying refraction and curve. It did not implement Liquid's SDF lens. Now
refraction defines the curved edge region and curve defines the displacement,
using Liquid's nonlinear lens-depth formula. At the requested 0.25 curve, edge
samples can move by a quarter of the control width. The entire pre-control
widget scene (currently the cover and rim) is bound as the `content`
shader with the exact control-local translation/scale. This lets the lens bend
artwork details and pull cover pixels across its circular edge rather than
merely painting a tinted disk. The glyph stays sharp above the lens and is not
part of the sampled backdrop.

Source transparency is retained. There is **no constant-opacity black circle**
where the widget scene is empty. The 12% black tint affects sampled artwork RGB,
not empty-scene alpha, and angular SDF edge lighting is composited separately.
Frost remains zero (no blur), saturation and contrast are neutral, and dispersion
is zero (no RGB split). The circular shape scales the nominal 30dp corner to its
actual radius. Static vector art/control previews are still used by the picker
and initial RemoteViews until the first real scene publication.

Older Android versions and genuine GPU failures use a circular CPU specialization
of the same SDF/refraction/lighting math with bilinear premultiplied sampling,
not the former weak-scale/tinted-circle approximation. This is still a CPU
fallback, not a claim that AGSL can execute on those older APIs.

The readback path now waits for ImageReader's actual frame-available callback,
with a 500ms bound on the existing IO publication worker. Only lost/stopped
surface flags are immediately fatal; a redraw request or deferred frame is not
by itself a reason to discard GPU output. Missing images/buffers/copies and
failed shader construction produce warning logs before the software fallback;
successful GPU readbacks have a debug log. Native resources and the temporary
callback thread are closed/stopped after every render, including failures. This
is a robustness correction, not device confirmation that a particular failure
was occurring.

The launcher receives snapshots updated when the cover, control state or widget
size changes, so the shader responds to **this widget's own content**. It still
cannot capture/refract wallpaper, other widgets or launcher icons, or run a
per-frame touch shader inside the launcher. No wallpaper or overlay permission
is added. The glyph remains sharp; the larger control keeps the southwest placement.

## Rendering and lifecycle

When a Turntable is present, artwork now requests a **1024px source/decode**
instead of 300px, including the existing shared URL sizing helper for supported
image hosts. Failed promoted URLs retry the original URL. Local/offline artwork
continues through the same image loader and retained-cover fallback. A cached
300px decode cannot satisfy a new 1024px request. Widgets without a Turntable
keep their existing 300px request.

One record bitmap is reused across all responsive layouts and play states.
Instead of a fixed 384px render, its side is the square root of 30% of display
pixel area, clamped to 256–1024px. This raises detail on dense phones while
reserving space within the RemoteViews display-based bitmap budget. Control
images are capped at one quarter of the record side, at most 256px, rather than
the old 128px maximum. Even 16 responsive sizes plus the shared record stay at
most twice the record's pixel count, before minor density rounding. The
size/state cache remains bounded at 12 entries and invalidates with artwork.

Rendering uses the existing serialized IO widget publication path. There is no
per-frame spin, polling service, progress subscription, Compose host, wallpaper
permission or capture. Playback actions, buffering labels, idle resume and
other widget layouts are unchanged.

## Last-song retention

The cover now survives idle refresh and process recreation by reading the saved
playback queue, without starting a service or discarding metadata on temporary
null-song snapshots. The restored glyph is Play and uses the existing saved-queue
resume action. See [widget last-song restoration](widget-last-song.md) for the
persistence setting, empty/error cases and device checklist.

## Validation

Static Kotlin syntax/import/named-argument, XML/resource-reference and call-site
inspection, plus `git diff --check` only. **No builds, tests or device execution.**
Check adding/resizing 2×2 → 3×3 → larger/wide/tall, southwest placement and round
geometry, no center dot, larger touch area, press/release/cancel pulse on the
control only, rapid alternating taps, holding then dragging outside to cancel,
zero system animator duration scale, static cover bounds during playback changes,
no clipped circle at 1.10 scale, play/pause/buffering and disabled
controls, app launch, idle saved-queue resume, track changes, missing/offline art,
process restart, launcher preview, RTL/TalkBack, light/dark wallpapers and API
24–30, 31–32 software fallback and 33+ hardware shader rendering. Verify the GPU
image is nonempty, with smooth edges and no opaque rectangular backing. Confirm
fallback on unavailable hardware rendering and inspect repeated resize/track
changes for native-resource leaks. Check a high-contrast cover whose details cross the button and compare them
inside/outside the lens: the outer lens region should visibly displace details
and bend the cover edge. Change tracks and resize; the refracted pixels must
follow the current cover and placement, with an unwarped glyph. Check empty
scene pixels remain clear rather than filled with a gray disk. Check promoted
artwork online and retained artwork offline, plus responsive bitmap budget on
the target launcher. Debug Logcat can distinguish successful readback via
`Turntable Liquid GPU shader rendered` from `Unable to render turntable GPU lens`.
Verify genuine GPU failure uses the new CPU SDF lens without changing actions. GPU
shader compilation and device output remain unverified without running the app.
