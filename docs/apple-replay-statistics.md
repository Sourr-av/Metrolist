# Replay statistics presentation

The modern statistics page uses a plain black content surface. Replay and the
selected date range lead immediately into measured listening time, plays, artist
count and album count. The values no longer sit in a duplicate Overview card at
the bottom, and they do not count up each time the screen opens. Unknown listening
duration remains “No data”, not an invented zero-minute listening total. Initial
loading does not display zero-value metrics.

Period/mode/custom-date selection, shuffle, refresh, artwork menus, artist lookup,
full rankings, sharing and annual Replay navigation retain their existing
callbacks. Rankings appear as Top artists, Top Songs and Top albums (using the
existing localized resources), in that order. Those category names also appear
in the full rankings and annual Replay shelves. Empty shelves retain their names
and an accessible no-data message. Large cards show only the first ten items in
each category; full ranking lists keep the complete collection. Annual Replay
also offers a See all sheet for each category, with no ten-item limit. Neither
playback queues nor statistics totals are truncated. Activity and listening-habits charts remain
below the ranked content and milestones.

## Liquid Glass usage

Reference reviewed: Apple Human Interface Guidelines, Materials:
https://developer.apple.com/design/human-interface-guidelines/materials

Apple places Liquid Glass in the functional layer, recommends using it sparingly,
and explicitly advises against glass in the content layer. Regular material is
preferred where legibility matters; clear is for controls above rich media.

Replay therefore uses the existing Compose Liquid implementation only for the
floating Back, Replay and Share toolbar controls. Statistics, artwork and charts
remain content, not glass tiles. This is an Android/Compose adaptation, not native
Apple Liquid Glass. The toolbar keeps a dark contrast backing; unsupported render
paths keep the existing opaque fallback. It does not promise automatic support
for Apple's OS-specific transparency/contrast preferences.

The page owns an independent backdrop scene. The scrolling list records an
opaque black background inside its source layer. Toolbar glass is a sibling of
that layer and cannot capture itself or sample glass from the global dock. Share
moves from the bottom floating button into the toolbar. No motion blur, new
shader dependency or artificial colored backdrop is added. The old radial hero
and annual playlist-tile gradient are removed; the dark fade over ranked artwork
is retained solely for text contrast.

## Song and album still artwork

Replay cards and modern full-ranking rows display the original YouTube artwork
while Apple catalog lookup and image decoding run. A successfully decoded Apple
image replaces it; a lookup miss, ambiguity, offline error or image failure leaves
the source art visible. This is still artwork only, independent of animated-cover
preferences. Artist portraits keep their existing resolver and preference.

Queries carry title, credited artist and (when available for songs) album from
source metadata, not the translated play-count subtitle. The lookup uses the
configured content country, requires full artist/name matches, preserves edition
words and rejects ambiguous releases rather than guessing. The shared service
bounds concurrency to three, deduplicates requests, limits response size and
request time, and keeps a bounded success/miss cache. URLs must pass the existing
HTTPS artwork-host validation. No source thumbnails, playback IDs or database
records are overwritten. Lookups are initiated only for composed/visible items.

## Validation

Static Kotlin syntax, duplicate named arguments/imports, resource references and
whitespace checks only. No Gradle/build/device tests were run. On the existing
populated installation, verify toolbar sampling while artwork scrolls beneath it,
light-cover contrast, large text, period/custom-date selection, refresh/error/empty
states, sharing, annual navigation, detail Back behavior and the dock overlap. Also
check top-ten shelves versus full lists and Apple artwork with a slow/offline
connection. Live Apple requests could not be checked in the sandbox's restricted
network; matching and decoded-image handoff remain device-unverified.

## Replay naming and time units

Statistics and annual recap entry points use the existing localized Replay title,
including the modern toolbar and legacy recap title. Base English year labels and
Home prompts also say Replay. Listening-time totals and ranking subtitles use
total whole minutes rather than hours and remaining minutes, including exported
statistics and recap summaries. The modern hero labels its numeric total Minutes.
Unknown time still shows the existing no-data label.

## YouTube badges are not imported

The current milestone medallions are local report thresholds. They are not the
account's earned YouTube Music monthly top-listener badges. No account-badge
endpoint or authenticated response schema has been verified in this fork, and
there is no import of previously earned badges. This request remains incomplete.
Do not infer percentile ranks or award dates from local listening history.
