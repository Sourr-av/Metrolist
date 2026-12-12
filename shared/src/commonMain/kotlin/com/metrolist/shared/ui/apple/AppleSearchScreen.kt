@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.model.*
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.playbackMarquee
import com.metrolist.shared.ui.components.currentSongSemantics
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.onSecondaryClick
import com.metrolist.shared.ui.navigation.navigationPopupSource
import com.metrolist.shared.ui.screens.SearchScreenText
import com.metrolist.shared.viewmodels.SearchViewModel.SearchUiState
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource

/** Search-only mobile layout; the legacy/TV/desktop tree remains outside this composable. */
@Composable
internal fun AppleSearchScreen(
    state: SearchUiState, text: SearchScreenText,
    onQueryChange: (String) -> Unit, onSearch: (String) -> Unit, onHome: () -> Unit,
    onItemClick: (YTItem) -> Unit, onVideoItemClick: (YTItem) -> Unit,
    onItemLongClick: (YTItem) -> Unit,
    onHistoryItemClick: (String) -> Unit, onHistoryItemInsert: (String) -> Unit,
    onClearHistory: () -> Unit, onRemoveHistoryItem: (String) -> Unit,
    onRemoveRecentItem: (YTItem) -> Unit, onClearRecentItems: () -> Unit,
    onFilterSelected: (SearchFilter?) -> Unit, onLoadMore: () -> Unit, onRetryLoadMore: () -> Unit,
    currentSongId: String?, isPlaying: Boolean,
    itemContainer: @Composable (YTItem, @Composable () -> Unit) -> Unit,
    onMicrophoneClick: (() -> Unit)?, onRecognitionClick: (() -> Unit)?, focusRequester: FocusRequester,
    showSearchBar: Boolean, contentPadding: PaddingValues, modifier: Modifier = Modifier,
) {
    val dockLayout = LocalAppleSearchDockLayout.current
    val standaloneSearchGlass = rememberAppleGlassBackdrop()
    val searchGlass = LocalAppleSearchGlassBackdrop.current ?: standaloneSearchGlass
    val density = LocalDensity.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun dismiss() { keyboard?.hide(); focus.clearFocus() }
    val openItem: (YTItem) -> Unit = { item ->
        dismiss()
        if (state.selectedFilter == SearchFilter.VIDEO) onVideoItemClick(item) else onItemClick(item)
    }
    val idle = state.query.isBlank() && !state.isQuerySubmitted
    var confirmation by remember { mutableStateOf<SearchConfirmation?>(null) }
    val listState = rememberLazyListState()
    // A new query/filter starts at the first result; incoming suggestions do not steal input focus.
    LaunchedEffect(state.query, state.isQuerySubmitted, state.selectedFilter) { listState.scrollToItem(0) }
    val filtered = state.filteredResults
    val items = remember(state.searchSummary, filtered, state.selectedFilter) {
        modernSearchResultItems(state)
    }
    val historyKeys = remember(state.searchHistory) { state.searchHistory.appleLazyItemKeys { it } }
    val recentKeys = remember(state.recentSearchItems) { state.recentSearchItems.appleLazyItemKeys { it.librarySearchKey() } }
    val resultKeys = remember(items) { items.appleLazyItemKeys { it.librarySearchKey() } }
    val queries = remember(state.searchSuggestions?.queries, state.query) {
        state.searchSuggestions?.queries.orEmpty().ifEmpty { listOf(state.query) }.take(5)
    }
    val queryKeys = remember(queries) { queries.appleLazyItemKeys { it } }
    val recommended = state.searchSuggestions?.recommendedItems.orEmpty()
    val recommendedKeys = remember(recommended) { recommended.appleLazyItemKeys { it.librarySearchKey() } }
    LaunchedEffect(state.query, state.isQuerySubmitted, state.selectedFilter, filtered?.continuation,
        state.isSearching, state.isLoadingMore, state.loadMoreFailed) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index to listState.layoutInfo.totalItemsCount }
            .distinctUntilChanged().collect { (last, total) ->
                if (state.isQuerySubmitted && state.selectedFilter != null && filtered?.continuation != null &&
                    !state.isSearching && !state.isLoadingMore && !state.loadMoreFailed &&
                    total > 0 && last != null && last >= total - 3) onLoadMore()
            }
    }
    CompositionLocalProvider(LocalAppleGlassBackdrop provides searchGlass) {
    AppleStyleTheme {
        AppleArtistNeutralTheme {
            Box(modifier.fillMaxSize().background(Color.Black)) {
                // Measure the footer before composing the list, without onSizeChanged ->
                // state -> recomposition feedback. The body still fills the viewport behind glass.
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Black,
                    contentColor = Color.White,
                    contentWindowInsets = WindowInsets(0),
                    bottomBar = {
                        Column(Modifier.fillMaxWidth()) {
                            if (state.isQuerySubmitted) AppleSearchFilters(state.selectedFilter, text, onFilterSelected)
                            if (showSearchBar) {
                                // The actual player is a sibling sheet above this footer. Reserve its space once.
                                Spacer(Modifier.height(dockLayout?.playerSpace ?: 0.dp))
                                AppleSearchField(state.query, text, onQueryChange, { dismiss(); onSearch(it) },
                                    { dismiss(); onHome() }, onMicrophoneClick, onRecognitionClick, focusRequester,
                                    Modifier.onSizeChanged { size -> dockLayout?.onSearchRowHeight?.invoke(with(density) { size.height.toDp() }) }
                                        .graphicsLayer {
                                            val progress = (dockLayout?.transitionProgress?.invoke() ?: 1f).coerceIn(0f, 1f)
                                            val reveal = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                            alpha = reveal * reveal * (3f - 2f * reveal)
                                            translationY = 16.dp.toPx() * (1f - progress)
                                            scaleX = 0.96f + 0.04f * progress
                                        }
                                        .padding(horizontal = 12.dp).padding(top = 6.dp, bottom = 8.dp))
                                Spacer(Modifier.height(dockLayout?.bottomInset ?: contentPadding.calculateBottomPadding()))
                            }
                        }
                    },
                ) { footerPadding ->
                    // Effects remain siblings of their complete, clipped viewport source.
                    Box(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize().appleGlassSource(searchGlass)
                            .clipToBounds().background(Color.Black)) {
                            if (idle) Text(text.contentText.search, style = AppleStyleTypography.largeTitle, color = Color.White,
                                modifier = Modifier.padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 12.dp))
                            LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(bottom = footerPadding.calculateBottomPadding() + 16.dp)) {
                                if (idle) {
                                    if (!Settings.shared.hideRecentSearches && state.recentSearchItems.isNotEmpty()) {
                                        item(key = "recent_heading", contentType = "heading") {
                                            AppleSearchHeading(text.contentText.recentFromSearches, text.clear, true) {
                                                confirmation = SearchConfirmation(text.contentText.clearRecentFromSearchesQuestion,
                                                    text.contentText.deleteAllRecentFromSearchesQuestion, onClearRecentItems)
                                            }
                                        }
                                        item(key = "recent_shelf", contentType = "horizontal_shelf") {
                                            LazyRow(Modifier.fillMaxWidth(),
                                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                itemsIndexed(state.recentSearchItems, key = { index, _ -> "recent:${recentKeys[index]}" },
                                                    contentType = { _, item -> item.librarySearchKey().substringBefore(':') }) { _, item ->
                                                    val description = text.contentText.removeRecentItemDescription(item.title)
                                                    AppleSearchItem(item, text, { openItem(item) }, { onItemLongClick(item) },
                                                        currentSongId == item.id, isPlaying, horizontalCard = true, trailing = {
                                                            AppleIconButton(MetrolistIcons.Default.Clear, text.contentText.removeRecentSearchItemAction,
                                                                { confirmation = SearchConfirmation(text.contentText.removeFromRecentQuestion,
                                                                    description, { onRemoveRecentItem(item) }) },
                                                                modifier = Modifier.background(Color.Black.copy(alpha = 0.65f), CircleShape),
                                                                size = 40.dp, glyphSize = 18.dp)
                                                        })
                                                }
                                            }
                                        }
                                    }
                                    if (state.searchHistory.isNotEmpty()) {
                                        item(key = "history_heading", contentType = "heading") {
                                            AppleSearchHeading(text.contentText.recentSearches, text.clear,
                                                !state.isClearingSearchHistory) {
                                                confirmation = SearchConfirmation(text.contentText.clearRecentSearchesQuestion,
                                                    text.contentText.deleteAllRecentSearchesQuestion, onClearHistory)
                                            }
                                        }
                                        itemsIndexed(state.searchHistory, key = { index, _ -> "history:${historyKeys[index]}" }, contentType = { _, _ -> "query" }) { _, query ->
                                            val description = text.contentText.removeRecentSearchDescription(query)
                                            AppleSearchQueryRow(query, { dismiss(); onHistoryItemClick(query) },
                                                { onHistoryItemInsert(query); focusRequester.requestFocus(); keyboard?.show() },
                                                text.contentText.useSuggestion, onRemove = { confirmation = SearchConfirmation(text.contentText.removeRecentSearchQuestion,
                                                    description, { onRemoveHistoryItem(query) }) }, removeLabel = text.contentText.removeRecentSearchAction)
                                        }
                                    }
                                } else if (!state.isQuerySubmitted) {
                                    itemsIndexed(queries, key = { index, _ -> "query:${queryKeys[index]}" }, contentType = { _, _ -> "query" }) { _, query ->
                                        AppleSearchQueryRow(query, { dismiss(); onHistoryItemClick(query) },
                                            { onHistoryItemInsert(query); focusRequester.requestFocus(); keyboard?.show() }, text.contentText.useSuggestion)
                                    }
                                    itemsIndexed(recommended, key = { index, _ -> "suggested:${recommendedKeys[index]}" }, contentType = { _, item -> item.librarySearchKey().substringBefore(':') }) { _, item ->
                                        AppleSearchItem(item, text, { openItem(item) }, { onItemLongClick(item) }, currentSongId == item.id, isPlaying)
                                    }
                                } else {
                                    if (state.isSearching) item(key = "loading", contentType = "loading") { AppleSearchLoading() }
                                    if (state.searchFailed) item(key = "error", contentType = "message") {
                                        AppleSearchMessage(stringResource(Res.string.search_online_failed), stringResource(Res.string.retry)) {
                                            onFilterSelected(state.selectedFilter)
                                        }
                                    }
                                    if (!state.isSearching && !state.searchFailed && state.hasSearched && items.isEmpty()) item(key = "empty", contentType = "message") {
                                        AppleSearchMessage(stringResource(Res.string.search_no_results))
                                    }
                                    itemsIndexed(items, key = { index, _ -> "result:${resultKeys[index]}" }, contentType = { _, item -> item.librarySearchKey().substringBefore(':') }) { _, item ->
                                        itemContainer(item) {
                                            AppleSearchItem(item, text, { openItem(item) }, { onItemLongClick(item) }, currentSongId == item.id, isPlaying)
                                        }
                                    }
                                    if (state.isLoadingMore) item(key = "loading_more", contentType = "loading") { AppleSearchLoading() }
                                    if (state.loadMoreFailed) item(key = "retry_more", contentType = "message") {
                                        AppleSearchMessage(stringResource(Res.string.search_load_more_failed), stringResource(Res.string.retry), onRetryLoadMore)
                                    }
                                }
                            }
                        }
                        if (showSearchBar) AppleSearchBottomBackdrop(searchGlass,
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                .height(footerPadding.calculateBottomPadding() + 48.dp))
                    }
                }
            }
            confirmation?.let { pending ->
                AlertDialog(onDismissRequest = { confirmation = null }, containerColor = Color(0xFF202020),
                    title = { Text(pending.title, style = AppleOverlayTypography.Title, color = Color.White) },
                    text = { Text(pending.description, style = AppleOverlayTypography.Text, color = AppleStyleColors.Secondary) },
                    confirmButton = {
                        Text(text.contentText.delete, style = AppleOverlayTypography.Text, color = Color.White,
                            modifier = Modifier.clip(CircleShape).clickable { confirmation = null; pending.action() }.padding(12.dp))
                    }, dismissButton = {
                        Text(text.contentText.cancel, style = AppleOverlayTypography.Text, color = Color.White,
                            modifier = Modifier.clip(CircleShape).clickable { confirmation = null }.padding(12.dp))
                    })
            }
        }
    }
    }
}

