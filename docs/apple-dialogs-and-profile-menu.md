# Modern Android dialogs and profile menu

## Dialog material and typography

Modern shared alerts use the Liquid renderer for the whole rounded panel, not an opaque dark gradient. The panel preset uses 24dp frost, 0.18 refraction and a neutral dark tint. Actions are separate glass layers with 8dp frost, 0.10 refraction, a different curve/edge setting and a dark upper inner rim with a lower highlight. Primary and secondary actions have different tints. These effects sample the underlying page independently; neither the dialog foreground nor another glass effect is registered as their source.

Popup/dialog overlap guards use screen coordinates for both source and effect. Existing in-window dock/header guards keep their original window coordinates. Source screen bounds are removed when the source detaches or changes scene. Unsupported rendering paths and missing sources retain the existing high-contrast fallback. This is the app's Liquid implementation, not a native Apple material or a claim of verified cross-window rendering on every device.

Text is a scoped platform sans-serif Light face: 13sp text/actions and 15sp headings, rather than the page's bold headings and semibold buttons. App/system font scaling remains in effect. Panel padding is 12dp and content/action spacing is 6dp. Alert actions retain at least 44dp height, stack below 260dp of available width or at font scale 1.4+, and keep their original callbacks, enabled states, dismissal restrictions and keyboard focus behavior.

Filled alert action slots use the shared `DialogButton` adapter. Inside a glass action it removes only the opaque button container and elevation. Outside that scope, including legacy/desktop alerts, it delegates the original Material appearance and behavior. Text buttons keep a visible white primary text color; making the theme's primary color transparent would incorrectly hide those labels. New filled confirm/dismiss slots should use this adapter too.

Settings editors, sliders and confirmation prompts reuse the alert shell. The custom Settings dialog surface uses the same glass panel and light type in modern mode. Other custom-purpose dialogs that bypass these shared shells retain their layouts.

## Profile menu

The modern touch profile popup remains anchored directly to the avatar's Box, with Statistics and Settings. Profile/media menus now use the common iPhone-reference proportions at a shared 0.85 scale: 212.5dp nominal width, 27.2dp corner, 8.5dp vertical inset and 35.7dp minimum rows, with 14.45sp Regular menu labels. Rows grow with font scaling. There is no full-window scrim; outside/Back dismissal and delayed navigation remain active. Account, History and Integrations remain in Settings; authenticated/guest flows and credentials are unchanged.

## Song and artist context menus

Modern touch song/artist popups use a dedicated menu material rather than the dialog panel preset. The blur target is approximately 8.17dp Gaussian sigma, converted to Liquid's radius at the current density; the tone/lens settings remain an Android approximation, not Apple's private material. The face now uses black at 0.55 alpha rather than the earlier lifted gray tint, based on the supplied gray iPhone reference. Quick controls have icons with visible captions in a 64.6dp header; rows have leading 20.4dp icons and secondary descriptions where supplied. Sections reuse the model's existing action grouping with inset separators and 8.5dp vertical section padding. Quick controls and row state highlights are ordinary translucent fills on the single menu glass surface, not nested glass. Quick buttons no longer retain a selected background; accessibility selection and transient touch/hover/focus highlights remain. Song Credits is the first text command immediately below the supported Like, Dislike and Play Next icon strip. Unavailable media actions are hidden. The menu scrolls and clamps to window edges. In the modern inline player queue it instead stays within the measured header-to-seek region (8dp seek clearance), samples the dedicated player backdrop, and retains the same compact metrics.

See [the research record](apple-context-menu-research.md) for primary Apple guidance, independent iOS 27 measurements, exact adaptation values and known differences. The four full-resolution iPhone references now supersede the earlier desktop-density choice. Measurements use 1320 × 2868px originals at 3px/point, not physical phone height. Menus now apply a uniform 0.85 scale to the measured layout: 14.45sp/18.7sp primary and 11.05sp/14.45sp secondary typography, 7.65dp vertical row padding and gaps only between semantic sections. Touch-drag highlighting follows the current row/icon without intercepting existing scrolling or executing commands while dragging. Dialog geometry/type/inset-glass actions above are unchanged.

The compact song and queue menus omit Play, Add to Playlist, Add to Queue, Pin/Unpin to Speed Dial, Edit and Song Details. Radio, album/artist navigation, library/download actions, sharing and other supported actions remain. Switch to Video remains limited to the currently playing video-capable song outside a guest Listen Together session while video mode is inactive. Legacy and mouse models retain their actions. No playlist, queue or metadata capabilities are deleted from the underlying app.

Artist menus retain their supported actions and Play Next quick control. Artist subscription/blocking is not relabeled as song-style Like/Dislike.

## Validation

Static Kotlin parsing, duplicate import/named-argument and resource-reference checks, source/caller inspection, early-return label checks and `git diff --check` only. No Gradle build, tests, emulator, installation or device rendering checks were run. Verify real page sampling behind alerts and anchored menus, inset button contrast and enabled/disabled labels, light text, large-text sizing, touch accuracy, menu ordering, credits transitions and outside/Back dismissal on the existing populated installation. Never clear app data or uninstall it to test.

## Narrower account popup / Refetch removal

The compact modern account/avatar popup now has its own **178.5dp maximum width** (210 × 0.85), down from the media-menu width of 212.5dp. Only horizontal sizing changes: row height, vertical padding, font/icon sizes, glass preset, inset highlight clearance, anchor placement and actions remain unchanged. Other media menus and noncompact account screens retain their existing widths. Long translations and large fonts may still wrap for accessibility.

Removed the Refetch entry from Android song/queue menus, shared/Android lyrics menus, and desktop Home song/lyrics menus. Metadata/lyrics fetching implementations, callbacks and automatic loading remain intact, as does the explicit Refetch button within the lyrics provider-results dialog; that is not a menu entry. Sources/search and other menu actions are unchanged. No resource translations are deleted.

Static Kotlin syntax, duplicate import/named-argument and resource-reference checks plus `git diff --check` only; no builds/tests. Device checks: account popup width and unchanged row proportions; Home/library/player/queue song menus and lyrics menus without Refetch; sources/provider selection still usable; profile anchoring, narrow screens and larger fonts.
