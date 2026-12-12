# Circular turntable widget

The existing **Turntable** Android launcher widget is restyled in place; its
provider name, widget IDs and play/pause action are retained. It now shows:

- A transparent square containing the current cover, center-cropped into a true
  circle, with a restrained record rim/groove and tiny spindle mark.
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

The reference playback footprint is about 24% of the cover diameter, with its
center 16.4% in from the cover's left and bottom edges. Those proportions replace
the previous 40% control and southwest-rim positioning. The control stays fully
inside the artwork bounding square while overlapping the circle's lower-left
edge, rather than hanging below it. Its diameter clamps to 48–88dp for a usable
minimum touch target and bounded growth on large placements. Small placements
can therefore have a proportionally larger target than the reference. It remains
**circular and glass-styled**; the reference's rounded-square button and Like
control are not copied. Bitmap intrinsic dp dimensions define the actual
wrap-content hit area on every supported API level. GPU and software lens sample
coordinates use the same inset as the visible control and touch target.

The square-padding helper is shared with Expressive, whose existing 2dp inset
is preserved. Only Turntable opts into zero internal padding.

## Requested glass preset and platform limit

The fixed preset is **Frost 0, Refraction 0.25, Curve 0.25, Edge 0.10, Saturation
1.00, nominal Corner 30dp, Dispersion 0**; app/menu glass sliders do not alter it.
On **Android 13+**, the widget publisher now runs a real **AGSL RuntimeShader**
on an offscreen hardware canvas using RenderNode, HardwareRenderer and an
ImageReader surface. It reads back one software bitmap for RemoteViews. It does
not attempt to run RuntimeShader on a software Canvas, which is unsupported.
The shader uses a bilinearly filtered album sample, radial refraction, edge
lighting and a clear tint. It uses the fixed preset above, but is a widget-specific
shader rather than the app's Compose Liquid renderer or Apple's native material.
Older Android versions, unavailable GPU output and rendering failures use the
software lens. The GPU path is API-gated, and closes its image, hardware buffer,
renderer and ImageReader after each rendered frame, including failure paths.

The launcher still receives an image, not a live shader or Compose view. It
cannot sample/refract the launcher's wallpaper or reproduce live touch
deformation. The image updates with artwork/playback/size changes, not every
frame. The glass therefore remains an approximation of the in-app material even
when the lens is GPU-rendered.

The control uses a sharp local refractive sample only where its lens overlaps
the known album pixels, mild black tint, restrained clear sheen/rim and a white
play/pause glyph. Frost is zero (no blur), saturation is neutral and there is no
RGB dispersion. The remaining translucent pixels reveal the real launcher
without pretending it was captured. Corner grows with the circular control,
rather than turning larger buttons into fixed-30dp rounded squares. The widget
picker/initial RemoteViews use static neutral record/glass-style vector previews
until real artwork/state is published. No wallpaper permission or capture is
added.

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

## Validation

Static Kotlin syntax/import/named-argument, XML/resource-reference and call-site
inspection, plus `git diff --check` only. **No builds, tests or device execution.**
Check adding/resizing 2×2 → 3×3 → larger/wide/tall, southwest placement and round
geometry, touch area against its visible bounds, play/pause/buffering and disabled
controls, app launch, idle saved-queue resume, track changes, missing/offline art,
process restart, launcher preview, RTL/TalkBack, light/dark wallpapers and API
24–30, 31–32 software fallback and 33+ hardware shader rendering. Verify the GPU
image is nonempty, with smooth edges and no opaque rectangular backing. Confirm
fallback on unavailable hardware rendering and inspect repeated resize/track
changes for native-resource leaks. Check promoted artwork online and retained
artwork offline, plus responsive bitmap budget on the target launcher. GPU
shader compilation and device output remain unverified without running the app.