private data class SearchConfirmation(val title: String, val description: String, val action: () -> Unit)

/** Pure presentation mapping: retain source ranking and remove duplicates across summary shelves. */
internal fun modernSearchResultItems(state: SearchUiState): List<YTItem> =
    (if (state.selectedFilter != null) state.filteredResults?.items.orEmpty()
    else state.searchSummary?.summaries.orEmpty().flatMap { it.items })
        .distinctBy { it::class.simpleName to it.id }

@Composable
private fun AppleSearchField(query: String, text: SearchScreenText, change: (String) -> Unit,
    search: (String) -> Unit, home: () -> Unit, microphone: (() -> Unit)?, recognition: (() -> Unit)?, focusRequester: FocusRequester,
    modifier: Modifier) {
    val fieldInteractions = remember { MutableInteractionSource() }
    val dockHeight = modernNavigationDockHeight(LocalDensity.current)
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        AppleSearchCircle(AppleChromeIcons.Home, stringResource(Res.string.home), home)
        AppleGlassSurface(Modifier.weight(1f).height(dockHeight).applePressResponse(fieldInteractions)) {
          Row(Modifier.fillMaxWidth().height(dockHeight).align(Alignment.Center)
              .padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(AppleChromeIcons.Search, null, Modifier.size(AppleDockIconSize), tint = AppleStyleColors.Secondary)
            BasicTextField(value = query, onValueChange = change, interactionSource = fieldInteractions,
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp).focusRequester(focusRequester),
                textStyle = AppleStyleTypography.row.copy(color = Color.White), singleLine = true,
                cursorBrush = SolidColor(Color.White), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { if (query.isNotBlank()) search(query) }),
                decorationBox = { inner ->
                    // One centered slot for both hint and editable text. No asymmetric
                    // baseline/vertical padding between these two render paths.
                    Box(Modifier.height(dockHeight).padding(vertical = 10.dp), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text(text.searchPlaceholder, style = AppleStyleTypography.row,
                            color = AppleStyleColors.Secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        inner()
                    }
                })
            if (query.isNotEmpty()) AppleIconButton(MetrolistIcons.Default.Clear, text.clear, { change("") }, size = 44.dp, glyphSize = AppleDockIconSize)
        }
        }
        AppleSearchCircle(AppleChromeIcons.Voice, text.microphoneContentDescription,
            microphone ?: {}, enabled = microphone != null, onLongClick = recognition,
            longClickLabel = stringResource(Res.string.recognize_music))
    }
}

