# Modern player fix round — source audit and device-review handoff

Scope: `arena/53e64247-metrolist`. Phase 3 remains blocked. This report records source changes and binary font inspection, NOT a successful Android build or device acceptance.

Intended commit: `fix(player): align square artwork, blurred glass controls and SF text`

## Presentation changes

- Sharp cover: full-width square, top-aligned behind the status area. The existing 1600px `AppleFullArtwork` request and its distinct memory key remain unchanged. Neither playing nor paused changes its scale, corners, border, or inset. A non-square source is still square-cropped, exactly as the album hero is; an actual square source is not horizontally cropped.
- Extension: independent 256px exact Coil request, `modern-extension:<resolved URL>:256` memory key. It does not read or publish `LocalPlayerTrackArtwork`/mini bitmaps. It fills the entire player, including behind controls and navigation inset, at saturation 0.7.
- Softening path: existing common Compose `Modifier.blur(32.dp, BlurredEdgeTreatment.Unbounded)` on the extension container ONLY, constant scale 1.12 to hide blur edges. `FilterQuality.Medium` samples the low-resolution upscale. This is the common-blur path, not an added Android RenderEffect implementation. The project already calls this common blur API in PlayerScreen; Coil's painter API supports the sampling parameter. The implementation uses only common Compose/Coil APIs, requiring no new dependency or platform source-set API. Compilation for every target has NOT been run. Android <31 ignores Compose blur, so it retains the softer low-resolution upscale but will not look equally blurred.
- One continuous full-height black scrim uses the requested stops: 0/.16, .10/.07, .28/.05, .40/.22, .47/.62, .58/.76, .78/.87, 1/.93. No flat opaque palette-colour endpoint. An alpha-only mask blends the sharp square's final 22% into the extension, removing the hard geometric edge; it is not a second dark scrim. Both layers follow the existing next-artwork crossfade progress.
- True grayscale pixels stay neutral under saturation reduction and a black scrim; no palette/Google Blue fallback is used for the player's background. Missing/failed artwork can still leave the neutral black fallback. Actual grayscale screenshots are required for acceptance.
- One 30dp horizontal content column: title, favourite edge, seek and times have no independent horizontal inset. Title text block is clipped, followed by 12dp gap, 36dp more, 10dp gap, 36dp favourite. Marquee remains slow/single-line.
- Zero-width seek thumb and existing shared interaction/state logic retained. Modern-only `edgeAlignedTrack` respects the supplied 90%/22% colours, keeps round caps inside the slot, and omits a separate buffered-colour band. Legacy colours/track path remain the default when this flag is absent. All repository callers were inspected; `valueProvider` stays the final callback for trailing-lambda compatibility.
- Time labels: explicit 12sp named SF style, no 4dp horizontal inset. A 16dp visual seek frame centres the 4dp track: its lower edge is at 10dp, with the labels' line box beginning at 16dp (6dp gap before font-internal leading). Invisible 48dp seeking target remains. Live content retains its real LIVE label without a red Material badge.
- Transport: 68% centred cluster, 48dp previous/next targets with 34x28dp glyph slots; 56dp play target with 38dp glyph slot. White 88%. Existing 80dp transport frame preserves vertical landmarks.
- Volume: full column width; 20dp speaker slot + 8dp gap + flexible track + 8dp gap + 20dp speaker slot. Track slot is exactly column width minus 56dp. Row height 32dp. Dedicated original volume glyph variants have stroked x bounds 0..24 in a 24-unit viewport, avoiding the internal side-bearing inset of the general-purpose speaker vectors. Their 20dp outer edges align with the column in source geometry; device confirmation is still required.
- Utilities: no backgrounds, 22dp glyphs, 40dp targets, white 62%. Equal cells inside a 75%-width centred row put centres at exactly 25/50/75% of the column.
- Fixed bottom anchoring retained: bottom padding 16dp plus navigation inset; utility-to-volume 14dp, transport-to-volume 32dp, progress-to-transport 24dp. Title-to-progress is now 40dp (was 32dp), compensating for the smaller natural-height title block. No weighted vertical spacers distribute the normal player's controls. At an illustrative 894dp player height/24dp nav inset and normal font scale, arithmetic places title baseline about 60%, seek 68%, transport 78%, volume 88%, utilities 93%; these are NOT measurements of the user's device.
- Central glass tokens: player fill 15% white; artwork/navigation fill 18%; 1dp vertical border 35% white at top to 10% at bottom. Clip to shape, no elevation/shadow or per-button blur. Main player circles are 36dp/18dp glyphs. Collection circles remain 40dp/20dp. Shared share/more capsule uses the same artwork glass. Collection Play remains solid white.
- Modern image-loading indicators now receive neutral explicit colours; old image requests retain their defaults.

