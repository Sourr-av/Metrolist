package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Scale
import com.metrolist.shared.api.artwork.AnimatedArtworkService
import com.metrolist.shared.api.artwork.modernArtistProfileUrl
import com.metrolist.shared.api.artwork.modernArtistReferenceTitles
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.storage.LibraryArtistArtwork
import com.metrolist.shared.storage.ResolvedArtistArtworkStore
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.utils.configurePreparedArtwork
import com.metrolist.shared.ui.utils.toImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatform

@Composable
fun appleArtistProfilesEnabled(): Boolean = modernCollectionLayoutEnabled() && Settings.shared.enableAppleMusicArtistImages

private val portraitLoads = Semaphore(3)

/** Source-only override; never writes Apple URLs into source metadata or the database. */
@Composable
fun rememberAppleArtistProfileUrl(artist: ArtistItem): String? {
    if (!appleArtistProfilesEnabled()) return artist.thumbnail
    val context = LocalPlatformContext.current
    val country = Settings.shared.lastResolvedContentCountry.lowercase()
    val language = Settings.shared.lastResolvedContentLanguage.lowercase()
    val service = remember { KoinPlatform.getKoinOrNull()?.getOrNull<AnimatedArtworkService>() }
    return key(artist.id, artist.title, Settings.shared.lastResolvedContentCountry, Settings.shared.lastResolvedContentLanguage, service) {
        val initial = ResolvedArtistArtworkStore.peek(artist.id, artist.title, country, language)?.let(ResolvedArtistArtworkStore::portraitPath)
        val url by produceState<String?>(initial, context) {
            try {
                value = withContext(Dispatchers.IO) {
                    val saved = LibraryArtistArtwork.read(artist.id, artist.title,
                        Settings.shared.lastResolvedContentCountry.lowercase(), Settings.shared.lastResolvedContentLanguage.lowercase())
                    if (saved != null) return@withContext (saved.portrait ?: saved.photo).toString()
                    val stored = ResolvedArtistArtworkStore.read(artist.id, artist.title, country, language)
                    stored?.let(ResolvedArtistArtworkStore::portraitPath)?.let { return@withContext it }
                    val lookup = service?.fetchModernArtistProfile(artist.id, artist.title) {
                        // Only ambiguous full-name matches need real source-catalog evidence.
                        modernArtistReferenceTitles(artist.id, GlobalYouTubeRepository.instance.getArtist(artist.id).sections)
                    } ?: return@withContext null
                    val remote = modernArtistProfileUrl(lookup, artist.title) ?: return@withContext null
                    // Visible cards warm their small image immediately, not only after a tap.
                    value = remote
                    val local = withTimeoutOrNull(10_000L) {
                        portraitLoads.withPermit {
                            val request = ImageRequest.Builder(context).data(remote).size(256, 256)
                                .scale(Scale.FILL).configurePreparedArtwork().build()
                            val bitmap = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toImageBitmap()
                            if (bitmap == null) null else ResolvedArtistArtworkStore.savePortrait(artist.id, artist.title,
                                country, language, lookup.artwork?.appleArtistId ?: return@withPermit null, bitmap)
                        }
                    }
                    local ?: remote
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Keep the neutral placeholder. No source-photo flash, guessed match or raw URL logging.
            }
        }
        url
    }
}

/** Artist avatars only: matched Apple profile artwork, never editorial video/logo/album artwork. */
@Composable
fun AppleArtistProfileImage(artist: ArtistItem, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val profile = rememberAppleArtistProfileUrl(artist)
    if (appleArtistProfilesEnabled() && profile == null) Box(modifier.background(Color(0xFF181818)))
    else AsyncImage(profile, modifier, contentDescription = contentDescription, contentScale = ContentScale.Crop)
}
