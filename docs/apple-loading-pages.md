# Page loading

`LoadingScreen` draws a black page with a centered 52dp glass circle and a 32dp white loading indicator. `RefreshIndicator` uses the same `GlassLoadingIndicator` for its refreshing state. The loading page clears the inherited backdrop source so it cannot sample stale content from the previous route. The existing localized loading announcement remains.

Home and collection loading wrappers now delegate to this component instead of rendering silhouette layouts. Search, browse, podcast and artist-information initial loading use it too. Modern artist expanded lists and Replay use a full loading page before initial content is ready. Modern artist artwork preparation and its failure/disabled paths are described in [the artist page notes](apple-artist-page.md#coordinated-initial-loading-and-album-controls).

Pagination, image-only placeholders, lyrics and playback buffering remain local to their content rather than replacing an already-loaded page. No app data, downloads, account state, settings or version codes are changed.

Validation is static only: Kotlin parsing, duplicate imports and named arguments, resource references, callback/caller inspection and `git diff --check`. No Gradle build, tests, installation or device/rendering checks were run. Device follow-up should cover cold and cached navigation, slow/offline artist media, disabled artist images, Back while loading, refresh with retained content, album pause/resume and long card names.
