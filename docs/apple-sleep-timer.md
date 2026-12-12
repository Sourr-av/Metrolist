# Reference-inspired modern sleep timer

The modern touch timer uses a compact, max-400dp-wide Liquid Glass panel with a light orange time readout, a horizontally draggable/snapping minute ruler, fading edge ticks and a fixed centre pointer. Labels appear every five minutes. The selection supports 1–1439 minutes (the previous 23h59 limit), has a TalkBack progress action, and displays minute:second notation: the default fifteen-minute timer reads **15:00**, not 00:15. Quick glass presets select 15/30/45/60 minutes.

The panel itself uses the existing cross-window `Panel` material. Start, close, presets, end-of-song and advanced actions use independently sampled inset-glass layers above it, with primary/inset settings distinct from the panel and no new recursive source capture. Orange is the reference accent, not a claim of native Apple private rendering. The original controller, state flow and callbacks still own countdown/fade/expiry behavior.

Advanced options are collapsed initially. They retain exact hour/minute numeric input, validation, finish-current-song, fade-out, save-default and reset-to-saved-default actions. The input is validated by the existing `sleepTimerDurationMs`/`sleepTimerFieldValue` helpers; invalid/zero durations cannot start or save. End-of-song and finish-current-song remain gated by `allowEndOfSong`. Active timers show the live remaining duration (or end-of-song message), enabled option descriptions, cancel and close. Closing does not cancel an active timer.

Legacy, TV and desktop keep their existing timer UI. The shared window keeps outside/back dismissal and predictive-back scaling; passive taps inside the panel no longer fall through to its outside-dismiss detector. Body scrolling handles small windows and expanded options.

## Static verification and device follow-up

No Gradle builds, tests, emulator or installs run. Kotlin parsing, named-argument/import checks, XML parsing and resource-reference inspection, and `git diff --check` only. Verify on device: 15:00 default; tick dragging/fling/snap and presets; ruler endpoints 1 and 1439; exact hour/minute edits (including blank, zero and out-of-range); Start, live remaining, close/reopen, cancel; end-of-song permission, fade/finish options, save/reset; orientation, keyboard, large fonts, TalkBack progress control and outside/back dismissal. Glass/shader appearance still needs hardware validation.

## Independent glass tuning

In **Settings → Appearance → Liquid Glass → Preview and sliders → Sleep Timer
Liquid Glass**, select an element and adjust its frost, refraction, curve, edge,
saturation, contrast, tint, dispersion and corner radius. Each selection has its
own saved material: the menu panel, Close, Start Timer, Cancel Timer, each of the
15/30/45/60-minute presets, End of current song, Advanced options, Apply time
(OK), Finish current song, Fade out, Save as default and Reset duration. Reset
selected glass removes only that element's override; Reset all Sleep Timer glass
leaves ordinary/menu glass and saved timer duration/behavior untouched.

The preview uses the production renderer over an independently scrollable sample
scene; it does not start a timer. The panel and all button effects still sample
only the passive page, not one another. Corner tuning also controls the panel's
shadow outline and the action clipping. Start/Cancel keep their light tint;
other elements use a dark tint. Glass parameters are bounded by the same slider
ranges at rendering. Older/unsupported rendering paths retain the opaque
readability fallback, so not every slider is visible there. Foreground labels,
selected-state accents and touch target sizes remain unchanged. The ruler and
numeric fields are not Liquid Glass and are not converted by these settings.

Overrides are stored as a version-tolerant JSON map in the reactive settings
preference `sleepTimerGlassJson`, using stable element keys rather than translated
labels. Missing/invalid storage falls back to the original panel/inset defaults
(with independent neutral saturation). No timer controller or callback changes.
Static inspection only; no builds/tests run. Device follow-up should include
per-preset isolation, advanced/active-state buttons, reopening after app restart,
selected/all reset, and verifying other menus/dialogs remain unchanged.

## Ruler selection haptics

Dragging/flinging the modern ruler emits one `TIMER_TICK` for each **observed new
selected minute**, including the final snap; it does not enqueue vibrations for
all the intermediate minutes skipped by a fast fling. Idle layout/recomposition
and programmatic preset/exact-time scrolling are silent. TalkBack progress
adjustments emit one selection tick when the selected minute changes.

The common haptics gate still honors `enableHapticFeedback`. Android had previously
silenced all app events: this change enables **only** the new timer-specific event
through ViewCompat's segment-tick feedback (respecting system/view haptic policy),
without restoring press/drag/other app haptics. iOS maps it to its existing
selection generator; desktop stays silent. Actual strength/support is device
owned. No permissions, timer callbacks, duration or persistence behavior changed.

The timer's full-window host and glass panel also participate in the shared
[button-to-popup morph](apple-glass-popup-morph.md), retaining independent saved
panel/button material settings. Hardware haptics and transitions remain untested.