@Composable
private fun AppleSearchCircle(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String,
    click: () -> Unit, enabled: Boolean = true, onLongClick: (() -> Unit)? = null, longClickLabel: String? = null) {
    val interactions = remember { MutableInteractionSource() }
    AppleGlassSurface(Modifier.size(modernNavigationDockHeight(LocalDensity.current)).applePressResponse(interactions, enabled)
        .combinedClickable(interactionSource = interactions, indication = null, enabled = enabled, role = Role.Button, onClick = click,
            onLongClick = onLongClick, onLongClickLabel = longClickLabel), shape = CircleShape) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(icon, label, Modifier.size(AppleDockIconSize), tint = Color.White.copy(alpha = if (enabled) 1f else 0.38f))
        }
    }
}

@Composable
private fun AppleSearchFilters(selected: SearchFilter?, text: SearchScreenText, select: (SearchFilter?) -> Unit) {
    val filters = SearchFilter.entries.toList().filterAvailableSearchFilters(Settings.shared.hideVideoSongs, Settings.shared.hidePodcasts)
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(listOf<SearchFilter?>(null) + filters, key = { _, filter -> filter?.name ?: "top" }, contentType = { _, _ -> "filter" }) { _, filter ->
            val label = when (filter) {
                null -> stringResource(Res.string.top_results)
                SearchFilter.SONG -> text.contentText.filterSongs
                SearchFilter.ALBUM -> text.contentText.filterAlbums
                SearchFilter.ARTIST -> text.contentText.filterArtists
                SearchFilter.FEATURED_PLAYLIST -> text.contentText.filterFeaturedPlaylists
                SearchFilter.COMMUNITY_PLAYLIST -> text.contentText.filterCommunityPlaylists
                SearchFilter.VIDEO -> text.contentText.filterVideos
                SearchFilter.PODCAST -> text.contentText.filterPodcasts
                SearchFilter.EPISODE -> text.contentText.filterEpisodes
                SearchFilter.PROFILE -> text.contentText.filterProfiles
            }
            val interactions = remember { MutableInteractionSource() }
            AppleGlassSurface(Modifier.applePressResponse(interactions)
                .clickable(interactionSource = interactions, indication = null, role = Role.Tab) { select(filter) },
                shape = AppleContinuousPillShape) {
                Text(label, style = AppleStyleTypography.button, color = Color.White,
                    modifier = Modifier.clip(AppleContinuousPillShape).background(if (selected == filter) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                        .semantics { this.selected = selected == filter }
                        .padding(horizontal = 14.dp, vertical = 10.dp))
            }
        }
    }
}

