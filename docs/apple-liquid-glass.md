# Liquid integration for modern Search and navigation pills

The user explicitly requested [FletchMcKee/liquid](https://github.com/FletchMcKee/liquid), authorizing this dependency instead of the earlier custom scene-sampling approximation.

## Dependency and inspected API

- Version catalog pins `io.github.fletchmckee.liquid:liquid:1.1.1`.
- Added to `shared` commonMain via `implementation(libs.liquid)`. Existing Maven Central configuration is sufficient; no repository, SDK, Kotlin or Compose version changes.
- Inspected upstream **tag `1.1.1`, commit `b6131f365a8f7b2658ef17ccb3335fff4d0f6399`**: `Liquid.kt`, `Liquefiable.kt`, `LiquidScope.kt`, getting-started/limitations docs and build/version files. Upstream declares Apache-2.0; no library source is vendored.
- Uses `rememberLiquidState`, `Modifier.liquefiable` for explicit source scenes and `Modifier.liquid` for consuming surfaces.

## Shared material

`AppleGlassSurface.kt` now wraps LiquidState, not a custom GraphicsLayer. The original manually recorded canvas, coordinate translation, scale/offset lens approximation and blur-code sampling path have been removed. Liquid performs frost/refraction/dispersion/edge effects through its own implementation. Material tuning: 18dp frost, 0.10 refraction, 0.18 curve, 0.025 dispersion and 0.045 edge; neutral saturation and slightly increased contrast. Black translucent tint plus a restrained sheen/rim preserve white-text readability. Foreground text and icons stay outside the effect background box.

Existing Search pills/buttons/filters and dock/music/idle pills already route through AppleGlassSurface, so they use the library without replacing their callbacks/layout. Selected filters remain intentionally opaque high-contrast white. Existing capsule/continuous-transition shapes, rounded icons, transparent footer and black Search host/status area are retained. Artist/album/full-player artwork blur and the full-player synchronized artwork pair are untouched.

Upstream documents full refraction/dispersion on Android 13+ and other supported platforms, frost plus edge fallback on Android 12, and no frost on Android 11 or below. We keep an especially strong neutral tint where frost is unavailable. This is the upstream support contract, **not device verification**, nor a claim of Apple's native optics.

## Safe source/effect hierarchy

Upstream explicitly warns that an effect below an ancestor source using the **same LiquidState** can recurse and crash natively. Two stable states are therefore hoisted by the Android host:

1. **Main dock state:** source is the navigation scene on non-Search routes. The dock buttons and music sheet are sibling effect consumers, outside that source.
2. **Search state:** a dedicated `LocalAppleSearchGlassBackdrop` is supplied independently of the active route. Search always overrides its own effect-local with this dedicated state and marks only its list as a source; filters/input/buttons are sibling footer consumers. The raised Search music/idle pill uses the same Search state.

This separation persists while outgoing Search is retained during navigation: the main scene source can contain the outgoing Search subtree, but Search effects still use **Search state**, not the ancestor's main state. Search's own list source contains no same-state glass controls. Source nodes are not recursively tagged; effects themselves are not tagged as sources. No hand-written recursion flag is relied upon to mask an invalid Liquid hierarchy.

## Verification

Static Kotlin/Gradle syntax, TOML/resource checks, inspected upstream API/property names, source/effect wiring guards and `git diff --check` only. **No Maven artifact resolution, Gradle build, Kotlin test execution or Android/GPU rendering test was performed in the sandbox.** Compose binary compatibility and actual rendering/performance must be verified by the user's build/device workflow.

On the Nord 4: rebuild/install (Gradle will download Liquid), inspect scrolling content through Search and dock surfaces; keyboard open/close; idle/no-media; filters/Voice/Home/recognition; player expand/back/stop; repeated Home→Search→results→Home/Library and predictive Back to exercise retained transitions; rotation, foreground/background and large text; check for shader glitches, crashes and acceptable frame pacing. Older Android should be checked separately for the documented fallback. Modern OFF, desktop and rail paths keep their existing rendering gates.

## User demo preset supersedes initial tuning

Following `image-19.png`, the shared material now uses **frost 0dp, refraction 0.25, curve 0.25, edge 0.10, saturation 1.00, corner 30dp and dispersion 0.00**. Default glass shapes use a 30dp rounded corner (automatically radius-clamped on short pills); explicitly circular controls and selected/filter capsule geometry remain intact. Contrast is neutral (1.0). On RenderEffect-capable devices the black tint drops from 40% to 12%, and decorative sheen/rim strength is reduced, so the clear refractive lens is not masked by the previous frosted/dark treatment. Older pre-31 devices retain their stronger readability fallback. API 31–32 still cannot render runtime refraction; tuning cannot overcome that platform limit.

Added preset and shape-outline test fixtures; **not executed**. Syntax/static checks only, no build or device verification. Distortion needs textured/contrasting content underneath: a uniformly black region cannot show visible lens displacement even with these values. No underlying content/artwork is fabricated to make the lens appear active.

## Light readability frost

At the user's request, frost increases from 0dp to **4dp**. All other demo-preset parameters, tint, shapes and source/effect wiring remain unchanged. The preset fixture is updated; static checks only, no build, test execution or device rendering verification. Android 11 and earlier still cannot render frost.
