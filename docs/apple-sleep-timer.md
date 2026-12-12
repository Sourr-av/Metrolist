# Reference-inspired modern sleep timer

The modern touch timer uses a compact, max-400dp-wide Liquid Glass panel with a light orange time readout, a horizontally draggable/snapping minute ruler, fading edge ticks and a fixed centre pointer. Labels appear every five minutes. The selection supports 1–1439 minutes (the previous 23h59 limit), has a TalkBack progress action, and displays minute:second notation: the default fifteen-minute timer reads **15:00**, not 00:15. Quick glass presets select 15/30/45/60 minutes.

The panel itself uses the existing cross-window `Panel` material. Start, close, presets, end-of-song and advanced actions use independently sampled inset-glass layers above it, with primary/inset settings distinct from the panel and no new recursive source capture. Orange is the reference accent, not a claim of native Apple private rendering. The original controller, state flow and callbacks still own countdown/fade/expiry behavior.

Advanced options are collapsed initially. They retain exact hour/minute numeric input, validation, finish-current-song, fade-out, save-default and reset-to-saved-default actions. The input is validated by the existing `sleepTimerDurationMs`/`sleepTimerFieldValue` helpers; invalid/zero durations cannot start or save. End-of-song and finish-current-song remain gated by `allowEndOfSong`. Active timers show the live remaining duration (or end-of-song message), enabled option descriptions, cancel and close. Closing does not cancel an active timer.

Legacy, TV and desktop keep their existing timer UI. The shared window keeps outside/back dismissal and predictive-back scaling; passive taps inside the panel no longer fall through to its outside-dismiss detector. Body scrolling handles small windows and expanded options.

## Static verification and device follow-up

No Gradle builds, tests, emulator or installs run. Kotlin parsing, named-argument/import checks, XML parsing and resource-reference inspection, and `git diff --check` only. Verify on device: 15:00 default; tick dragging/fling/snap and presets; ruler endpoints 1 and 1439; exact hour/minute edits (including blank, zero and out-of-range); Start, live remaining, close/reopen, cancel; end-of-song permission, fade/finish options, save/reset; orientation, keyboard, large fonts, TalkBack progress control and outside/back dismissal. Glass/shader appearance still needs hardware validation.
