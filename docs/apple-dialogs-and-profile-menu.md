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
unchanged.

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