@Composable
private fun AppleSearchQueryRow(query: String, search: () -> Unit, insert: () -> Unit, insertLabel: String,
    onRemove: (() -> Unit)? = null, removeLabel: String = "") {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = search).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(AppleChromeIcons.Search, null, Modifier.size(22.dp), tint = Color.White)
            Text(query, style = AppleStyleTypography.row, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 12.dp))
            AppleIconButton(AppleIcons.Plus, insertLabel, insert, size = 40.dp, glyphSize = 18.dp)
            if (onRemove != null) AppleIconButton(MetrolistIcons.Default.Clear, removeLabel, onRemove, size = 40.dp, glyphSize = 16.dp)
        }
        Box(Modifier.padding(start = 34.dp).fillMaxWidth().height(0.5.dp).background(AppleStyleColors.Divider))
    }
}

@Composable
private fun AppleSearchItem(sourceItem: YTItem, text: SearchScreenText, click: () -> Unit, menu: () -> Unit,
    current: Boolean, playing: Boolean, horizontalCard: Boolean = false,
    trailing: (@Composable () -> Unit)? = null) {
    val item = if (sourceItem is SongItem) com.metrolist.shared.state.SongMetadataState.apply(sourceItem) else sourceItem
    val enabled = !item.isUnavailable
    val subtitle = when (item) {
        is ArtistItem -> text.contentText.artist
        is SongItem -> listOf(text.contentText.track, item.artists.joinToString(", ") { it.name }).filter { it.isNotBlank() }.joinToString(" · ")
        is AlbumItem -> listOf(text.contentText.album, item.artists.joinToString(", ") { it.name }).filter { it.isNotBlank() }.joinToString(" · ")
        is PlaylistItem -> listOfNotNull(text.contentText.playlist, item.author).joinToString(" · ")
        is PodcastItem -> listOfNotNull(text.contentText.podcast, item.author).joinToString(" · ")
        is EpisodeItem -> listOfNotNull(text.contentText.episode, item.author?.name).joinToString(" · ")
        is BrowseItem -> item.subtitle.orEmpty()
        else -> ""
    }
    if (horizontalCard) {
        Column(Modifier.width(144.dp).alpha(if (enabled) 1f else 0.38f)) {
            // Removal is a sibling of the open/menu target, so it cannot open the media card.
            Box {
                Column(Modifier.fillMaxWidth().navigationPopupSource(RoundedCornerShape(6.dp))
                    .currentSongSemantics(current, current && playing)
                    .combinedClickable(onClick = { if (enabled) click() }, onLongClick = menu)
                    .onSecondaryClick(menu)) {
                    val art = Modifier.size(144.dp)
                        .clip(if (item is ArtistItem) CircleShape else RoundedCornerShape(6.dp))
                        .background(Color(0xFF202020))
                    if (item is ArtistItem) AppleArtistProfileImage(item, art) else AsyncImage(item.thumbnail, art)
                    Text(item.title, style = AppleStyleTypography.row, color = Color.White,
                        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp).fillMaxWidth().clipToBounds().playbackMarquee())
                    Row(Modifier.fillMaxWidth().padding(top = 3.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(subtitle, style = AppleStyleTypography.caption,
                            color = AppleStyleColors.Secondary, maxLines = 1, softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false).clipToBounds().playbackMarquee())
                        if ((item is SongItem && item.isExplicit) || (item is AlbumItem && item.isExplicit))
                            Text(stringResource(Res.string.modern_explicit_badge), style = AppleStyleTypography.caption,
                                color = AppleStyleColors.Secondary, maxLines = 1)
                    }
                }
                if (trailing != null) Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) { trailing() }
            }
        }
        return
    }
    Column(Modifier.padding(horizontal = 16.dp).alpha(if (enabled) 1f else 0.38f)) {
        Row(Modifier.fillMaxWidth().navigationPopupSource().currentSongSemantics(current, current && playing)
            .combinedClickable(onClick = { if (enabled) click() }, onLongClick = menu).onSecondaryClick(menu)
            .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val art = Modifier.size(52.dp).clip(if (item is ArtistItem) CircleShape else RoundedCornerShape(5.dp)).background(Color(0xFF202020))
            if (item is ArtistItem) AppleArtistProfileImage(item, art) else AsyncImage(item.thumbnail, art)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(item.title, style = AppleStyleTypography.row, color = Color.White, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if ((item is SongItem && item.isExplicit) || (item is AlbumItem && item.isExplicit))
                        Text(stringResource(Res.string.modern_explicit_badge), style = AppleStyleTypography.caption,
                            color = AppleStyleColors.Secondary, maxLines = 1)
                }
                if (subtitle.isNotBlank()) Text(subtitle, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (trailing != null) trailing()
            else if (item is SongItem || item is EpisodeItem) AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options), menu,
                modifier = Modifier.navigationPopupSource(), size = 40.dp, glyphSize = 20.dp)
            else Icon(MetrolistIcons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(16.dp), tint = AppleStyleColors.Secondary)
        }
        Box(Modifier.padding(start = 64.dp).fillMaxWidth().height(0.5.dp).background(AppleStyleColors.Divider))
    }
}

@Composable
private fun AppleSearchHeading(title: String, action: String, enabled: Boolean, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 24.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = AppleStyleTypography.title, color = Color.White, modifier = Modifier.weight(1f))
        Text(action, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary,
            modifier = Modifier.clip(CircleShape).clickable(enabled = enabled, onClick = click).padding(12.dp))
    }
}

@Composable
private fun AppleSearchLoading() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
    }
}

@Composable
private fun AppleSearchMessage(message: String, action: String? = null, click: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary)
        if (action != null) Text(action, style = AppleStyleTypography.button, color = Color.White,
            modifier = Modifier.clip(CircleShape).clickable(onClick = click).padding(12.dp))
    }
}
