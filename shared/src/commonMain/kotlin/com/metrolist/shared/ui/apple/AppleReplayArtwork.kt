package com.metrolist.shared.ui.apple

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.compose.rememberConstraintsSizeResolver
import coil3.request.ImageRequest
import com.metrolist.shared.api.artwork.AnimatedArtworkService
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.screens.StatisticsItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform

/** Keep YouTube visible until the matched Apple still has actually decoded successfully. */
@Composable
internal fun AppleReplayArtwork(item: StatisticsItem, modifier: Modifier) {
    if (item.artistProfile != null) {
        AppleArtistProfileImage(item.artistProfile, modifier)
        return
    }
    val query = item.artworkQuery
    if (query == null) {
        AsyncImage(item.thumbnailUrl, modifier, contentScale = ContentScale.Crop)
        return
    }
    val context = LocalPlatformContext.current
    val country = Settings.shared.lastResolvedContentCountry
    val service = remember { KoinPlatform.getKoinOrNull()?.getOrNull<AnimatedArtworkService>() }
    key(query, item.thumbnailUrl, country, service, context) {
        val url by produceState<String?>(null) {
            try {
                value = withContext(Dispatchers.IO) { service?.fetchCatalogArtwork(query, country) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Offline, missing, ambiguous and failed lookups all retain the source image.
            }
        }
        val sizeResolver = rememberConstraintsSizeResolver()
        val request = remember(url, context, sizeResolver) {
            ImageRequest.Builder(context).data(url).size(sizeResolver).build()
        }
        val painter = rememberAsyncImagePainter(request, contentScale = ContentScale.Crop)
        val imageState by painter.state.collectAsState()
        if (imageState is AsyncImagePainter.State.Success) {
            Image(painter, null, modifier.then(sizeResolver), contentScale = ContentScale.Crop)
        } else {
            AsyncImage(item.thumbnailUrl, modifier.then(sizeResolver), contentScale = ContentScale.Crop)
        }
    }
}
