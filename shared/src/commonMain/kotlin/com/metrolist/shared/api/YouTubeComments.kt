package com.metrolist.shared.api

import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.models.YouTubeClient
import com.metrolist.shared.api.YouTubeResponseParser.findAllObjects
import com.metrolist.shared.api.YouTubeResponseParser.findFirstObject
import com.metrolist.shared.api.YouTubeResponseParser.runText
import io.ktor.http.isSuccess
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal data class SongComment(
    val id: String,
    val author: String,
    val avatarUrl: String?,
    val text: String,
    val publishedTime: String?,
    val likeCount: String?,
)

internal data class SongCommentsPage(
    val comments: List<SongComment> = emptyList(),
    val continuation: String? = null,
    val countLabel: String? = null,
    val unavailable: Boolean = false,
)

internal class YouTubeComments(private val innerTube: InnerTube) {
    suspend fun load(videoId: String, continuation: String?): SongCommentsPage = withContext(responseDecodeDispatcher) {
        withTimeout(20_000) {
            if (!Regex("[A-Za-z0-9_-]{11}").matches(videoId)) return@withTimeout SongCommentsPage(unavailable = true)
            // Isolate WEB requests from playback's client/session configuration. Never resolve a
            // different music-video counterpart: comments belong to this exact playing upload.
            val tube = innerTube.createIsolatedSession(true)
            suspend fun next(token: String? = null): JsonObject =
                tube.next(YouTubeClient.WEB, videoId = videoId.takeIf { token == null }, continuation = token)
                    .also { check(it.status.isSuccess()) { "Comments request failed" } }
                    .bodyLimited<JsonObject>(PLAYER_NEXT_RESPONSE_LIMIT)
            try {
                if (continuation != null) return@withTimeout YouTubeCommentsParser.page(next(continuation))
                val watch = next()
                val token = YouTubeCommentsParser.initialContinuation(watch)
                    ?: return@withTimeout SongCommentsPage(unavailable = true)
                val first = YouTubeCommentsParser.page(next(token))
                val nextToken = first.continuation
                if (first.comments.isEmpty() && !first.unavailable && nextToken != null && nextToken != token) {
                    val second = YouTubeCommentsParser.page(next(nextToken))
                    second.copy(countLabel = second.countLabel ?: first.countLabel)
                } else first
            } finally {
                tube.close()
            }
        }
    }
}

/** WEB's legacy renderers and current entity-backed comment view models. */
internal object YouTubeCommentsParser {
    private fun JsonElement?.obj(): JsonObject? = this as? JsonObject
    private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
    private fun JsonObject.token(): String? = findFirstObject("continuationCommand")?.get("token").text()

    fun initialContinuation(root: JsonObject): String? {
        val section = root.findAllObjects("itemSectionRenderer").firstOrNull {
            it["sectionIdentifier"].text() == "comment-item-section" || it["targetId"].text() == "comments-section"
        }
        val sectionItems = section?.get("contents") as? JsonArray
        val direct = sectionItems?.firstNotNullOfOrNull { it.obj()?.get("continuationItemRenderer").obj()?.token() }
        if (direct != null) return direct
        // Some WEB layouts expose comments through an engagement panel instead.
        val panel = root.findAllObjects("engagementPanelSectionListRenderer").firstOrNull {
            it["targetId"].text() == "engagement-panel-comments-section"
        }
        return panel?.findAllObjects("itemSectionRenderer")?.firstNotNullOfOrNull { panelSection ->
            (panelSection["contents"] as? JsonArray)?.firstNotNullOfOrNull {
                it.obj()?.get("continuationItemRenderer").obj()?.token()
            }
        }
    }

    fun page(root: JsonObject): SongCommentsPage {
        // Only inspect page-level continuation items. A recursive continuation search would
        // accidentally follow a thread's replies (or the watch page's recommendations).
        val actions = listOf("onResponseReceivedEndpoints", "onResponseReceivedActions", "onResponseReceivedCommands")
            .flatMap { (root[it] as? JsonArray).orEmpty() }
            .mapNotNull { command ->
                val obj = command.obj()
                obj?.get("reloadContinuationItemsCommand").obj() ?: obj?.get("appendContinuationItemsAction").obj()
            }
        val items = actions.flatMap { (it["continuationItems"] as? JsonArray).orEmpty() }
        require(actions.isNotEmpty()) { "Unrecognized comments response" }
        val entities = root.findAllObjects("commentEntityPayload").associateBy { it["key"].text() }
        var unavailable = false
        val comments = items.mapNotNull { item ->
            val obj = item.obj() ?: return@mapNotNull null
            if (obj["messageRenderer"] != null) unavailable = true
            val thread = obj["commentThreadRenderer"].obj() ?: return@mapNotNull null
            val legacy = thread["comment"].obj()?.get("commentRenderer").obj()
            if (legacy != null) {
                val id = legacy["commentId"].text() ?: return@mapNotNull null
                val text = legacy["contentText"].obj().runText() ?: return@mapNotNull null
                return@mapNotNull SongComment(
                    id, legacy["authorText"].obj().runText().orEmpty(),
                    ((legacy["authorThumbnail"].obj()?.get("thumbnails") as? JsonArray)?.lastOrNull()).obj()?.get("url").text(),
                    text, legacy["publishedTimeText"].obj().runText(), legacy["voteCount"].obj().runText(),
                )
            }
            val view = thread.findFirstObject("commentViewModel")?.let { it["commentViewModel"].obj() ?: it }
                ?: return@mapNotNull null
            val entity = entities[view["commentKey"].text()] ?: return@mapNotNull null
            val properties = entity["properties"].obj() ?: return@mapNotNull null
            val author = entity["author"].obj()
            SongComment(
                properties["commentId"].text() ?: view["commentId"].text() ?: return@mapNotNull null,
                author?.get("displayName").text().orEmpty(), author?.get("avatarThumbnailUrl").text()
                    ?: ((entity["avatar"].obj()?.get("image").obj()?.get("sources") as? JsonArray)?.lastOrNull()).obj()?.get("url").text(),
                properties["content"].obj()?.get("content").text() ?: return@mapNotNull null,
                properties["publishedTime"].text(), entity["toolbar"].obj()?.get("likeCountNotliked").text(),
            )
        }.distinctBy { it.id }
        val token = items.firstNotNullOfOrNull { it.obj()?.get("continuationItemRenderer").obj()?.token() }
        val count = root.findFirstObject("commentsHeaderRenderer")?.get("countText").obj().runText()
        // Do not label an upstream schema change as an empty comments section.
        require(comments.isNotEmpty() || items.none { it.obj()?.containsKey("commentThreadRenderer") == true }) {
            "Unrecognized comment content"
        }
        return SongCommentsPage(comments, token, count, unavailable && comments.isEmpty())
    }
}
