# Modern Android dialogs and profile menu

Modern alerts use a dark rounded panel with a fine highlighted rim, left-aligned
text, a gray secondary pill and a blue primary pill. Actions sit side by side at
normal text sizes and stack below 260 dp of action width or at font scale 1.4+.
The original action composables retain their callbacks, enabled state and focus
outline; their minimum bounds propagate to fill the pill. The panel uses a
translucent gradient, not a cross-window background blur or motion blur.

Settings text editors, sliders and confirmation prompts reuse this alert shell
in the modern layout; legacy dialog presentation remains available otherwise.
Custom-purpose dialogs that do not use these shared shells keep their layouts.

On modern touch Android, the profile button opens an anchored two-row menu:
Statistics and Settings. There is no account-name shortcut or account hero in
that menu. Popup positioning, outside/Back dismissal and delayed navigation use
the existing account popup infrastructure. Other platform account menus remain
unchanged. The compact menu is now 196 dp wide with a 14 dp corner radius,
48 dp action rows and no full-window account scrim. Outside/Back dismissal remains
active; Home and its header are no longer deliberately dimmed when it opens.
The compact menu uses the native popup anchored directly to the avatar's Box,
not the synthetic full-window popup layout used by the larger account menu.

Settings now has an Account section with Account, History and Integrations.
History and Integrations open their existing full screens and return to Settings
on Back. Account preserves sign-in, token login, channel switching and confirmed
sign-out. The entries use the settings registry so they are available to search
and expanded layouts as well as the compact Settings list. Sign-out retains the
existing credential-clearing and app-restart behavior.

Validation is static only: Kotlin syntax parsing, duplicate import/named-argument
checks, resource-reference checks and whitespace checks. No Gradle, build,
emulator or device tests were run. Check alert sizing, keyboard/large-text
behavior, popup anchoring/dismissal and authenticated/guest account flows on the
existing populated installation; never clear its data or uninstall it to test.

## Song and artist context menus

Modern touch Android song/artist menus use a compact, anchor-positioned popup
instead of the media bottom sheet. Song menus begin with supported Like, Dislike
and Play Next actions as SF-symbol-only controls; their localized labels remain
available to accessibility services. The rest are text-only rows, prioritizing
Song Details, playback-specific leading actions, Start Radio and View Album where
available. Other actions (downloads, playlist/library actions, sharing, credits,
etc.) remain accessible in the scrollable list. Switch to Video is offered by the
Android song menu only for the currently playing, video-capable song outside a
guest Listen Together session and while video mode is inactive. Legacy and mouse
menu hosts retain their presentation.

Artist menus use the same compact text-only list and promote Play Next when
available. The app does not expose song-style artist ratings; subscription and
artist blocking are not silently relabeled as Like/Dislike. That product choice
still needs clarification before adding two artist-rating controls.

The material is a translucent dark surface, not native Apple glass or a
cross-window blur. No full-window dimming popup is added for these context menus.
Check exact anchoring, edge clamping, details/submenu transitions, disabled/guest
actions, large text and all callbacks on device. Static checks are not a build or
a rendered UI check.
