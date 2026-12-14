# Black Music launcher icon

The custom main-debug branding uses Apple's black/glass Music icon as requested by
the user. The Apple Music artwork and mark belong to Apple; they are not original
Metrolist artwork, and no open-source licence for them is asserted here. The custom
branding does not imply Apple endorsement or affiliation.

## Source

The actual source is the user-supplied `image-49.png` reference, 1200 by 675 pixels.
Only the icon on its left is used. The Apple wordmark, divider and right-hand panel
are excluded. It replaces the previous user-supplied CD-case image.

Apple's https://www.apple.com/apple-music/ page was consulted for an official asset.
The page linked this icon image:
https://www.apple.com/v/apple-music/ah/images/overview/apple_music_app_icon__ehrv06ssfpea_large.png

The binary could not be retrieved in this environment, so it is **not** the source
of the packaged image. An official Windows light icon was also found, but it was not
the requested dark/glass artwork and was not used. The packaged asset must not be
described as a verified official download or an up-to-date extracted Apple app asset.

## Processing

- Crop rectangle in the supplied image: left 112, top 64, right 656, bottom 608.
- Keep the 544 by 544 crop at native resolution. Encode as lossless WebP in
  `androidApp/src/musicBranding/res/drawable-nodpi/music_black_icon.webp`.
- No AI generation, reconstruction, sharpening or artificial resolution increase.
- The adaptive foreground uses a 20-percent inset over opaque black. Android still
  controls the outer launcher mask. The legacy icon and picker use the crop directly.
- The themed icon is a white/transparent note mask, extracted by selecting the largest
  connected near-white component inside crop region `(125, 105, 410, 455)` and scaled
  down into a 512-pixel transparent canvas. It is not a separately sourced Apple mask.

The assets are included only in `debug` and the optimized benchmark variant targeting
`com.metrolist.music.debug.modern`. Normal release, Izzy and the separate benchmark
trial do not use this overlay. Widget fallback glyphs are unchanged.
