# SF Symbols in the modern UI

The fork owner requested the converted SF Symbols after discussing Apple's licensing restrictions. This change integrates a selected static vector subset; it does not claim permission from Apple or that a third-party MIT licence overrides Apple's glyph rights.

## Provenance

Source: https://github.com/cosmictaserdev-creator/Jetpack_SF_Symbols

Pinned revision: `f2d22ed50937183de95b6e356e30ed2841e136ad`.

The 56 selected symbols come from `sfsymbols/src/commonMain/kotlin/composables/sfsymbols/monochrome/SF<Name>.kt` at that revision. `ui/apple/symbols/SfSymbolVectors.kt` contains the adapted subset. Every path string and viewport dimension is preserved from its source file. The source paths, Git blob IDs and dimensions are recorded in [the source manifest](licenses/sf-symbols-sources.json).

The upstream [MIT notice and Apple glyph disclaimer](licenses/jetpack-sf-symbols-LICENSE.txt) are retained verbatim. The upstream disclaimer identifies the glyphs and names as Apple's intellectual property and describes the library as intended for educational, research and design interoperability purposes. It is not a blanket Android glyph licence.

## Integration

- `AppleIcons` keeps its existing property names, now returning the selected SF vectors. Player, collection/artist headers, modern rows, downloads indicators, playlist sheets, comments/replies and Replay actions pick these up without changing their callbacks.
- `AppleChromeIcons` maps Home, Library, Search, Voice and Music to House, Square Stack, Magnifying Glass, Microphone and Music Note symbols. Navigation routes and search/voice behaviour are unchanged.
- `AppleMenuSymbols` translates explicit existing Material vector names only inside modern menu presentation. This covers favourite hearts, share, play, shuffle, queue, playlist/library, download status, edit/delete, artist, notifications, pin/hide/block, refresh and common player actions. Unknown and branding icons pass through unchanged.
- The menu renderer copies only the icon field. Titles, enabled/loading/selected states, descriptions, click callbacks and alternate long-press actions remain the existing model's values.
- The player star remains Download/Remove Download. Favourite remains a heart in menus. No action is repurposed.
- Casting retains its existing cast icon rather than presenting an AirPlay symbol as support for a different protocol. The old, currently unused `AppleIcons.Output` alias is retained for API compatibility; this does not add AirPlay.

Legacy icons are not globally replaced. Desktop/TV and modern-off continue to use their existing presentation. This is not a complete replacement of every Material icon in Settings, custom utilities or third-party branding. Launcher/notification icons and font resources are unchanged.

## Adaptations

The upstream conversion uses native symbol proportions rather than square-stretching its viewports. The local builder retains that aspect ratio with a maximum intrinsic dimension of 24dp. Existing UI icon slots, button sizes, padding, touch targets, layout metrics and tint choices are unchanged. Different glyph ink bounds and optical sizes are expected; previous documentation about the original hand-drawn 24-unit icons no longer describes these glyphs.

Paths are opaque monochrome. Upstream paths' fixed 0.85 fill opacity is normalized to 1 so that existing white/grey/disabled tints are applied once, not multiplied by another opacity baked into the vector. This introduces no adaptive black/white logic or background sampling. Existing solid white Play buttons still use their intended dark foreground; glass foreground stays white.

The three queue/add-to-playlist vectors that replace AutoMirrored Material icons retain RTL auto-mirroring. Glyphs are cached lazily with Kotlin `lazy`; no per-frame path parsing or network icon fetch is introduced.

No Gradle dependency, repository, SF font, animation engine, full symbol catalogue or generated binary is added. The vector subset is about 70 KB of Kotlin source. Variable weights, multicolour symbols and SF animation effects are outside this change.

## Validation

Static checks only, per the owner's no-sandbox-build constraint:

- Source Git blob IDs checked against the pinned upstream tree.
- Selected path strings and viewport dimensions checked against the upstream files.
- Kotlin syntax, wrapper references, exact Material-name mappings, duplicate imports/arguments and whitespace checked.
- No Gradle compilation, Kotlin tests, device rendering, optical sizing or APK-size measurement was run.

On the phone, check the mini/expanded player, all five navigation icons, collection/artist actions, downloads indicators and modern menus. Verify both star states still download/remove and menu hearts still favourite/unfavourite. Check long-press Share/Lyrics, disabled/loading actions, RTL queue/playlist actions, and that icon ink fits the existing slots. Toggle modern layout off to confirm legacy icons remain unchanged.
