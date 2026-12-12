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

The playback circle scales with the square (34% of its side), from a nominal
60dp diameter/30dp corner radius up to 88dp, always retaining a circular outline.
Its bitmap's intrinsic dp dimensions determine the actual wrap-content hit area
on all supported API levels; no API-31-only layout setters are required. Its
minimum target is larger than 48dp. A proportional southwest-rim inset keeps
it overlapping the record even when very large placements cap the button size. Glyphs and the rendered lens scale together.

## Requested glass preset and platform limit

The fixed preset is **Frost 0, Refraction 0.25, Curve 0.25, Edge 0.10, Saturation
1.00, nominal Corner 30dp, Dispersion 0**; app/menu glass sliders do not alter it.
This is explicitly a **software-rendered glass-style approximation**, not the
live Compose Liquid shader or Apple's native material. A RemoteViews widget
cannot execute that Compose renderer, sample/refract the launcher's wallpaper,
or reproduce its live touch deformation.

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

One 384px record bitmap is reused across all responsive layouts and both play
states for the current cover. Control bitmaps are capped at 128px and their
size/state cache at 12 entries. Both caches invalidate on artwork replacement.
Rendering runs through the existing serialized IO widget publication path; there
is no per-frame spin, new polling service, progress subscription, Compose host,
or new artwork request. Existing error handling, startup gates, cached/offline
cover loading and idle resume remain. Other widget designs/actions are unchanged.

## Validation

Static Kotlin syntax/import/named-argument, XML/resource-reference and call-site
inspection, plus `git diff --check` only. **No builds, tests or device execution.**
Check adding/resizing 2×2 → 3×3 → larger/wide/tall, southwest placement and round
geometry, touch area against its visible bounds, play/pause/buffering and disabled
controls, app launch, idle saved-queue resume, track changes, missing/offline art,
process restart, launcher preview, RTL/TalkBack, light/dark wallpapers and API
24–30 versus 31+. Verify responsive bitmap budget on the target launcher.
