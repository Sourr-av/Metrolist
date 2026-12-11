package com.metrolist.shared.ui.menu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.settings.displayName
import com.metrolist.shared.ui.components.CollectionPreviews

private val NoLinkStyle = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.None))

// Preserve the callback-last API for existing positional and trailing-lambda callers.
fun artistLinksText(
    artists: List<ArtistTiny>,
    onArtistClick: ((String) -> Unit)?,
): AnnotatedString? = artistLinksText(artists, onArtistClick, linkColor = null)

fun artistLinksText(
    artists: List<ArtistTiny>,
    onArtistClick: ((String) -> Unit)?,
    linkColor: Color?,
): AnnotatedString? =
    onArtistClick?.takeIf { artists.isNotEmpty() }?.let { click ->
        buildAnnotatedString {
            artists.forEachIndexed { index, artist ->
                if (index > 0) append(", ")
                val id = artist.id
                if (id.isNullOrBlank()) {
                    append(artist.displayName)
                } else {
                    withLink(
                        LinkAnnotation.Clickable("ARTIST", linkColor?.let { TextLinkStyles(SpanStyle(color = it, textDecoration = TextDecoration.None)) } ?: NoLinkStyle) {
                            CollectionPreviews.record(artist)
                            click(id)
                        },
                    ) { append(artist.displayName) }
                }
            }
        }
    }
