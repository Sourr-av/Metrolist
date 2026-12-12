# Button-to-popup Liquid Glass transitions

## Apple guidance reviewed

- [Applying Liquid Glass to custom views](https://developer.apple.com/documentation/swiftui/applying-liquid-glass-to-custom-views): coordinate related glass shapes with an identity and matched geometry; use materialization for distant/unmatched insertions. Container spacing controls when neighboring shapes merge. The guidance explicitly describes more than opacity changes.
- [Meet Liquid Glass, WWDC25-219, Dynamics (2:55–5:24)](https://developer.apple.com/videos/play/wwdc2025/219/): materialization modulates lensing; glass flexes with interaction, and a menu bubble pops open from the control to communicate a direct relationship to the content.
- [Animation.bouncy(duration:extraBounce:)](https://developer.apple.com/documentation/swiftui/animation/bouncy(duration:extrabounce:)): a tunable spring, with default perceptual duration 0.5s and base bounce 0.3. These are SwiftUI parameters, **not** Compose damping/stiffness constants.

This is an Android/Compose approximation using the existing Liquid renderer, not a port of Apple's private optical engine or SwiftUI's GlassEffectContainer. Compose uses an app-tuned damping ratio of 0.68 and stiffness of 380 for the linked popup's geometry. Alpha is clamped and does not bounce. Existing ordinary press springs and the dedicated mini/full-player morph remain separate.

## Shared implementation

`Modifier.appleGlass` and `AppleGlassSurface` automatically offer a glass-tagged popup origin on pointer press or keyboard activation. Menu action rows also offer their own bounds for a subsequent glass dialog/menu. Existing popup-source reset/consume logic prevents unrelated subsequent touches from reusing an old origin. Non-glass origins, legacy layouts and actions with no source retain their prior presentation.

`PopupSession` owns the spring alongside the existing visibility/input/retention state. The shared dialog/basic-alert/modern-alert and popup paths provide that session even when used without an explicit PopupVisibility parent. An explicit PopupVisibility remains necessary for retaining content through dismissal when the caller would otherwise remove it immediately.

The destination's outermost glass surface consumes the session. `ApplePopupGlassMorph` measures its foreground at the normal destination constraints, then measures **only the separate material** at the current interpolated dimensions. The live lens translates/resizes from the source's screen rectangle and interpolates its corner to the destination corner. Text/icons are revealed and clipped, never nonuniformly scaled or reflowed into a tiny button-sized layout. Position is in screen coordinates to bridge popup/dialog window offsets. Springs can overshoot the destination; dimensions cannot become negative. Geometry and interaction remain interruptible through the existing session state.

The source's material/foreground is hidden while its matched lens is owned by the popup, and restored on disposal (including cancellation), avoiding a second stationary bubble. Nested glass buttons do not all animate from the same origin; consumption is keyed by session, so a nested popup can still create its own transition. Existing source/effect sibling separation remains: no foreground, popup or button is added to its own sampled scene. The existing cross-window sampling fallback is retained.

Sourced context popups use the existing viewport-sized popup host, and Sleep Timer already uses a full-window dialog, allowing the material to travel from the tapped control. A bounded platform dialog that cannot contain the source rectangle instead materializes locally; it does not try to draw a clipped flight outside its window or change caller-owned security/window properties. No-source/non-glass destinations retain the previous popup animation. With system motion duration set to zero the geometry wrapper is skipped and the existing duration-aware animation path completes immediately.

No arbitrary route, inline accordion, platform-owned menu, or non-glass view is converted into a glass popup by this change. Existing Search and mini-player transitions remain owned by those controls.

## Validation

Static Kotlin parsing, import/named-argument checks, source/session wiring, modal-call compatibility inspection, and whitespace validation only. No builds, tests, emulator or device execution. Device review is still required for More → menu, profile → account menu, queue timer → Sleep Timer, menu-row → dialog, dismissal/reopening/interruption, nested popup ownership, scrolling source controls, window/inset changes, disabled animation scale, keyboard/TalkBack, and supported/fallback glass rendering.

## In-place corner anchoring (supersedes travelling placement above)

A linked menu now shares its **left or right edge and top or bottom edge** with
the source circle's bounds. It grows down/right when space permits and flips to
grow left/up near an edge; there is no anchor gap or centered-menu offset. The
chosen corner stays fixed through both expansion and spring overshoot. Tall
menus get a smaller scrollable viewport in the larger available quadrant rather
than sliding away from the button. Player menus still respect the queue region
above the seekbar. Other sourced popups (including profile) use the same placement.

The lens no longer interpolates its center between two locations. Foreground
labels also remain at their final coordinates and are revealed by the growing
lens, rather than translating with its center. The full-window Sleep Timer host
uses the same corner-based placement instead of centering the panel. Legacy and
unsourced dialogs retain their centered placement.

Viewport/safe-area constraints still take priority when the source is outside
the permitted region or a full-size dialog cannot fit beside it. A geometry morph
is only used when the two source/target edges actually coincide; otherwise the
existing local materialization fallback is used, **not a travelling bubble**.
This avoids pretending to pin a corner while flying it to a centered dialog.

Static parsing/import/named-argument and whitespace inspection only; no builds
or tests. Device follow-up: top-left/top-right/bottom-left/bottom-right triggers,
short-screen menu scrolling, source disappearance/restoration, queue seekbar
clearance, timer/profile placement, opening/dismissal and spring overshoot.

## Plain-button origins

Corner anchoring is now independent of whether the source has a glass background.
Every valid captured source in the modern layout sets `anchorToSource`; only actual
glass sources set `glassMorph`. Plain three-dot buttons therefore use the same
corner placement, available-quadrant sizing and player-region clearance as glass
buttons, without pretending the plain icon already has a glass surface. Shared
AppleIconButton now registers non-glass sources automatically as well.

The ordinary popup's scale-in uses the chosen source corner as its transform
origin, so it cannot slide an otherwise correctly positioned menu by scaling
about its center. The full-window dialog wrapper does not scale its entire
viewport around a separate anchored panel. Sleep Timer uses the same anchored
host for both glass and non-glass triggers. Glass lens interpolation/source
visibility behavior is unchanged; plain song/card rows are not hidden by menus.
Legacy layout and popups with no valid source keep their prior presentation.

Validation remains static only; verify plain collection/Home three-dot menus,
long-press song/card menus, opposite screen edges, small screens, and repeat
opening/closing on device. No builds or tests run.
