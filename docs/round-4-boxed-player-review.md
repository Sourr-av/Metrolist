# Round 4 — boxed default / glass / device-review handoff

Branch: `arena/53e64247-metrolist`.

Commit message: `feat(player): default to boxed artwork with safe-area diagnostics`

## Scope / stopping point

A (boxed default) and B (glass) are implemented for a device build. D (audit) and E (logging) are included. **C is deferred until A/B pass device review**, as explicitly requested. No tap handler, expanded-state toggle, state persistence or expansion animation has been introduced. Phase 3 remains blocked.

The round-3 blurred full-height artwork/scrim code remains in AppleArtworkBackground.kt as `AppleExpandedArtworkBackground`. There are **no call sites** in the boxed player. It is retained, not deleted, and is not claimed as a usable expanded state yet. No blur-image request or full-bleed artwork scrim is composed by the default. The full-screen background is ONLY the muted tonal gradient required by A2.

## Implementation

- Cover is `(available player width - 48dp)` square, 24dp side insets. It starts after the actual status inset + 40dp handle/gap region, not a hardcoded Nord height. Rounded corners 12dp, no border. Common Compose `dropShadow` uses radius 24dp, down offset 8dp, black 35%. The modifier and graphics.shadow.Shadow constructor were checked against Compose source; no Android shadow/RenderEffect API or new dependency is used. The existing distinct 1600px artwork request is unchanged.
- Box bounds are measured with onGloballyPositioned. Existing artwork gesture modifier is forwarded to the cover, without an added tap interceptor. Swipes, seek gestures/long press and parent sheet dragging retain their existing callback path. There is no paused/playing artwork scale, shape or position branch.
- The existing artwork sampler checks saturation first and maps grayscale, low-saturation, failed sampling and Score's Google Blue fallback to a neutral tint. Neutral boxed stops are literal equal-RGB #141414 / #0D0D0D / #060606. Chromatic art uses heavily muted dark tones derived from its real seed; no theme/dynamic/Google Blue colour is injected. Naturally blue source artwork may still contribute a muted source-derived tone, not a synthetic fallback.
- Bottom controls use one 32dp-inset column and navigationBarsPadding. They wrap content and align to the bottom; the cover is a separate top-anchored layer. Extra window height therefore enlarges the cover-to-title gap, not the spacers inside the controls. No device-specific dp width/height or aspect-ratio conversion was introduced.
- Title retains playerTitle (22sp Display Semibold, 26sp line height, -0.3sp). Artist retains playerArtist (16sp Text Regular, 20sp line height, 0 tracking). Single-line slow marquee remains clipped within its text block. The existing ExplicitBadge vector is shown inline only for song.isExplicit. More/favourite stay 36dp, 18dp glyphs, white 90%, 10dp apart, at the column's right edge.
- Seek/time logic is unchanged. Modern seek remains 4dp, white 90% / 22%, zero thumb and 48dp invisible interaction target. Times retain the explicit 12sp/16sp playerTime style, white 60%, flush with seek ends. The 16dp seek frame leaves 6dp from visible track bottom to the time line-box top (plus font-internal leading). No fabricated centre badge.
- Transport centres derive from available width: 26/50/74% of the width before column insets. Touch boxes 48dp; previous/next glyph slots 40x22dp, play/pause 30x38dp, white 88%. Vector ink has its own proportions within those slots. Existing loading and guest mute/unmute behaviour remains; for ordinary playing/paused comparison only play/pause changes.
- Volume glyphs are now 24dp, with 8dp gaps and flexible track. The volume track is column width minus 64dp; the zero-thumb custom track retains its no-extra-padding paint contract. Existing volume callback/state are preserved. Dedicated original volume vectors have stroked x bounds matching their viewport, aligning outer edges with seek ends.
- Utilities remain lyrics / Android cast / queue, without circles. Glyphs 22dp, targets 40dp, white 60%; centres are derived as 24/50/76% of available width. Lyrics long press still opens the existing menu.
- Existing central AppleStyleGlass is reused without adding another glass system: player fill 15%, artwork/navigation fill 18%, 1dp white border from 35% at top to 10% at bottom, clipped to shape, no elevation/shadow or per-button capture. Collection back/more remain 40dp. Solid white collection Play is untouched. The cover's requested soft shadow is separate from glass controls.