## Typography findings and surface table

The time-label path was NOT secretly forcing a system font: the adapter already passed `AppleStyleTypography.caption` to `PlayerProgressSlider`. The actual mismatch was the generic 13sp caption/16.25sp line height, not the requested 12sp/16sp. The shared component respects its explicit style argument. Another confirmed alignment/colour issue was the slider ignoring the caller's inactive colour and recomputing it internally.

All named styles and dynamic modern lyric styles disable font synthesis. Existing Bold resource mappings remain 700; binaries remain unchanged. The typography composition local now fails fast if used outside `AppleStyleTheme`, rather than silently falling back to `FontFamily.Default`.

| Surface | Named style | Bundled face / size / weight | Tracking; line height |
|---|---|---|---|
| Main player title | playerTitle | SF Pro Display Semibold, 22sp / 600 | -0.3sp; 26sp |
| Player artist, including linked/marquee artist text | playerArtist | SF Pro Text Regular, 16sp / 400 | 0; 20sp |
| Elapsed, remaining, actual LIVE label | playerTime | SF Pro Text Regular, 12sp / 400 | 0; 16sp |
| Seek gesture feedback | miniTitle | SF Pro Text Semibold, 15sp / 600 | 0; 18.75sp |
| Reconnecting overlay | button, own scoped modern theme | SF Pro Text Semibold, 16sp / 600 | 0; 20sp |
| Mini title | miniTitle | SF Pro Text Semibold, 15sp / 600 | 0; 18.75sp |
| Mini artist | caption | SF Pro Text Regular, 13sp / 400 | 0; 16.25sp |
| Album/playlist title | title | SF Pro Display Bold resource, 22sp / mapped 700 | -0.3sp; 27.5sp |
| Album artist / playlist owner | collectionSubtitle | SF Pro Text Regular, 16sp / 400 | 0; 20sp |
| Header metadata, number, explicit E, artist subline, footer summary/expander | collectionMetadata | SF Pro Text Regular, 12sp / 400 | 0; 15sp |
| Track title; modern no-results text | collectionRow | SF Pro Text Regular, 16sp / 400 | 0; 20sp |
| Play capsule | button | SF Pro Text Semibold, 16sp / 600 | 0; 20sp |
| Footer editorial description | collectionSubtitle | SF Pro Text Regular, 16sp / 400 | 0; 20sp |
| Compact lyrics header title | subtitle + existing Bold override | SF Pro Text Bold resource, 17sp / mapped 700 | 0; 21.25sp |
| Dynamic lyric lines | forSize | SF Pro Text below 20sp; Display at/above 20sp | 0 below 20sp; -0.3sp otherwise |
| Reused lyrics offset editor / in-tree Material text slots | scoped AppleStyleTheme role mapping | SF Pro resources by the mapped role; not system default | Mapped styles, legacy component layout unchanged |

`ArtistLinks` only constructs annotated links; it does not choose a text font. Album header Text supplies its named style. Modern track rows bypass legacy ListItemTitle/ArtistSubtitle. GroupedListItem's modern hook is a divider container with no text of its own. The Android mini host returns after AppleMiniPlayer, bypassing its legacy text.

### Remaining unconverted text (not claimed as “fonts everywhere”)

