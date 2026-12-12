# Context menus: Apple guidance and iOS 27 observations

Research date: 2026-12-11. Scope: the modern media/profile popup menu's dimensions, material and row treatment. Not a native UIKit implementation and not a claim about an unreleased successor to iOS 27.

## Sources and their authority

1. Apple, [Context menus](https://developer.apple.com/design/human-interface-guidelines/context-menus): few relevant commands, hide unavailable commands, short labels, restrained grouping and destructive commands last. The document also describes dimming and a lifted preview for a long-press context menu. It does **not** prescribe a fixed width, row height or shader frost number.
2. Apple, [Materials](https://developer.apple.com/design/human-interface-guidelines/materials) and [Meet Liquid Glass](https://developer.apple.com/videos/play/wwdc2025/219/): regular glass protects text legibility; clear is for media-rich backgrounds. Menus become a more substantial material than small controls. Avoid glass on glass: content on a glass surface uses fills/transparency/vibrancy, not another glass effect for each control. Large menu surfaces do not flip between light and dark as small controls can.
3. Apple, [Typography](https://developer.apple.com/design/human-interface-guidelines/typography): iOS default text is 17pt; prefer Regular over Light for legibility. This is general guidance, not a menu-specific sizing contract.
4. Independent iOS 27 simulator observations, Cranpose [PR 2382](https://github.com/samoylenkodmitry/Cranpose/pull/2382), merged revision `8489c7fd82fcb8221c1e4ceac6671bf0d5959f28`, [`MEASUREMENTS.md`, Context menu, native, 2026-11-18](https://github.com/samoylenkodmitry/Cranpose/blob/8489c7fd82fcb8221c1e4ceac6671bf0d5959f28/apps/liquid-reference/MEASUREMENTS.md): a three-action panel is 250 × 146pt, 42pt between rows, 10pt top/bottom content inset, labels about 29pt from the outer left edge, 16pt away from the preview. The associated implementation reports 32pt panel corners and 28pt label padding. These are **third-party measurements**, not Apple's published constants, and native menu widths vary by content/menu type.
5. Independent dark iOS 27 Quick Look pop-up measurement, [liquidglass PR 229](https://github.com/shayann07/liquidglass/pull/229): blur sigma approximately 8.17dp, dark face fit `53.14 + 170.52*x - 95.22*x*x` for normalized grey x. That report distinguishes pop-up menus from Safari select panels and Photos long-press menus. It explicitly does not measure rim, corner or shadow parameters. Its constants must not be called universal Apple settings.
6. Our renderer, FletchMcKee/liquid 1.1.1, [`InternalLiquidScope.kt`](https://github.com/FletchMcKee/liquid/blob/1.1.1/liquid/src/commonMain/kotlin/io/github/fletchmckee/liquid/internal/InternalLiquidScope.kt): `frost` is a radius, with `sigmaPx = 0.57735 * radiusPx + 0.5`. Figma Glass frost, Gaussian sigma and Liquid radius are **not interchangeable**.

No Apple Figma kit, font or upstream implementation was imported as part of this change. Public behavior and reported measurements inform an original adaptation in the existing renderer.

## Earlier iPhone-density implementation (superseded below)

- Shared menu metrics: nominal width 250dp capped by the window, radius 32dp, minimum row height 42dp, vertical panel inset 10dp, horizontal label inset 28dp, window-edge clearance/anchor gap 16dp. dp is our density-independent counterpart to points, not a guarantee of identical physical dimensions. Rows grow for translated/wrapped labels and font scaling; menus remain scrollable.
- Profile and media menus share those metrics instead of independent 196/224dp widths and 32dp rows. Media menus centre on their anchor when space permits and align to its edge otherwise. Existing avatar/end alignment and popup lifecycle remain for profile menus.
- Menu-only regular body treatment: 17sp Normal, 24sp line height (42dp with 9dp vertical padding). This intentionally supersedes the previous 13sp Light **menu** styling in favour of the requested Apple-like sizing. Dialogs retain their separately requested compact typography and inset-glass actions.
- A dedicated `Menu` material replaces reuse of the 24dp-frost dialog `Panel` material. The 8.17dp target sigma is converted to the renderer's radius at the actual density, rather than passing 8.17 directly as frost. Unsupported effects and absent sources retain the opaque-readable fallback.
- Menu face tone uses `contrast = 0.60`, grey `#373737` tint at 0.51 alpha, saturation 0.68. Before lens lighting and the finish this produces approximately 53 and 128 out of 255 over solid black/white. This is an explicit **linear endpoint approximation** to the third-party nonlinear face fit, not a copy of Apple's private shader. Refraction 0.18, curve 0.32, edge 0.16, zero dispersion and the existing finish/shadow are app-specific estimates, not measured Apple values. Menu settings are isolated from user-tuned dock glass and dialog materials.
- Exactly one Liquid surface per menu. Quick controls and rows use plain translucent selected/pressed/hover/focus fills, never independent Liquid layers. Unavailable media actions are hidden. Song Credits-first order and the requested compact-song action omissions remain unchanged.

## Limits and handoff

This change addresses the reported dimensions and frosting; it does **not** implement Apple's complete long-press presentation. The current app still uses its anchored, non-dimming popup without a lifted content preview or native button-to-menu morph. It does not reproduce the nonlinear/native adaptive material, vibrancy, per-user iOS appearance slider or Reduce Transparency/Increase Contrast responses. Apple UIKit/SwiftUI system components supply those behaviors on Apple platforms; changing numeric Compose presets cannot guarantee an exact match on Android. Native geometry itself also varies with content, text size and platform release.

Static Kotlin parsing, duplicate argument/import checks, string-resource checks and `git diff --check` only. No builds, tests, screenshots, emulator or device rendering were run. On the populated installation verify menu dimensions at normal/large fonts, narrow/landscape windows, top/bottom/right anchors, backdrop alignment and legibility over black/white/artwork, selected/hover/pressed states, credits/quick actions, outside/Back dismissal and legacy layout isolation. Do not clear app data.

## Earlier desktop screenshot correction (superseded by the iPhone references below)

The supplied Apple Music desktop screenshot supersedes the iPhone-density choice above. The requested Android popup now uses **212dp nominal width, 12dp panel corners, 28dp minimum text rows, 32dp icon strip, 4dp top/bottom inset, 10dp label inset and 6dp anchor gap**. The 16dp window-edge clearance is separate from the anchor gap. Text is **13sp Regular / 18sp line height**, with 4dp vertical row padding and no inter-row gap. These are app-specific reference-matching choices, not claims about macOS pixels or native iOS metrics. Larger text and long translated labels may still grow rows. The menu material itself is unchanged.

Order is now **quick icon strip → separator → Song Credits → remaining commands**. Thus Credits is the first *text* command, not above the icons. Existing compact-song action omissions remain.

A viewport-level, non-consuming pointer observer tracks the initially pressed pointer against actual row/icon bounds. Only the currently touched row receives the touch highlight as the finger crosses targets, even though Compose keeps the original clickable's hit path during a gesture. Bounds are transformed into viewport coordinates and clipped, so scrolling does not use stale hardcoded row indices. Leaving the menu, release, gesture cancellation or a second finger clears the tracking highlight. Hover and keyboard-focus feedback remain when no touch is being tracked. Unavailable rows are still hidden. This is highlight feedback, **not** a new slide-to-execute gesture: clicks, long presses, scrolling and dismissal remain with the original controls, avoiding command execution while dragging. It observes touches begun in the open popup; it does not transfer a host window's original opening long-press gesture into the popup window.

Media popup, compact profile popup and the alternate shared context-menu content use the same observer. Full alert dialogs retain their independent geometry/typography/actions. Static checks only; no builds or tests run. Device checks: slide slowly/rapidly across all rows and icons; leave/re-enter; lift/cancel; two fingers; tap/long-press actions; scroll a tall menu; mouse hover; keyboard focus; large fonts; Credits position; outside/Back dismissal.


## Current design: supplied iPhone 16 Pro Max references

The four supplied originals (`image-41.png` through `image-44.png`) are all **1320 × 2868px**. For the stated device that is 440 × 956 logical points at **3px/point**, with the same factor on both axes. Measurements used those originals, not the chat's resized previews. Physical phone height is not used to map screenshot pixels into Android dp. The following bounds are approximate (soft glass/shadow edges introduce roughly 1–2pt uncertainty):

| Reference | Approximate menu bounds in logical points | Size |
| --- | --- | --- |
| image-42, short menu | x 177–427, y 63–328 | 250 × 265pt |
| image-43, gray player | x 158–408, y 117–626 | 250 × 509pt |
| image-44, Home | x 132–382, y 95–543 | 250 × 448pt |

The repeated width across different anchors is the useful measurement; menu **height is content-driven**, not a fixed fraction of screen height. The reference header is about 76–77pt tall, with 20pt icons and 13pt captions below, not an icon-only 32pt strip. Plain rows are about 42pt apart; dividing sections add about 10pt on either side of a thin inset rule. A subtitle adds a 17pt line (up to two lines for album names). Corners are approximately 32pt. Row icons occupy 24pt boxes at a 28pt leading inset, followed by a 12pt gap; text begins around 64pt from the panel's left edge. The separators inset about 24pt.

Current shared menu metrics now follow those proportions: **250dp width, 32dp corner, 76dp labeled quick strip, 42dp plain rows (24dp icon + 9dp vertical padding on each side), 17sp Regular / 22sp primary type, 13sp / 17sp secondary type**. The footer/dock and full alert dialogs are not redesigned. Window clearance stays 16dp, and the app's existing 6dp gap to its actual anchor remains; the photos do not establish a universal anchor-gap value. Width is clamped in narrow windows, rows can grow for font scaling/translations, and tall menus scroll.

The first text command is still **Song Credits**, below the icon strip as explicitly requested, even though Apple's own references put View Credits later. The rest is grouped from the app model's original action groups, without inventing Apple-only commands, adding omitted actions back, changing callbacks, or hardcoding English section labels. Navigation rows render their existing secondary descriptions; modern song album navigation now supplies the real album name. Quick icons now have visible captions. The existing finger-follow, hover and keyboard-focus highlight remains; a plain fill is drawn above one glass panel, never glass per row.

### Darker face, not a gray lifted slab

For a low-detail area of `image-43`, RGB means sampled from original pixels (point coordinates shown) were:

| Area | Point rectangle | Mean gray, 0–255 |
| --- | --- | --- |
| Adjacent background | (414,515)–(434,545) | 67.45 |
| Menu interior | (370,515)–(390,545) | 42.24 |
| Adjacent lower background | (414,580)–(434,610) | 63.26 |
| Lower menu interior | (370,580)–(390,610) | 40.84 |

The adjacent smooth background is only a **proxy** for the occluded pixels, not a calibrated source capture. Nevertheless it exposes why the earlier gray-tinted face was much too lifted: its estimated transfer would produce about 73/72 over gray 67/63 before finish/lighting. The new menu-only face keeps contrast 0.60 and uses **black at 0.55 alpha**, giving the approximate grayscale transfer `0.27*x + 22.95` before lens lighting/finish: about 41/40 on those proxy values. It retains a sampled, blurred backdrop and colored spill instead of painting an opaque dark rectangle. The existing ~8.17dp sigma blur target, converted to Liquid radius, saturation 0.68 and lens settings remain; no numerical blur radius can be uniquely recovered from these flattened screenshots. This is a closer source-level approximation, **not** a device-verified pixel match or Apple's nonlinear/adaptive shader.

Validation: source parsing, duplicate import/argument and resource checks, geometry/material arithmetic inspection and `git diff --check` only. No build, tests, device screenshots, GPU inspection or rendering verification. Reference images/analysis intermediates are not added to Git. Verify the new layout over gray, red artwork and mixed Home content; section separators, long album names, Credits-first order, unchanged action omissions, touch highlighting, tap/long press, scroll, Back/outside dismissal, large fonts and legacy isolation on the populated installation.

## Follow-up: proportional compact scale and neutral quick controls

At the user's request, the iPhone-reference menu geometry and typography now share **one 0.85 visual scale**. Width is 212.5dp, plain row height 35.7dp, header minimum height 64.6dp, primary text 14.45sp/18.7sp and captions 11.05sp/14.45sp before system font scaling. Corners, icons, icon/text gaps, quick-control padding, section insets/padding, divider thickness and shadow use the same factor. Screen clearance and anchor gap are placement constraints and remain unchanged. Ordering, leading alignment, semantic sections and captions are unchanged; large fonts/long labels can still grow content rather than being clipped to a fixed panel height.

Like/Dislike/Play Next quick controls no longer paint their persistent selected fill. The true selected state remains in accessibility semantics, and pressed/hovered/focused/finger-follow feedback still appears during interaction. The glass material itself is unchanged. Static source checks only; no build/test/device verification.

## Player queue popup: real source, anchor and viewport

The modern player now provides its own remembered Liquid backdrop to its content **and sibling popup hosts**. The passive full-height `AppleSplitArtworkBackground` is registered with that state; foreground controls and popup effects are not. Previously player menus inherited the navigation page's source, which is not the visible player scene. The existing independent button-glass scene remains separate. This change does not alter the artwork decoding, reflection blur, tint or foreground image geometry. Older/unsupported rendering paths retain the readable fallback.

`ApplePlayerMenuLayout` holds the inline queue's measured window bounds. Queue-mode menus use that region, ending 8dp above its bottom (the seek bar follows immediately), rather than `windowHeight - 96dp`. The same region constrains both measurement and popup placement. Short menus grow from the actual anchor's top; tall menus clamp near the current-song header and scroll inside the bounded area instead of covering seek/transport/volume. No fixed percentage of screen height or screenshot pixels is used. Main-player overflow and inline row long-press targets now register their actual popup source too; the queue header's track overflow already did. Outside queue mode, ordinary anchored menu sizing remains.

The shared 0.85 menu scale, Credits-first text order, action omissions, neutral quick buttons and finger-follow highlight remain. The supplied Android screenshot appears larger than those reference-scaled metrics, but no installed APK/version was verified here; this update applies the same shared metrics to queue and other modern media popups and adds the missing height constraint.

The circled queue-title ellipsis is replaced by three horizontal glass buttons: Shuffle, Repeat (including Repeat One), and Sleep Timer, wired to existing queue events and playback permission gates. Secondary queue lock/selection/radio-chip options remain available by tapping or long-pressing the queue title. Legacy/TV/desktop queue headers are unchanged.

Static syntax, argument/import and string-resource checks plus `git diff --check` only. No build/tests/install/rendering verification. On device check the two overflow entry points, row long press, source sampling over varied player art, near-name placement, scroll-to-last command while seek remains unobscured, repeated queue open/close, rotation and large fonts; verify Shuffle, repeat cycle, Sleep Timer and queue-title secondary options.

## Highlight clearance correction

All shared modern context-menu surfaces (including compact profile menus) now reserve a **5.1dp gutter** (`6dp × 0.85`) between the glass rim and the interactive viewport. The viewport uses a concentric inner clip: outer radius 27.2dp minus inset 5.1dp = 22.1dp. This padding/clip lives **outside the scroll container**, so pressed/hover/focus/selected and drag-follow fills remain inset even when partially visible at the top or bottom of a scrolled menu. Existing per-row rounding remains inside this boundary. Text/icon/divider horizontal padding and plain-menu/profile vertical padding account for the new gutter to preserve alignment and compact sizing; quick-strip menus gain only the small fixed vertical clearance. Menu action order, typography, Liquid material and player seek constraints are unchanged.

Song-seeded Android mix queues now publish the localized `radio` title rather than formatting `song_mix_title`. Saved queues identified by auto-mix source metadata or the old generated seed title are relabeled on restore too; ordinary playlist titles are retained. Playback selection, recommendations and queue contents are unchanged.

Validation: static Kotlin parse, duplicate argument/import and resource-reference inspection, plus whitespace diff checks only; no build/tests. Device follow-up: run a finger over first/last text rows and quick actions, scroll while a row is highlighted, inspect the compact profile menu, start a song mix and restore a saved mix, and confirm normal playlist titles stay intact.

## Independent menu material controls

Appearance → Liquid Glass → Preview and sliders now includes **Menu Liquid Glass**: a dedicated production-menu preview plus persisted sliders for frost (Gaussian sigma in dp, default 8.17), refraction (.18), curve (.32), edge (.16), saturation (.68), contrast (.60), black tint opacity (.55), and dispersion (0). “Reset menu preset” restores those values without touching the original control preset; “Reset original preset” likewise leaves menu settings alone. Slider accessibility labels identify each parameter.

These replace only `AppleGlassMaterial.Menu`'s previously fixed shader values and apply consistently to the media/profile menu panel and its rows, not as separate nested per-row glass. The preview renders the actual menu surface/content over its own scrolling passive source, including quick actions, Credits-first text, inset highlights and dividers. Preview actions are inert. Shape, 0.85 scale, typography, row spacing, action order, transient highlights and queue seek clearance are unchanged. Menus on unsupported rendering paths keep the existing readable fallback instead of pretending refraction is available. Standard controls, dialogs/inset actions and Search footer material presets remain independent.

Static Kotlin syntax, duplicate import/named-argument and string-reference checks plus `git diff --check` only; no build/tests. On device inspect live slider response, extreme values, scroll the sample behind the preview, reset each preset independently, reopen settings/relaunch to check persistence, and inspect song/artist/profile menus. Runtime blur/contrast and cross-window sampling remain device verification items.
