# Modern Android dialogs and profile menu

## Dialog material and typography

Modern shared alerts use the Liquid renderer for the whole rounded panel, not an opaque dark gradient. The panel preset uses 24dp frost, 0.18 refraction and a neutral dark tint. Actions are separate glass layers with 8dp frost, 0.10 refraction, a different curve/edge setting and a dark upper inner rim with a lower highlight. Primary and secondary actions have different tints. These effects sample the underlying page independently; neither the dialog foreground nor another glass effect is registered as their source.

Popup/dialog overlap guards use screen coordinates for both source and effect. Existing in-window dock/header guards keep their original window coordinates. Source screen bounds are removed when the source detaches or changes scene. Unsupported rendering paths and missing sources retain the existing high-contrast fallback. This is the app's Liquid implementation, not a native Apple material or a claim of verified cross-window rendering on every device.

Text is a scoped platform sans-serif Light face: 13sp text/actions and 15sp headings, rather than the page's bold headings and semibold buttons. App/system font scaling remains in effect. Panel padding is 12dp and content/action spacing is 6dp. Alert actions retain at least 44dp height, stack below 260dp of available width or at font scale 1.4+, and keep their original callbacks, enabled states, dismissal restrictions and keyboard focus behavior.

Filled alert action slots use the shared `DialogButton` adapter. Inside a glass action it removes only the opaque button container and elevation. Outside that scope, including legacy/desktop alerts, it delegates the original Material appearance and behavior. Text buttons keep a visible white primary text color; making the theme's primary color transparent would incorrectly hide those labels. New filled confirm/dismiss slots should use this adapter too.

Settings editors, sliders and confirmation prompts reuse the alert shell. The custom Settings dialog surface uses the same glass panel and light type in modern mode. Other custom-purpose dialogs that bypass these shared shells retain their layouts.

## Profile menu

The modern touch profile popup remains anchored directly to the avatar's Box, with Statistics and Settings. Its 196dp panel is now Liquid Glass, with 13sp light text, 32dp minimum rows and 4dp vertical row padding. Rows can grow with font scaling. It has no full-window scrim; outside/Back dismissal and delayed navigation remain active. Account, History and Integrations remain in Settings, and authenticated/guest flows and stored credentials are unchanged.

## Song and artist context menus

Modern touch song/artist popups use the same glass panel. Song Credits is the first song-menu row, above the supported Like, Dislike and Play Next SF-symbol quick controls. The quick controls also use the inset-glass preset, with a different tint for selected states. The remaining rows are text-only, 13sp/light, with 32dp minimum height, 4dp vertical padding and no inter-row gap. The media menu is at most 224dp wide; it scrolls and clamps to screen edges. This intentionally makes rows denser than the former 48dp layout; check touch accuracy and large text on device.

The compact song and queue menus omit Play, Add to Playlist, Add to Queue, Pin/Unpin to Speed Dial, Edit and Song Details. Radio, album/artist navigation, library/download actions, sharing and other supported actions remain. Switch to Video remains limited to the currently playing video-capable song outside a guest Listen Together session while video mode is inactive. Legacy and mouse models retain their actions. No playlist, queue or metadata capabilities are deleted from the underlying app.

Artist menus retain their supported actions and Play Next quick control. Artist subscription/blocking is not relabeled as song-style Like/Dislike.

## Validation

Static Kotlin parsing, duplicate import/named-argument and resource-reference checks, source/caller inspection, early-return label checks and `git diff --check` only. No Gradle build, tests, emulator, installation or device rendering checks were run. Verify real page sampling behind alerts and anchored menus, inset button contrast and enabled/disabled labels, light text, large-text sizing, touch accuracy, menu ordering, credits transitions and outside/Back dismissal on the existing populated installation. Never clear app data or uninstall it to test.