## Bottom anchoring and reference interpretation

The named offsets below are **relative to the navigation-safe bottom**, with the actual runtime navigation inset added once by navigationBarsPadding. They are NOT fabricated measurements from the Nord 4. Logs print both distance from the physical window bottom and distance from the navigation-safe bottom, so this interpretation can be checked/tuned during review.

| Landmark | Applied at normal font scale, dp above safe bottom |
|---|---:|
| Utilities centre | 66 |
| Volume centre | 109 |
| Transport centre | 210 |
| Seek centre | 315 |
| Time-label line-box centre | 299 |
| Artist line-box centre | 369 |
| Title line-box centre | 392 |

The requested ~295 time-centre figure is approximate; the current frame produces 299 to retain the 6–8dp visual gap and 16sp line height. Actual rendered bounds are logged rather than claimed to be exact. These figures refer to line-box centres, not glyph baselines.

Derived fixed metrics: bottom padding 46dp, utility-to-volume gap 7dp, volume-to-transport gap 61dp, transport-to-progress gap 57dp, progress-to-title gap 36dp. Transport frame 48dp, volume frame 32dp, utility frame 40dp. Title/artist wrap naturally; font scaling can change text-line positions and must be reviewed. No weighted vertical spacer exists in the normal bottom block. The lyrics region retains its pre-existing flexible layout.

## Device logging / inset verification

Tag: **ModernLayout**. Logged on modern-player composition, window/inset changes, and changed measured bounds (unchanged identical bounds are suppressed):

- screenWidthDp, screenHeightDp from actual LocalWindowInfo.containerSize, density, fontScale.
- status-bar top inset and navigation-bar bottom/left/right in dp.
- navigationMode=unavailable: common WindowInsets does not reliably expose gesture vs 3-button mode; mode is NOT guessed from height.
- actual player viewport bounds and artworkBox width/height in dp, left/right/top/bottom in window px.
- bottomBlock, title, artist, seek, times, transport, volume and utilities measured bounds, with centres reported relative to physical window bottom AND navigation-safe bottom.
- declared offsets and applied fixed gaps/padding, labelled relative to navigation-safe bottom.

**Nord 4 logged dp values: unavailable until the user runs this build.** Physical millimetres, diagonal and aspect ratio cannot establish Android's configured logical dp dimensions or density. No phone/logcat is connected to this sandbox. No values have been invented.

Capture while the modern player is open:

```bash
adb logcat -v brief -s ModernLayout:D '*:S'
```

Run once in gesture navigation, then again in 3-button navigation (manually label which mode is active). The code path uses actual WindowInsets.navigationBars in either mode, including side insets, with no mode-specific hardcoded height. Source inspection verifies the same inset-aware path; **device verification in both modes has not been performed**. Compare the logged safe-bottom centres with the table and confirm navigation inset changes shift window-bottom centres while safe-bottom offsets remain stable. playerViewport logs help identify any ancestor padding/consumption differences.

## Font audit — no further font redesign

The user confirmed the SF appearance/spacing against Apple Music. This round changes no font binaries, mappings or typography styles. The required audit is recorded without claiming a new font problem or “fonts everywhere”.

| Text surface | Named style / font |
|---|---|
| Player title | playerTitle: SF Pro Display Semibold 22sp / 26sp, -0.3sp |
| Player artist | playerArtist: SF Pro Text Regular 16sp / 20sp, 0 |
| Elapsed/remaining/actual LIVE | playerTime: SF Pro Text Regular 12sp / 16sp, 0 |
| New inline explicit marker | Existing ExplicitBadge vector; not a text/font run |
| Seek feedback | miniTitle: SF Pro Text Semibold 15sp, 0 |
| Reconnecting status | button: SF Pro Text Semibold 16sp, 0, own modern theme scope |
| Mini title / artist | miniTitle Text Semibold 15sp / caption Text Regular 13sp, 0 |
| Album/playlist title | title: SF Pro Display Bold resource 22sp, -0.3sp |
| Artist/owner and editorial description | collectionSubtitle: SF Pro Text Regular 16sp, 0 |
| Header metadata / row number / explicit E / subline / footer / expander | collectionMetadata: SF Pro Text Regular 12sp, 0 |
| Track title / modern no-results | collectionRow: SF Pro Text Regular 16sp, 0 |
| Collection Play | button: SF Pro Text Semibold 16sp, 0 |
| Compact lyrics header | subtitle Text 17sp with existing Bold-resource override, 0 |
| Dynamic modern lyrics | forSize: Text below 20sp; Display at/above 20sp, 0 / -0.3sp |
| Reused lyrics offset editor and in-tree Material slots | Bundled role mapping from scoped AppleStyleTheme |

