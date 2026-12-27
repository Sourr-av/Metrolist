package com.metrolist.shared.ui.apple

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.shared.api.artwork.ModernArtistLogoResult
import com.metrolist.shared.api.artwork.ModernArtistPhotoLookup
import com.metrolist.shared.api.artwork.ModernArtistMinimumTrackMatches
import com.metrolist.shared.api.artwork.modernArtistReferenceTitles
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.model.*
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.storage.LibraryArtistArtwork
import com.metrolist.shared.ui.components.LoadingScreen
import com.metrolist.shared.utils.Logger
import com.metrolist.shared.utils.monthlyAudienceText
import org.jetbrains.compose.resources.stringResource

/** Optional header assets are committed together, independently of the usable browse page. */
private data class ArtistVisualGroup(
    val media: AppleArtistMedia?,
    val backdrop: ImageBitmap?,
    val wordmark: ImageBitmap?,
    val description: String?,
)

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
    onShareClick: (() -> Unit)?,
    onPlayAllClick: () -> Unit,
    onShuffleClick: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    headerWindowInsets: WindowInsets = WindowInsets.statusBars,
    isSubscribed: Boolean = false,
    showSubscribe: Boolean = false,
    onSubscribeClick: () -> Unit = {},
    onUnblockClick: () -> Unit = {},
    description: String? = artist.description,
    onAboutClick: (() -> Unit)? = null,
    modernArtistLogoLoader: suspend (Long, String, String) -> ModernArtistLogoResult = { _, _, _ -> ModernArtistLogoResult() },
    modernArtistPhotoLoader: suspend (String, List<String>, Boolean) -> ModernArtistPhotoLookup = { _, _, _ -> ModernArtistPhotoLookup() },
    modernArtistVideoAllowed: Boolean = false,
    modernArtistVideoLayer: (@Composable (String, Modifier, () -> Unit, (Boolean) -> Unit) -> Unit)? = null,
    onAppBarVisibleChange: (Boolean) -> Unit = {},
    isMetadataLoading: Boolean = false,
    artworkDiagnosticsEnabled: Boolean = false,
) {
    if (isLoading && (isPlaceholder || sections.isEmpty())) {
        LoadingScreen(modifier)
        return
    }
    val page = remember(sections, sectionBrowseIds) { ArtistPageResult(sections, sectionBrowseIds) }
    val references = remember(artist.id, artist.title, sections) { modernArtistReferenceTitles(artist.id, sections) }
    var artworkRetry by remember(artist.id) { mutableStateOf(0) }
    var artworkReferences by remember(artist.id, artist.title, artworkRetry,
        Settings.shared.lastResolvedContentCountry, Settings.shared.lastResolvedContentLanguage,
        Settings.shared.enableAppleMusicArtistImages, modernArtistVideoAllowed, Settings.shared.appleMusicArtistVideoResolution) {
        mutableStateOf(references)
    }
    val media = if (!isPlaceholder) key(artist.id, artist.title, artworkReferences, artworkRetry, Settings.shared.enableAppleMusicArtistImages,
        modernArtistVideoAllowed, Settings.shared.appleMusicArtistVideoResolution,
        Settings.shared.lastResolvedContentCountry, Settings.shared.lastResolvedContentLanguage) {
        rememberAppleArtistPhoto(artist.id, artist.title, Settings.shared.enableAppleMusicArtistImages,
            artworkReferences, modernArtistVideoAllowed, modernArtistPhotoLoader)
    } else null
    LaunchedEffect(references, media?.appleArtistId, media?.isLoading) {
        // Later pagination/metadata must not tear down a verified artist's video.
        // Unresolved artists can still retry when genuinely new evidence arrives.
        if (media?.appleArtistId == null && references != artworkReferences &&
            (media?.isLoading == false ||
                (artworkReferences.size < ModernArtistMinimumTrackMatches && references.size >= ModernArtistMinimumTrackMatches))) {
            artworkReferences = references
        }
    }
    val wordmark = key(artist.id, artworkRetry) {
        rememberArtistWordmark(artist.title, media?.appleArtistId, media?.storefront, modernArtistLogoLoader, media?.savedImages)
    }
    var retentionStatus by remember(artist.id) { mutableStateOf("not_checked") }
    val retentionCountry = Settings.shared.lastResolvedContentCountry.lowercase()
    val retentionLanguage = Settings.shared.lastResolvedContentLanguage.lowercase()
    val artistImagesEnabled = Settings.shared.enableAppleMusicArtistImages
    LaunchedEffect(artist.id, artist.title, isSubscribed, media, wordmark, retentionCountry, retentionLanguage, artistImagesEnabled, artworkDiagnosticsEnabled) {
        val photo = media?.bitmap
        val appleId = media?.appleArtistId
        val storefront = media?.storefront
        if (artworkDiagnosticsEnabled) {
            retentionStatus = when {
                !artistImagesEnabled -> "disabled"
                !isSubscribed -> "not_starred"
                media?.savedImages != null -> if (media.savedImages.wordmark != null) "photo_and_lettering" else "photo_only"
                media?.isLoading != false || wordmark.isLoading -> "waiting_for_assets"
                else -> "no_photo"
            }
        }
        if (isSubscribed && artistImagesEnabled && media?.isLoading == false && !wordmark.isLoading &&
            photo != null && appleId != null && storefront != null) {
            val write = LibraryArtistArtwork.retain(artist.id, artist.title, retentionCountry, retentionLanguage,
                appleId, storefront, photo, wordmark.bitmap)
            if (artworkDiagnosticsEnabled) {
                retentionStatus = "writing"
                val writeResult = write.await()
                val retained = LibraryArtistArtwork.read(artist.id, artist.title, retentionCountry, retentionLanguage)
                retentionStatus = when {
                    retained == null -> writeResult.name.lowercase()
                    retained.wordmark != null -> "photo_and_lettering"
                    else -> "photo_only"
                }
            }
        }
    }
    // Phase one is the single browse response: name/listeners/actions/sections, without
    // waiting for optional Apple media or Last.fm. Keep its biography geometry stable.
    val initialDescription = remember(artist.id) { description }
    val reserveBiography = remember(artist.id) { isMetadataLoading || !description.isNullOrBlank() }
    var visualGroup by remember(artist.id) { mutableStateOf<ArtistVisualGroup?>(null) }
    // A decoded still never waits for optional biography, lettering or video.
    val optionalReady = !isPlaceholder && media?.isLoading != true
    LaunchedEffect(optionalReady, media, wordmark, description) {
        if (optionalReady) {
            // Late lettering/biography updates keep the existing still and video mounted.
            visualGroup = ArtistVisualGroup(media, media?.backdrop, wordmark.bitmap, description)
        }
    }
    val visualProgress by animateFloatAsState(if (visualGroup != null) 1f else 0f,
        animationSpec = tween(320), label = "artist_optional_group")
    val visibleMedia = visualGroup?.media
    val backdrop = visualGroup?.backdrop
    val visibleDescription = visualGroup?.description ?: initialDescription
    var videoFailed by remember(visibleMedia?.videoUrl) { mutableStateOf(false) }
    val videoUrl = visibleMedia?.videoUrl?.takeIf { modernArtistVideoAllowed && modernArtistVideoLayer != null && !videoFailed }
    var videoState by remember(artist.id, visibleMedia?.videoUrl) {
        mutableStateOf(if (videoUrl == null) "none" else "waiting_for_frame")
    }
    val monthlyMillions = remember(artist.monthlyListeners) { artistMonthlyListenersInMillions(artist.monthlyListeners) }
    val monthlyListeners = if (monthlyMillions != null)
        stringResource(Res.string.modern_artist_monthly_listeners_millions, monthlyMillions)
    else monthlyAudienceText(artist.monthlyListeners, stringResource(Res.string.modern_artist_monthly_listeners))
    val heroGone by remember(listState) { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    LaunchedEffect(heroGone) { onAppBarVisibleChange(heroGone) }
    AppleButtonGlassScope {
        BoxWithConstraints(modifier.fillMaxSize().background(Color.Black)) {
            val baseHeroHeight = maxWidth
            val density = LocalDensity.current
            val bioMeasurer = rememberTextMeasurer()
            // Use the real collapsed text layout, including width/font scaling, not a
            // character limit. Short bios have no Show More action, leaving room below.
            val shortBiography = !visibleDescription.isNullOrBlank() && !bioMeasurer.measure(
                text = AnnotatedString(visibleDescription.orEmpty()), style = AppleStyleTypography.caption,
                maxLines = 3, overflow = TextOverflow.Ellipsis,
                constraints = Constraints(maxWidth = with(density) { (maxWidth - 48.dp).roundToPx().coerceAtLeast(1) }),
            ).hasVisualOverflow
            val animatedHeaderDrop by animateDpAsState(if (shortBiography) 24.dp else 0.dp,
                animationSpec = tween(320), label = "artist_short_bio_spacing")
            // Never borrow the action space from a long/expandable biography.
            val headerDrop = if (shortBiography) animatedHeaderDrop else 0.dp
            val baseHeroPx = with(density) { baseHeroHeight.toPx() }
            val stretch = rememberArtistHeroStretch(listState, baseHeroPx)
            val heroScrollPx = {
                if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat()
                else baseHeroPx + with(density) { (ArtistHeroContentExtension + headerDrop).toPx() }
            }
            AppleArtistBackdrop(backdrop, heroHeightPx = { baseHeroPx + stretch.extraPx }, heroScrollPx = heroScrollPx,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = visualProgress }.appleButtonGlassSource())
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize().nestedScroll(stretch.connection),
                overscrollEffect = null,
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding())) {
                item(key = "modern_artist_hero") {
                    val blurProgress = artistHeroScrollBlurProgress(heroScrollPx(), baseHeroPx)
                    Box(Modifier.fillMaxWidth().height(baseHeroHeight + ArtistHeroContentExtension + headerDrop + with(density) { stretch.extraPx.toDp() }).clipToBounds()) {
                        if (visibleMedia?.bitmap != null || videoUrl != null) {
                            AppleArtistHeroArtwork(visibleMedia?.bitmap, Modifier.appleButtonGlassSource().fillMaxWidth()
                                .height(baseHeroHeight + with(density) { stretch.extraPx.toDp() })
                                .artistHeroEdgeFade().graphicsLayer {
                                    scaleX = stretch.zoom; scaleY = stretch.zoom
                                    alpha = visualProgress * (if (backdrop != null) 1f - blurProgress else 1f)
                                }.then(if (blurProgress > 0f) Modifier.splitBackdropBlur(ArtistHeroScrollBlurRadiusPx * blurProgress) else Modifier),
                                videoLayer = if (videoUrl != null) { { videoModifier ->
                                    modernArtistVideoLayer?.invoke(videoUrl, videoModifier, {
                                        videoFailed = true
                                        videoState = "failed"
                                        Logger.d("ModernArtwork", "artistVideo artistId=${artist.id} state=error fallback=photo_or_neutral")
                                    }, { ready ->
                                        if (!videoFailed) videoState = if (ready) "first_frame" else "waiting_for_frame"
                                        if (ready) Logger.d("ModernArtwork", "artistVideo artistId=${artist.id} state=first_frame")
                                    })
                                } } else null)
                        }
                        // The edge mask reveals the continuous backdrop, rather than a black lower band.
                        // Both controls belong to the scrolling hero, not a viewport-pinned toolbar.
                        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth()
                            .windowInsetsPadding(headerWindowInsets).padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            if (onBackClick != null) AppleRoundButton(AppleIcons.ChevronBack,
                                stringResource(Res.string.back), onBackClick)
                            else Spacer(Modifier.size(40.dp))
                            if (onShareClick != null) AppleRoundButton(AppleIcons.Share,
                                stringResource(Res.string.share_artist), onShareClick)
                        }
                        AppleArtistName(artist.title, visualGroup?.wordmark, logoProgress = visualProgress,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 24.dp))
                        // Name/listeners sit lower independently of the top-aligned artwork frame.
                        monthlyListeners?.let { listeners ->
                            Text(listeners, style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary,
                                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp).appleButtonGlassSource())
                        }
                    }
                }
                if (artworkDiagnosticsEnabled) item(key = "artist_artwork_diagnostics") {
                    ArtistArtworkDiagnostics(media, wordmark, isSubscribed, retentionStatus, videoState) { artworkRetry++ }
                }
                if (reserveBiography || !visibleDescription.isNullOrBlank()) item(key = "modern_artist_bio") {
                    // Reserve the existing three-line + expansion-control slot, without
                    // fake text or a new shimmer. Late metadata can't push the song shelves.
                    Box(Modifier.graphicsLayer {
                        alpha = if (initialDescription.isNullOrBlank()) visualProgress else 1f
                    }) { AppleArtistBio(artist.id, visibleDescription.orEmpty(), reclaimedHeaderSpace = headerDrop) }
                }
                if (isLoading || errorMessage != null) item(key = "modern_artist_status") {
                    Column(Modifier.padding(20.dp)) {
                        Text(if (isLoading) stringResource(Res.string.loading) else errorMessage.orEmpty(),
                            color = Color.White, style = AppleStyleTypography.row, modifier = Modifier.appleButtonGlassSource())
                        Text(stringResource(Res.string.retry), color = Color.White, style = AppleStyleTypography.button,
                            modifier = Modifier.clickable(onClick = onRefresh).padding(vertical = 12.dp).appleButtonGlassSource())
                    }
                }
                item(key = "modern_artist_actions") {
                    AppleArtistActions(isSubscribed, showSubscribe, artist.isBlocked, onPlayAllClick, onShuffleClick,
                        onSubscribeClick, onUnblockClick)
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
                        onOpen = { onAlbumArtworkClick?.invoke(latest, token) ?: onItemClick("latest_release", latest) },
                        menu = { onItemLongClick(latest) }, save = onSaveArtistRelease?.let { { it(latest) } },
                        play = onPlayItem?.let { { it(latest) } })
                }
                sections.filter { (title, items) -> title != "latest_release" && items.isNotEmpty() && items.all { it is AlbumItem } }
                    .forEach { (title, items) -> item(key = "modern_artist_albums:$title") {
                        val target = sectionBrowseIds[title]
                        val browse: (() -> Unit)? = if (target?.first != null && onSectionClick != null)
                            { { onSectionClick(requireNotNull(target.first), target.second, title) } } else null
                        AppleArtistAlbums(title, items.filterIsInstance<AlbumItem>(), browse, artist.id,
                            onOpen = { album, token -> onAlbumArtworkClick?.invoke(album, token) ?: onItemClick(title, album) },
                            menu = onItemLongClick,
                            continuation = if (title in loadableSections && sectionContinuation != null) { { sectionContinuation(title) } } else null)
                    } }

                sections.filter { (title, items) -> title != "header" && items.isNotEmpty() && items.all { it is ArtistItem } }
                    .forEach { (title, items) -> item(key = "modern_artist_related:$title") {
                        val target = sectionBrowseIds[title]
                        val browse: (() -> Unit)? = if (target?.first != null && onSectionClick != null)
                            { { onSectionClick(requireNotNull(target.first), target.second, title) } } else null
                        AppleArtistRelated(title, items.filterIsInstance<ArtistItem>(), browse,
                            onOpen = { onItemClick(title, it) }, menu = onItemLongClick,
                            continuation = if (title in loadableSections && sectionContinuation != null) { { sectionContinuation(title) } } else null)
                    } }

                sections.filter { (title, items) -> title != "header" && title != topKey && title != "latest_release" &&
                    items.isNotEmpty() && !items.all { it is AlbumItem } && !items.all { it is ArtistItem } }
                    .forEach { (title, items) -> item(key = "modern_artist_extra:$title") {
                        val videoShelf = title in page.videoSections || items.isVideoShelf()
                        val sectionOpen = if (videoShelf) onVideoSectionClick else onSectionClick
                        val target = sectionBrowseIds[title]
                        val browse: (() -> Unit)? = if (target?.first != null && sectionOpen != null)
                            { { sectionOpen(requireNotNull(target.first), target.second, title) } } else null
                        AppleArtistOtherShelf(title, items, browse, artist.id, onItemsVisible,
                            onOpen = { if (videoShelf || (it is SongItem && it.isVideoSong)) onVideoItemClick(title, it) else onItemClick(title, it) },
                            openAlbum = onAlbumArtworkClick, menu = onItemLongClick, songContainer = songContainer,
                            continuation = if (title in loadableSections && sectionContinuation != null) { { sectionContinuation(title) } } else null)
                    } }
                item(key = "modern_artist_about") { AppleArtistAbout(artist, null, onAboutClick) }

            }
        }
    }
}
