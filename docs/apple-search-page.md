# Modern mobile Search

## Scope and user decisions

The opt-in modern mobile Search replaces expressive/scalloped surfaces with circular icon buttons and artist photos, pill search/filter controls, rounded category tiles and rounded-square album/song art. The user chose real browse categories and a bottom search field. The legacy setting-OFF, TV and desktop layout paths remain in place. Home, Library, artist/album pages, mini-player, full player and bottom tabs are not redesigned here.

`ui/screens/SearchScreen.kt` makes an early `modernCollectionLayoutEnabled()` branch to the search-only implementation in `ui/apple/AppleSearchScreen.kt`. The legacy body and shared legacy SearchBar are otherwise unchanged. SF typography comes from AppleStyleTheme; the existing scoped neutral colour scheme keeps controls white/grey rather than red, primary-coloured or artwork-tinted. The modern search content is black, following the two dark reference states; this is not a new app-wide light/dark theme.

## Three states

- **Before typing:** large Search heading and a two-column category grid (20dp side inset, 12dp spacing, 1.75 aspect, 14dp corners). The real `FEmusic_moods_and_genres` browse endpoint supplies titles, IDs and params through the existing repository/parser. Only BrowseItems are used, deduplicated by ID + params. Real source thumbnails display where present. Navigation-button categories currently often have **no thumbnail**, so their tiles remain neutral rather than pretending to have Apple editorial photography. No generated images, Apple-exclusive category names, fabricated profile avatar or fake Library scope switch is introduced. Category loading, empty/failure retry, session-change cancellation and blocked-content filtering are supported. Grid rows are lazy; data loading is remembered at the screen level rather than tied to a tile's visibility. Categories are not persisted to the DB or a new disk cache.
- **While typing:** compact query suggestions followed by the source's recommended items; no oversized Suggestions/Recommended cards. Query rows can submit or insert a suggestion, and artist rows use the existing verified Apple profile resolver. Every edit on modern mobile opts into `onModernQueryChange`: requests begin with one nonblank letter, retain the existing 300ms debounce, cancel superseded work and verify the current query/submission before publishing. Previous-letter suggestions are cleared immediately. This is a suggestion request, not a full search per keypress. Source matches depend on the response; the UI does not synthesize recommended items.
- **After Enter:** horizontally scrollable neutral pill filters and flat, separated 52dp-artwork result rows. All source filter types remain available subject to existing hide-video/hide-podcast preferences. Unfiltered source summaries are flattened in rank order and deduplicated by type + ID; filtered pages use only their filtered results. Loading, empty, retry and continuation loading remain wired. Source ranking is retained, not recomputed by the UI.

The Apple Music/Library segmented scope control is intentionally not shown: there is no new Library-search mode in this change. The existing online catalog remains the data source. Album/song art stays square; only artist photos are circular. Existing enabled-miss neutral Apple-artist fallback and image-setting-OFF behavior are unchanged.

## Input, actions and insets

The bottom pill uses the existing query, submit, clear, voice input and focus callbacks. Android passes its existing max(IME inset, mini-player inset); the field sits above that space with 8dp breathing room and reserves its own height from the list. The mini-player and tabs keep their own existing placement. This does not claim a replica of Apple's unified player/search dock. The keyboard is no longer automatically opened on an empty modern Search screen, so the browse state is visible first. Existing initial-query/link/voice submit routing and submitted-search keyboard dismissal remain.

Music recognition is accessible through a circular button beside the field, replacing the modern screen's floating rounded-square recognition button. The microphone's voice-search/recognition preference remains wired. Close returns from submitted results or clears/dismisses active input. Existing long-press/More menus, menu anchors, swipe containers, current-song semantics, source navigation, queues and hide preferences remain available. Source category navigation carries browse params verbatim. SongMetadataState is applied for displayed song metadata. Recent history/items remain below categories, including existing removal/clear callbacks and confirmation before deletion. Existing menus retain library/save/download actions; there are no fake new actions.

## Validation and device handoff

Added source-only fixtures:

- `AppleSearchPresentationTest`: rank-preserving deduplication, distinct item kinds with identical IDs, no unfiltered-results leakage while loading a filter, and real category params/artwork preservation.
- `ModernSearchQueryStateTest`: clear previous-letter suggestions without submitting and reject responses from an obsolete query/submission.

**No Gradle build, Kotlin compilation/test execution, live source fetch or device rendering test was run.** Tree-sitter syntax, referenced-resource, modern-gating/protected-source and whitespace checks are static only and cannot catch all Compose/API/type issues.

On the Nord 4, rebuild/install and check: empty Search with keyboard closed; category loading/navigation with params and retry; typing one letter, rapid edits/backspace and immediate Enter; late-response rejection; keyboard open/close and bottom-field visibility with/without a mini-player; suggestions insert vs submit; all result filters including video/podcast, continuation and retry; playback/menu/swipe/recognition/voice actions; history removal confirmations; missing category thumbnails and Apple artist image miss; font scaling and landscape cutouts. Confirm modern OFF still uses the old search layout. Actual source/category availability and dock spacing require device verification.