Host-owned selection toolbars, overflow menus, the sorting/reordering dialog, playlist editor and cover-note dialogs outside AppleStyleTheme remain on existing/system typography where applicable. Legacy OFF, desktop/TV, built-in auto-playlists and unhooked shared-mobile hosts remain legacy. No global fonts were changed. ArtistLinks constructs annotations only; the modern header Text supplies the family. Modern rows return before legacy YTItemCards text helpers. GroupedListItem's modern container has no text.

### Font binary metadata

Read directly from the eight supplied files with temporary FontTools inspection outside the repository (not a project dependency). Internal names/OS2 weights are binary metadata, not a runtime glyph-run trace.

| File | Internal family | Internal subfamily | OS/2 weight | Compose mapping | Optical size |
|---|---|---|---:|---:|---|
| sf_pro_display_bold.otf | SF Pro Display | Bold | 600 | 700 | Static family; no numeric opsz |
| sf_pro_display_medium.otf | SF Pro Display | Medium | 500 | 500 | Static family; no numeric opsz |
| sf_pro_display_regular.otf | SF Pro Display | Regular | 400 | 400 | Static family; no numeric opsz |
| sf_pro_display_semibold.otf | SF Pro Display | Semibold | 600 | 600 | Static family; no numeric opsz |
| sf_pro_text_bold.otf | SF Pro Text | Bold | 600 | 700 | Static family; no numeric opsz |
| sf_pro_text_medium.otf | SF Pro Text | Medium | 500 | 500 | Static family; no numeric opsz |
| sf_pro_text_regular.otf | SF Pro Text | Regular | 400 | 400 | Static family; no numeric opsz |
| sf_pro_text_semibold.otf | SF Pro Text | Semibold | 600 | 600 | Static family; no numeric opsz |

All are static CFF OTFs, OS/2 v4, with no fvar opsz axis, STAT table, GPOS size feature or OS/2 v5 optical-size range. A numeric optical size is not encoded in these fields. Separate Text/Display families implement the size policy. The central code assigns Text below 20sp and Display at/above 20sp, with 0 / -0.3sp tracking. Existing FontSynthesis.None is retained; both Bold files' internal 600 versus mapped 700 caveat is unchanged and no faux bold is added.

All eight cmaps contain printable ASCII, their own space glyph and the supplied English title/artist/time punctuation examples. Static inspection finds no missing glyph in those examples and no small-player text assigned Display tracking. It cannot prove which glyph runs Android loaded on the Nord. Unsupported scripts/emoji can still use platform fallback. No promise of zero runtime fallback or normal word spacing is substituted for device review.

### Complete grep results

Pattern: `MaterialTheme\.typography|FontFamily\.Default|FontFamily\(`. Scope: all shared ui/apple files, the hooked shared album/playlist/player hosts, PlayerProgressSlider/PlayerArtistLine, requested shared row/header helpers and ArtistLinks, Android MiniPlayer/AlbumScreen/PlaylistScreen. Paths abbreviated: shared/ = shared common Kotlin package root, android/ = Android ui package root.