Host-owned selection toolbars/checkbox modes and overflow menus/dialogs outside AppleStyleTheme retain their existing typography. In particular, the playlist sort/reorder dialog, playlist editor/cover-note dialog, and Android collection/track/player menu sheets are not comprehensively restyled in this round. They may use system fonts. The generic LyricsOffsetEditor is different: it executes INSIDE the modern theme and inherits bundled roles. Legacy/off, desktop/TV, auto-playlists and unhooked shared-mobile hosts remain legacy. No global typography is changed.

### Supplied font binary inspection

FontTools was used as a temporary sandbox inspection tool, NOT a project dependency. Every file is a static CFF OTF, OS/2 version 4, 2048 units/em. There is no fvar opsz axis, STAT table, GPOS size feature, or OS/2 v5 optical point-size range. Therefore no numeric optical size can honestly be reported: Text versus Display is a distinct family/design, selected explicitly by the app's <20sp / >=20sp policy.

| Resource file | Internal family | Internal subfamily | OS/2 weight | Compose mapping |
|---|---|---|---:|---:|
| sf_pro_display_regular.otf | SF Pro Display | Regular | 400 | 400 |
| sf_pro_display_medium.otf | SF Pro Display | Medium | 500 | 500 |
| sf_pro_display_semibold.otf | SF Pro Display | Semibold | 600 | 600 |
| sf_pro_display_bold.otf | SF Pro Display | Bold | **600** | **700**, unchanged |
| sf_pro_text_regular.otf | SF Pro Text | Regular | 400 | 400 |
| sf_pro_text_medium.otf | SF Pro Text | Medium | 500 | 500 |
| sf_pro_text_semibold.otf | SF Pro Text | Semibold | 600 | 600 |
| sf_pro_text_bold.otf | SF Pro Text | Bold | **600** | **700**, unchanged |

Each font's best cmap has 4656 code points and covers printable ASCII, its own U+0020 space, NBSP, smart quotes, en/em dashes, ellipsis and U+2212 minus. The supplied English title/artist examples and time-label characters are covered in every face. There is no missing-glyph reason for those examples to mix system glyphs within a sentence. However, binary inspection does NOT prove runtime font loading or the absence of fallback on Android: no device glyph-run trace has been collected. Unsupported scripts (e.g. Malayalam) and emoji WILL need platform fallback. The report does not claim otherwise. SF Text Regular's space advance is 576/2048 em versus Display Regular's 420/2048 em: the families genuinely have different spacing. No spaces or font binaries were rewritten to disguise this.

## Full requested grep audit

Scope includes all ui/apple files, hooked shared AlbumContent/PlaylistContent/PlayerScreen, PlayerProgressSlider/PlayerArtistLine, GroupedListItem/AlbumComponents/PlaylistComponents/YTItemCards/ArtistLinks, and Android AlbumScreen/PlaylistScreen/MiniPlayer. Pattern: `MaterialTheme\.typography|FontFamily\.Default|FontFamily\(`. Paths abbreviated: `shared/` is shared common Kotlin package root; `android/` is Android ui package root. These are all hits, including inactive legacy branches; a hit is not automatically a modern leak.

Classification:
- AppleStyleTheme: the two FontFamily constructors are the required central resource registrations. No FontFamily.Default remains anywhere in the audited scope. Its MaterialTheme(typography=...) is a scoped provider, not a legacy-style read.
- PlayerProgressSlider: default timerTextStyle is legacy-compatible; modern passes playerTime explicitly.
- PlayerScreen: seek-label fallback only when no explicit style is passed; modern passes miniTitle. Other Material typography reads occur in legacy/fullscreen branches; the reconnecting read is now legacy-only, with modern status text separately scoped.
- AlbumContent/PlaylistContent: collapsed-title lambdas are not rendered by modern navigation. No-results text uses named modern styles in its conditional branch. Other-version/recommendation typography is in sections disabled for modern layout.
- AlbumComponents/PlaylistComponents: modern headers return before the legacy text path. Other album version cards are disabled on the modern collection screen.
- YTItemCards: modern SongListItem returns before legacy title/subtitle helpers; other hits belong to unrelated card types/helpers, not the modern collection row.
- Android MiniPlayer: old text is after the modern early return.
- Android PlaylistScreen: the cover-note dialog is host-owned supplemental UI outside the modern typography provider and remains unconverted, as disclosed above.
- GroupedListItem, ArtistLinks, PlayerArtistLine and Android AlbumScreen: no matching reads/constructors.

