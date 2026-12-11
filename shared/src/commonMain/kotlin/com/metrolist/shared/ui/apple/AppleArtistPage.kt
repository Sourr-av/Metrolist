package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.metrolist.shared.api.artwork.ModernArtistPhotoLookup
import com.metrolist.shared.api.artwork.modernArtistReferenceTitles
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.model.*
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.screens.renderArtistSections
import com.metrolist.shared.ui.navigation.navigationPopupSource
import com.metrolist.shared.utils.Logger
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleArtistPage(
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    currentSongId: String?,
    isPlaying: Boolean,
    onItemsVisible: ((List<YTItem>) -> Unit)?,
    artist: ArtistItem,
    isPlaceholder: Boolean,
    sections: Map<String, List<YTItem>>,
    sectionBrowseIds: Map<String, Pair<String?, String?>>,
    loadableSections: Set<String>,
    sectionContinuation: (@Composable (String) -> Unit)?,
    onItemClick: (String, YTItem) -> Unit,
    onVideoItemClick: (String, YTItem) -> Unit = onItemClick,
    onAlbumArtworkClick: ((AlbumItem, String) -> Unit)? = null,
    onItemLongClick: (YTItem) -> Unit,
    songContainer: @Composable (SongItem, @Composable () -> Unit) -> Unit,
    onSectionClick: ((String, String?, String) -> Unit)?,
    onVideoSectionClick: ((String, String?, String) -> Unit)? = onSectionClick,
    onPlayItem: ((YTItem) -> Unit)? = null,
    onSaveArtistRelease: ((AlbumItem) -> Unit)? = null,
    artistReleaseSaved: Boolean = false,
    artistReleaseSaving: Boolean = false,
    isSongLiked: ((String) -> Boolean)? = null,
    onLikeSong: ((SongItem) -> Unit)? = null,
    onBackClick: (() -> Unit)?,
    onMenuClick: (() -> Unit)?,
    onPlayAllClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onMixClick: () -> Unit,
    onRefreshClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    headerWindowInsets: WindowInsets = WindowInsets.statusBars,
    isSubscribed: Boolean = false,
    subscribeSuccessCount: Int = 0,
    showSubscribe: Boolean = false,
    onSubscribeClick: () -> Unit = {},
    onUnblockClick: () -> Unit = {},
    description: String? = artist.description,
    aboutImageUrl: String? = artist.banner ?: artist.thumbnail,
    onAboutClick: (() -> Unit)? = null,
    headerVideoLayer: (@Composable (Modifier) -> Unit)? = null,
    modernArtistPhotoLoader: suspend (String, List<String>, Boolean) -> ModernArtistPhotoLookup = { _, _, _ -> ModernArtistPhotoLookup() },
    modernArtistVideoAllowed: Boolean = false,
    modernArtistVideoLayer: (@Composable (String, Modifier, () -> Unit, (Boolean) -> Unit) -> Unit)? = null,
    onAppBarVisibleChange: (Boolean) -> Unit = {},
) {
    val page = remember(sections, sectionBrowseIds) { ArtistPageResult(sections, sectionBrowseIds) }
    val references = remember(artist.id, sections) { modernArtistReferenceTitles(artist.id, sections) }
    val media = if (!isPlaceholder) key(artist.id, artist.title, references, Settings.shared.enableAppleMusicArtistImages,
        modernArtistVideoAllowed, Settings.shared.appleMusicArtistVideoResolution,
        Settings.shared.lastResolvedContentCountry, Settings.shared.lastResolvedContentLanguage) {
        rememberAppleArtistPhoto(artist.id, artist.title, Settings.shared.enableAppleMusicArtistImages,
            references, modernArtistVideoAllowed, modernArtistPhotoLoader)
    } else null
    var videoFailed by remember(media?.videoUrl) { mutableStateOf(false) }
    val videoUrl = media?.videoUrl?.takeIf { modernArtistVideoAllowed && modernArtistVideoLayer != null && !videoFailed }
    val collapsed by remember(listState) { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    LaunchedEffect(collapsed) { onAppBarVisibleChange(collapsed) }
    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black)) {
        val baseHeroHeight = maxWidth
        val density = LocalDensity.current
        val stretch = rememberArtistHeroStretch(listState, with(density) { baseHeroHeight.toPx() })
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize().nestedScroll(stretch.connection),
            overscrollEffect = null,
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding())) {
            item(key = "modern_artist_hero") {
                Box(Modifier.fillMaxWidth().height(baseHeroHeight + with(density) { stretch.extraPx.toDp() }).clipToBounds()) {
                    if (media?.bitmap != null || videoUrl != null) {
                        AppleArtistPhoto(media?.bitmap, Modifier.fillMaxSize().graphicsLayer {
                            scaleX = stretch.zoom; scaleY = stretch.zoom
                        },
                            videoLayer = if (videoUrl != null) { { videoModifier ->
                                modernArtistVideoLayer?.invoke(videoUrl, videoModifier, {
                                    videoFailed = true
                                    Logger.d("ModernArtwork", "artistVideo artistId=${artist.id} state=error fallback=photo_or_neutral")
                                }, { ready -> if (ready) Logger.d("ModernArtwork", "artistVideo artistId=${artist.id} state=first_frame") })
                            } } else null)
                    } else {
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF181818), Color.Black))))
                    }
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))))
                    Text(artist.title, style = AppleStyleTypography.largeTitle, color = Color.White,
                        modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp, vertical = 24.dp))
                }
            }
            if (isLoading || errorMessage != null) item(key = "modern_artist_status") {
                Column(Modifier.padding(20.dp)) {
                    Text(if (isLoading) stringResource(Res.string.loading) else errorMessage.orEmpty(),
                        color = Color.White, style = AppleStyleTypography.row)
                    Text(stringResource(Res.string.refresh), color = Color.White, style = AppleStyleTypography.button,
                        modifier = Modifier.clickable(onClick = onRefresh).padding(vertical = 12.dp))
                }
            }
            item(key = "modern_artist_actions") {
                AppleArtistActions(isSubscribed, showSubscribe, artist.isBlocked, onPlayAllClick, onShuffleClick,
                    onSubscribeClick, onMixClick, onUnblockClick, onRefreshClick ?: onRefresh)
            }
            val topKey = page.topTracksSection
            if (topKey != null) item(key = "modern_artist_top_songs") {
                val target = sectionBrowseIds[topKey]
                val topSongsLabel = stringResource(Res.string.modern_artist_top_songs)
                val browse: (() -> Unit)? = if (target?.first != null && onSectionClick != null)
                    { { onSectionClick(requireNotNull(target.first), target.second, topSongsLabel) } } else null
                AppleArtistSongs(sections[topKey].orEmpty().filterIsInstance<SongItem>(), browse, currentSongId, isPlaying,
                    onItemsVisible, { onItemClick(topKey, it) }, onItemLongClick, songContainer, isSongLiked, onLikeSong)
                if (topKey in loadableSections) sectionContinuation?.invoke(topKey)
            }
            val latest = sections["latest_release"].orEmpty().filterIsInstance<AlbumItem>().firstOrNull()
            if (latest != null) item(key = "modern_artist_latest") {
                val token = "artist:${artist.id}:latest:${latest.id}"
                AppleArtistLatestRelease(latest, token, artistReleaseSaved, artistReleaseSaving,
                    open = { onAlbumArtworkClick?.invoke(latest, token) ?: onItemClick("latest_release", latest) },
                    menu = { onItemLongClick(latest) }, save = onSaveArtistRelease?.let { { it(latest) } },
                    play = onPlayItem?.let { { it(latest) } })
            }
            sections.filter { (title, items) -> title != "latest_release" && items.isNotEmpty() && items.all { it is AlbumItem } }
                .forEach { (title, items) -> item(key = "modern_artist_albums:$title") {
                    val target = sectionBrowseIds[title]
                    val browse: (() -> Unit)? = if (target?.first != null && onSectionClick != null)
                        { { onSectionClick(requireNotNull(target.first), target.second, title) } } else null
                    AppleArtistAlbums(title, items.filterIsInstance<AlbumItem>(), browse, artist.id,
                        open = { album, token -> onAlbumArtworkClick?.invoke(album, token) ?: onItemClick(title, album) },
                        menu = onItemLongClick,
                        continuation = if (title in loadableSections && sectionContinuation != null) { { sectionContinuation(title) } } else null)
                } }

            sections.filter { (title, items) -> title != "header" && items.isNotEmpty() && items.all { it is ArtistItem } }
                .forEach { (title, items) -> item(key = "modern_artist_related:$title") {
                    val target = sectionBrowseIds[title]
                    val browse: (() -> Unit)? = if (target?.first != null && onSectionClick != null)
                        { { onSectionClick(requireNotNull(target.first), target.second, title) } } else null
                    AppleArtistRelated(title, items.filterIsInstance<ArtistItem>(), browse,
                        open = { onItemClick(title, it) }, menu = onItemLongClick,
                        continuation = if (title in loadableSections && sectionContinuation != null) { { sectionContinuation(title) } } else null)
                } }

            // SECTION 9: about.
            renderArtistSections(
                artistId = artist.id, topTracksSection = page.topTracksSection, videoSections = page.videoSections,
                librarySection = page.librarySection, currentSongId = currentSongId, isPlaying = isPlaying,
                onItemsVisible = onItemsVisible, sections = sections.filter { (title, items) -> title != page.topTracksSection && title != "latest_release" && !items.all { it is AlbumItem } && !items.all { it is ArtistItem } }, sectionBrowseIds = sectionBrowseIds,
                loadableSections = loadableSections, sectionContinuation = sectionContinuation,
                onItemClick = onItemClick, onVideoItemClick = onVideoItemClick, onAlbumArtworkClick = onAlbumArtworkClick,
                onItemLongClick = onItemLongClick, songContainer = songContainer, onSectionClick = onSectionClick,
                onVideoSectionClick = onVideoSectionClick, onPlayItem = onPlayItem, isSongLiked = isSongLiked,
                onLikeSong = onLikeSong)
        }
        Row(Modifier.fillMaxWidth().background(if (collapsed) Color.Black else Color.Transparent)
            .windowInsetsPadding(headerWindowInsets).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (onBackClick != null) AppleRoundButton(AppleIcons.ChevronBack, stringResource(Res.string.back), onBackClick)
            else Spacer(Modifier.size(40.dp))
            Row(Modifier.appleGlass(CircleShape, AppleStyleGlass.ArtworkFill)) {
                if (showSubscribe) AppleIconButton(if (isSubscribed) AppleIcons.StarFilled else AppleIcons.Star,
                    stringResource(if (isSubscribed) Res.string.subscribed else Res.string.subscribe), onSubscribeClick,
                    selected = isSubscribed, size = 44.dp)
                if (onMenuClick != null) AppleIconButton(AppleIcons.More, stringResource(Res.string.more_options), onMenuClick,
                    modifier = Modifier.navigationPopupSource(), size = 44.dp)
            }
        }
    }
}