Classification:
- ui/apple has only the two required FontFamily resource constructors in AppleStyleTheme; no MaterialTheme.typography read or FontFamily.Default. The scoped MaterialTheme typography provider is not a legacy read.
- PlayerProgressSlider's legacy default is overridden by playerTime in modern mode.
- PlayerScreen's seek fallback is bypassed by the modern style argument; its other reads are legacy/fullscreen and legacy-only reconnecting branches.
- AlbumContent/PlaylistContent modern no-results branches use named styles. Their old collapsed-title closures are not rendered by modern navigation; other-version/recommendation text is in sections disabled for modern.
- Modern AlbumComponents/PlaylistComponents headers and modern YTItemCards SongListItem return before legacy typography. Other card/helper reads are unrelated legacy/card paths.
- Android MiniPlayer's old text is after the modern early return. Android PlaylistScreen's cover-note dialog is intentionally listed as supplemental unconverted UI.
- GroupedListItem, ArtistLinks, PlayerArtistLine and Android AlbumScreen have no matching reads/constructors.

```text
android/screens/PlaylistScreen.kt:1157:                            style = MaterialTheme.typography.bodySmall,
android/components/MiniPlayer.kt:1274:                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
android/components/MiniPlayer.kt:1284:                style = MaterialTheme.typography.bodySmall,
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
shared/ui/player/PlayerProgressSlider.kt:71:    timerTextStyle: TextStyle = MaterialTheme.typography.labelMedium,
shared/ui/player/PlayerScreen.kt:458:                    ?: MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, shadow = labelShadow),
shared/ui/player/PlayerScreen.kt:1721:                                                                style = MaterialTheme.typography.titleMedium,
shared/ui/player/PlayerScreen.kt:1728:                                                                    style = MaterialTheme.typography.titleMedium,
shared/ui/player/PlayerScreen.kt:2051:                                                                MaterialTheme.typography.titleMedium
shared/ui/player/PlayerScreen.kt:2053:                                                                MaterialTheme.typography.titleLarge
shared/ui/player/PlayerScreen.kt:2080:                                                                MaterialTheme.typography.bodyMedium
shared/ui/player/PlayerScreen.kt:2082:                                                                MaterialTheme.typography.titleMedium
shared/ui/player/PlayerScreen.kt:2534:                                style = MaterialTheme.typography.labelLarge,
shared/ui/screens/PlaylistContent.kt:314:                            style = MaterialTheme.typography.titleLarge,
shared/ui/screens/PlaylistContent.kt:482:                                            style = if (modernLayout) AppleStyleTypography.collectionRow else MaterialTheme.typography.bodyLarge,
shared/ui/screens/PlaylistContent.kt:547:                                                        style = MaterialTheme.typography.titleLargeEmphasized,
shared/ui/screens/PlaylistContent.kt:686:                                            style = if (modernLayout) AppleStyleTypography.collectionRow else MaterialTheme.typography.bodyLarge,
shared/ui/screens/PlaylistContent.kt:744:                                            style = MaterialTheme.typography.titleLargeEmphasized,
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
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtwork.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleArtworkBackground.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/ApplePlayerAdapter.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/ApplePlayerContent.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/ApplePlayerControls.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleStyleTheme.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/player/PlayerProgressSlider.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/AppleBoxedArtwork.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/apple/ApplePlayerDiagnostics.kt
```

This report is the additional changed file. Existing shared host change is limited to modern-only measurement modifiers in PlayerProgressSlider; playback/seek logic and legacy defaults are unchanged. Glass is reused, not globally restyled.

## Checks and limitations

- Touched Kotlin syntax and git diff whitespace checks only; no lengthy sandbox/Gradle build. Static checks are not acceptance.
- No changes to dependencies, font binaries, translation catalogs, bottom navigation, fullscreen video, docs/rendering.md, queue/menu/download/sleep-timer logic or app data.
- Playing/paused geometry has no playback-state branch. Loading and guest volume controls still keep their existing semantics.
- A very short window/large font scale can leave little gap or overlap between separately anchored artwork and controls; no arbitrary shrinking or altered bottom offsets is used to conceal that. Nord screenshots and logged logical sizes are needed before tuning.
- Existing expanded blur/scrim is available in source only, not user-accessible, because C is deliberately deferred.
- No exact Nord dp values, nav-mode detector, two-mode physical inset test, font-run trace, successful build, or pixel-perfect match is claimed.
- Next: user build, same-song playing/paused screenshots, grayscale player, Modern OFF screenshot, and ModernLayout logs in gesture and 3-button modes. Only after A/B review should C be implemented. Phase 3 remains unauthorised.