```text
android/screens/PlaylistScreen.kt:1157:                            style = MaterialTheme.typography.bodySmall,
shared/ui/components/YTItemCards.kt:145:    style: TextStyle = MaterialTheme.typography.labelSmall,
shared/ui/components/YTItemCards.kt:175:    style: TextStyle = MaterialTheme.typography.labelSmall,
shared/ui/components/YTItemCards.kt:339:                        style = MaterialTheme.typography.bodyMedium,
shared/ui/components/YTItemCards.kt:379:                style = MaterialTheme.typography.bodyLarge,
shared/ui/components/YTItemCards.kt:390:                    style = MaterialTheme.typography.bodySmall,
shared/ui/components/YTItemCards.kt:398:                    Text(text = " • ", style = MaterialTheme.typography.bodySmall, color = subtitleColor)
shared/ui/components/YTItemCards.kt:403:                        style = MaterialTheme.typography.bodySmall,
shared/ui/components/YTItemCards.kt:416:                        style = MaterialTheme.typography.bodySmall,
shared/ui/components/YTItemCards.kt:446:    style: TextStyle = MaterialTheme.typography.bodyLarge,
shared/ui/components/YTItemCards.kt:507:        MaterialTheme.typography.labelSmall.copy(
shared/ui/components/YTItemCards.kt:636:                            style = MaterialTheme.typography.labelSmall,
shared/ui/components/YTItemCards.kt:668:                style = if (largeText) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
shared/ui/components/YTItemCards.kt:876:                style = MaterialTheme.typography.bodyMedium,
shared/ui/components/YTItemCards.kt:887:                    val subtitleStyle = MaterialTheme.typography.labelSmall
shared/ui/components/YTItemCards.kt:965:                            style = MaterialTheme.typography.labelSmall,
shared/ui/components/YTItemCards.kt:1110:            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
shared/ui/components/YTItemCards.kt:1122:                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 12.sp),
shared/ui/components/YTItemCards.kt:1176:                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 17.sp),
shared/ui/components/YTItemCards.kt:1185:                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 12.sp),
shared/ui/components/PlaylistComponents.kt:113:            MaterialTheme.typography.headlineMediumEmphasized,
shared/ui/components/PlaylistComponents.kt:209:                    style = MaterialTheme.typography.titleLarge,
shared/ui/components/PlaylistComponents.kt:225:                style = MaterialTheme.typography.bodyMedium,
shared/ui/components/PlaylistComponents.kt:243:                        style = MaterialTheme.typography.bodyMedium,
shared/ui/components/AlbumComponents.kt:89:            style = MaterialTheme.typography.headlineMediumEmphasized,
shared/ui/components/AlbumComponents.kt:95:            style = MaterialTheme.typography.titleLarge,
shared/ui/components/AlbumComponents.kt:102:            style = MaterialTheme.typography.bodyMedium,
shared/ui/components/AlbumComponents.kt:191:            style = MaterialTheme.typography.bodyMedium,
shared/ui/components/AlbumComponents.kt:201:            style = MaterialTheme.typography.bodySmall,
shared/ui/player/PlayerProgressSlider.kt:70:    timerTextStyle: TextStyle = MaterialTheme.typography.labelMedium,
android/components/MiniPlayer.kt:1274:                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
android/components/MiniPlayer.kt:1284:                style = MaterialTheme.typography.bodySmall,
shared/ui/screens/PlaylistContent.kt:314:                            style = MaterialTheme.typography.titleLarge,
shared/ui/screens/PlaylistContent.kt:482:                                            style = if (modernLayout) AppleStyleTypography.collectionRow else MaterialTheme.typography.bodyLarge,
shared/ui/screens/PlaylistContent.kt:547:                                                        style = MaterialTheme.typography.titleLargeEmphasized,
shared/ui/screens/PlaylistContent.kt:686:                                            style = if (modernLayout) AppleStyleTypography.collectionRow else MaterialTheme.typography.bodyLarge,
shared/ui/screens/PlaylistContent.kt:744:                                            style = MaterialTheme.typography.titleLargeEmphasized,
shared/ui/player/PlayerScreen.kt:458:                    ?: MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, shadow = labelShadow),
shared/ui/player/PlayerScreen.kt:1721:                                                                style = MaterialTheme.typography.titleMedium,
shared/ui/player/PlayerScreen.kt:1728:                                                                    style = MaterialTheme.typography.titleMedium,
shared/ui/player/PlayerScreen.kt:2051:                                                                MaterialTheme.typography.titleMedium
shared/ui/player/PlayerScreen.kt:2053:                                                                MaterialTheme.typography.titleLarge
shared/ui/player/PlayerScreen.kt:2080:                                                                MaterialTheme.typography.bodyMedium
shared/ui/player/PlayerScreen.kt:2082:                                                                MaterialTheme.typography.titleMedium
shared/ui/player/PlayerScreen.kt:2534:                                style = MaterialTheme.typography.labelLarge,
shared/ui/screens/AlbumContent.kt:214:                            style = MaterialTheme.typography.titleLarge,
shared/ui/screens/AlbumContent.kt:347:                                                        style = if (modernLayout) AppleStyleTypography.collectionRow else MaterialTheme.typography.bodyLarge,
shared/ui/screens/AlbumContent.kt:403:                                                    style = MaterialTheme.typography.titleLargeEmphasized,
shared/ui/screens/AlbumContent.kt:521:                                            style = if (modernLayout) AppleStyleTypography.collectionRow else MaterialTheme.typography.bodyLarge,
shared/ui/screens/AlbumContent.kt:573:                                            style = MaterialTheme.typography.titleLargeEmphasized,
shared/ui/apple/AppleStyleTheme.kt:40:        @Composable get() = FontFamily(
shared/ui/apple/AppleStyleTheme.kt:48:        @Composable get() = FontFamily(
```

