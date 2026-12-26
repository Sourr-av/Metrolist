package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.metrolist.shared.api.artwork.AnimatedArtworkService
import com.metrolist.shared.api.artwork.modernArtistProfileUrl
import com.metrolist.shared.api.artwork.modernArtistReferenceTitles
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.storage.LibraryArtistArtwork
import com.metrolist.shared.ui.components.images.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform

@Composable
fun appleArtistProfilesEnabled(): Boolean = modernCollectionLayoutEnabled() && Settings.shared.enableAppleMusicArtistImages

/** Source-only override; never writes Apple URLs into source metadata or the database. */
@Composable
fun rememberAppleArtistProfileUrl(artist: ArtistItem): String? {
    if (!appleArtistProfilesEnabled()) return artist.thumbnail
    val service = remember { KoinPlatform.getKoinOrNull()?.getOrNull<AnimatedArtworkService>() }
    return key(artist.id, artist.title, Settings.shared.lastResolvedContentCountry, Settings.shared.lastResolvedContentLanguage, service) {
        val url by produceState<String?>(null) {
            try {
                value = withContext(Dispatchers.IO) {
                    val saved = LibraryArtistArtwork.read(artist.id, artist.title,
                        Settings.shared.lastResolvedContentCountry.lowercase(), Settings.shared.lastResolvedContentLanguage.lowercase())
                    if (saved != null) return@withContext saved.photo.toString()
                    val lookup = service?.fetchModernArtistProfile(artist.id, artist.title) {
                        // Only ambiguous full-name matches need real source-catalog evidence.
                        modernArtistReferenceTitles(artist.id, GlobalYouTubeRepository.instance.getArtist(artist.id).sections)
                    } ?: return@withContext null
                    modernArtistProfileUrl(lookup, artist.title)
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
