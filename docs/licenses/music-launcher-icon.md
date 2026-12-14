# Music launcher icon

The custom main-debug branding uses Apple's white-background, black-note Music icon,
chosen by the user as the fallback when a matching official dark asset could not be
verified. The artwork and mark belong to Apple. They are not original Metrolist art,
and no open-source licence for them is asserted here. This custom branding does not
imply Apple endorsement or affiliation.

## Source

The packaged image is the user-supplied `image-50.png`, 500 by 500 pixels. It replaces
the earlier crop from `image-49.png`; that screenshot crop is no longer packaged.

The matching light icon is displayed on this Apple Support page:
https://support.apple.com/en-us/118290

That page links the image:
https://cdsassets.apple.com/live/7WUAS350/images/apple-music-app-for-windows-icon-white.png

The same support source and its indexed image assets were checked for a dark
counterpart. No matching dark image could be verified, so the explicitly authorized
light fallback is used. No black version was fabricated by inverting/recolouring it.
The packaged pixels come from the attachment, not a direct download of Apple's
original image binary.

## Processing

- Preserve the whole supplied image at 500 by 500 pixels, including its alpha channel.
- Encode as lossless WebP at
  `androidApp/src/musicBranding/res/drawable-nodpi/music_launcher_artwork.webp`.
- No screenshot cropping, AI generation, reconstruction, sharpening or upscaling.
- The adaptive foreground uses a 20-percent inset over opaque white. Android still
  controls the outer launcher mask. The legacy icon and picker use the image directly.
- The themed icon is a white/transparent note mask extracted from the largest
  connected dark component in the central portion of the supplied image, excluding
  the tile and shadow. It is scaled down onto a 512-pixel transparent canvas and is
  not a separately sourced Apple mask.

The assets are included only in `debug` and the optimized benchmark variant targeting
`com.metrolist.music.debug.modern`. Normal release, Izzy and the separate benchmark
trial do not use this overlay. The app name remains Music. Widget fallback glyphs
and the saved artwork-framing preference are unchanged.