## Changed source files

```text
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtworkBackground.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleCollectionLayout.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleIcons.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleLyricsContent.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/ApplePlayerAdapter.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/ApplePlayerContent.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/ApplePlayerControls.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleStyleTheme.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/components/CrossfadeArtwork.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/components/sliders/PlaybackProgressSlider.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/player/PlayerProgressSlider.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/player/PlayerScreen.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/screens/AlbumContent.kt
```

This report is the additional changed file. No font binaries, dependencies, translation catalogs, bottom navigation or docs/rendering.md were changed.

## Validation and remaining acceptance

- Touched Kotlin syntax parsed; whitespace/diff checks run. These are NOT Kotlin compilation.
- Existing common APIs/signatures inspected, including Coil painter sampling and zero-thumb Material Slider track measurement. No claim that all source sets compiled.
- No Gradle build or device render performed in the sandbox, per the user's build workflow.
- Device checks still required: same-song playing and paused screenshots; album page to compare square scale; grayscale artwork; bright/dark artwork seam checks; Modern OFF sanity check. Verify full-height blurred colour, volume/seek edge alignment, smaller control geometry, marquee clipping and SF spacing.
- Requests may receive lower-detail artwork or fail offline; the original URL/decoded-size diagnostics remain available for the sharp hero. If player and album metadata point to DIFFERENT image sources, matching geometry alone cannot make the covers identical.
- At unusual display/font scales or short windows, this fixed-spacing layout needs device review; no proportional spacer was introduced to conceal that limitation.
- No Phase 3. No true iOS optical refraction or per-control backdrop capture is claimed.
