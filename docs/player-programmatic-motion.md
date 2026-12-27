# Tap and Back player motion

The fork owner's device report distinguishes two paths: finger-tracked opening and
closing are smooth, while tapping the mini-player or completing Back can appear
to stop during the transition. No frame-timing capture was available in the sandbox.

## Source finding and change

The modern sheet previously used the same underdamped spring for zero-velocity
anchor commands and gesture settling. Its raw progress can pass the open/closed
endpoints. The shared-leaf morph only runs between progress zero and one; its
geometry, chrome and container drawing also clamp progress to those endpoints.
A spring rebound can therefore switch endpoint/visibility state and the shared
handoff more than once instead of representing one continuous anchor transition.
This is a plausible source of a perceived pause, not proof of a dropped GPU frame.

`AppleMotion.playerAnchorSpec` is now a separate critically damped spring for
modern `expandSoft`/`collapseSoft` commands. It uses damping 1, stiffness 380 and a
0.5dp visibility threshold, matching the sheet's existing near-anchor tolerance.
From rest it approaches its target without crossing it and avoids the former
small-amplitude settling tail. These are app tuning values, not native Apple
constants or a measured duration guarantee.

Finger tracking, projection, release velocity, the existing damping 0.86/stiffness
158 gesture spring, overshoot allowance and gesture anchor selection are unchanged.
Legacy sheets still use their existing spec for both paths. Explicit animation-spec
callers keep their chosen spec. Bounds retargeting and cancelled-drag resumption
retain the active animation spec instead of switching an automatic transition back
to the gesture spring. Bounds retargeting still carries its sampled velocity.

No second animation clock, artificial delay, artwork reload, blur-quality change,
player recomposition rewrite or forced frame-rate setting is introduced. Interrupted
motion can retain velocity; this does not promise monotonic travel after a reversal.

## Validation

Static Kotlin syntax/import/call-site and diff checks only. The changed state and
factory declarations parse independently; the full BottomSheet file has existing
parser errors around unchanged annotated Compose callback types in both the pushed
and edited versions. No builds, tests, device installation, frame profiling or
claims of a measured FPS improvement. Verify on
the existing populated phone installation: repeated tap-open and Back-close, both
system Back button and completed Back gesture, top-handle close, quick reversal,
touching an in-flight transition, cancelled drags, slow/fast drag releases, inset and
edge-to-edge covers, playing/paused states, video, lyrics/queue Back precedence,
keyboard/inset changes and rotation. Compare with the previously smooth drag path.
If the hitch persists, capture frame timing around the tap/Back transition to
separate rendering work from the endpoint-handoff behavior addressed here.
