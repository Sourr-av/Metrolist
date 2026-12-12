# No built-in update notices in this Android build

All Android variants now default to `BuildConfig.UPDATER_ENABLED = false` (the
Izzy variant already did). This custom build is updated externally rather than
being offered upstream Metrolist APKs. Existing updater checks already enforce
this flag, and the settings registry already hides the update pages when it is
false. This is a build policy, not merely a default preference that an existing
installation's saved `true` value could override.

The startup prompt host returns before starting any check, hourly polling loop,
new-version dialog or installed-release-notes lookup. On the next normal launch
it disables the persisted auto-check/notification preferences, clears old cached
offers/pending release notes/prompt counters, resets the updater's in-memory
state, and cancels **only** the updater notification (ID 1400). Music/library,
account/session, playback, and unrelated notifications are not touched. There is
no uninstall, app-data reset or downloaded-media deletion.

`hasPendingUpdate` also enforces the build flag, suppressing the account-avatar
red `!`, its update accessibility announcement, and the Home/title warning even
if a stale offer is supplied. Notification delivery has the same flag guard.
The crash screen no longer auto-checks or displays its update/check action when
the updater is disabled. Stale update notifications or restored update routes
immediately leave the update screens without displaying their messages, and the
APK download entry point also enforces the build policy. Genuine account/sign-in
failures are not hidden.

Scope: this repository's Android build variants, including the modern debug and
benchmark installs. iOS/desktop updater policies are unchanged. External app
stores/installers and the OS's package-install messages are outside this app's
control. Re-enabling the in-app updater would require a deliberate build-policy
code change, not a saved preference or version change.

Validation: static Kotlin parsing/import/named-argument inspection, updater flag
and badge/notification/startup/crash guards, and `git diff --check` only. No builds
or tests run. Device follow-up: install in place over the populated app, launch,
confirm the avatar/Home warnings and any prior update notification are gone,
and confirm normal playback and account actions remain available.
