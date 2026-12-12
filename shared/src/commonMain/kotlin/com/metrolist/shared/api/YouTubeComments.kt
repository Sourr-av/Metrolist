package com.metrolist.shared.api

import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.models.YouTubeClient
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
    val repliesLabel: String? = null,
    val repliesContinuation: String? = null,
    val previewReplies: List<SongComment> = emptyList(),
)

internal data class SongCommentsPage(
    val comments: List<SongComment> = emptyList(),
    val continuation: String? = null,
    val countLabel: String? = null,
    val unavailable: Boolean = false,
)

internal class YouTubeComments(private val innerTube: InnerTube) {
    suspend fun load(videoId: String, continuation: String?, replies: Boolean = false): SongCommentsPage =
        withContext(responseDecodeDispatcher) {
            withTimeout(20_000) {
                if (!Regex("[A-Za-z0-9_-]{11}").matches(videoId)) return@withTimeout SongCommentsPage(unavailable = true)
                require(!replies || continuation != null) { "Missing replies cursor" }
                val tube = innerTube.createIsolatedSession(true)
                suspend fun next(token: String? = null): JsonObject =
                    tube.next(YouTubeClient.WEB_REMIX, videoId = videoId.takeIf { token == null }, continuation = token)
                        .also { check(it.status.isSuccess()) { "Music comments request failed" } }
                        .bodyLimited<JsonObject>(PLAYER_NEXT_RESPONSE_LIMIT)
                try {
                    if (continuation != null) return@withTimeout YouTubeCommentsParser.page(next(continuation), replies)
                    // Music's Comments tab owns this cursor. Never use WEB or resolve another upload.
                    val token = YouTubeCommentsParser.initialContinuation(next())
                        ?: return@withTimeout SongCommentsPage(unavailable = true)
                    val first = YouTubeCommentsParser.page(next(token))
                    val nextToken = first.continuation
                    if (first.comments.isEmpty() && !first.unavailable && nextToken != null && nextToken != token) {
                        val second = YouTubeCommentsParser.page(next(nextToken))
                        second.copy(countLabel = second.countLabel ?: first.countLabel,
                            continuation = second.continuation?.takeUnless { it == token || it == nextToken })
                    } else first.copy(continuation = first.continuation?.takeUnless { it == token })
                } finally {
                    tube.close()
                }
            }
        }
}

/** Music watch tabs and their comment/reply continuations, without title/locale matching. */
internal object YouTubeCommentsParser {
    private fun JsonElement?.obj(): JsonObject? = this as? JsonObject
    private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
    private fun JsonElement?.array(): List<JsonElement> = (this as? JsonArray).orEmpty()

    private fun JsonObject.token(): String? = findFirstObject("continuationCommand")?.get("token").text()

    fun initialContinuation(root: JsonObject): String? {
        val tabs = root["contents"].obj()?.get("singleColumnMusicWatchNextResultsRenderer").obj()
            ?.get("tabbedRenderer").obj()?.get("watchNextTabbedResultsRenderer").obj()?.get("tabs").array()
        return tabs.firstNotNullOfOrNull { item ->
            val tab = item.obj()?.get("tabRenderer").obj() ?: return@firstNotNullOfOrNull null
            if ((tab["unselectable"] as? JsonPrimitive)?.contentOrNull == "true") return@firstNotNullOfOrNull null
            tab["content"].obj()?.get("sectionListRenderer").obj()?.get("continuations").array()
                .firstNotNullOfOrNull { it.obj()?.get("reloadContinuationData").obj()?.get("continuation").text() }
        }
    }

    fun page(root: JsonObject, replies: Boolean = false): SongCommentsPage {
        val commands = listOf("onResponseReceivedEndpoints", "onResponseReceivedActions", "onResponseReceivedCommands")
            .flatMap { root[it].array() }
            .mapNotNull { command ->
                val obj = command.obj()
                obj?.get("reloadContinuationItemsCommand").obj() ?: obj?.get("appendContinuationItemsAction").obj()
            }
        require(commands.isNotEmpty()) { "Unrecognized music comments response" }
        val nonHeaderCommands = commands.filter { it["slot"].text() != "RELOAD_CONTINUATION_SLOT_HEADER" }
        val bodyCommands = nonHeaderCommands.filter { command ->
            val contents = command["continuationItems"].array()
            contents.any {
                val item = it.obj()
                item?.containsKey("commentThreadRenderer") == true || item?.containsKey("commentsHeaderRenderer") == true ||
                    (replies && (item?.containsKey("commentViewModel") == true || item?.containsKey("commentRenderer") == true))
            } || contents.all {
                val item = it.obj()
                item?.containsKey("continuationItemRenderer") == true || item?.containsKey("messageRenderer") == true
            }
        }
        require(bodyCommands.isNotEmpty() || nonHeaderCommands.isEmpty()) {
            "Unrecognized music comments body"
        }
        val items = bodyCommands.flatMap { it["continuationItems"].array() }
        // Mutation entityKey is authoritative; older responses also carry payload.key.
        val entities = root["frameworkUpdates"].obj()?.get("entityBatchUpdate").obj()?.get("mutations").array()
            .mapNotNull { value ->
                val mutation = value.obj() ?: return@mapNotNull null
                val payload = mutation["payload"].obj()?.get("commentEntityPayload").obj() ?: return@mapNotNull null
                val key = mutation["entityKey"].text() ?: payload["key"].text() ?: return@mapNotNull null
                key to payload
            }.toMap()
        val comments = items.mapNotNull { parseItem(it.obj(), entities, allowBare = replies) }.distinctBy { it.id }
        // Only a direct body continuation can advance this page. Never recurse into replies or sorting.
        val token = items.firstNotNullOfOrNull { it.obj()?.get("continuationItemRenderer").obj()?.token() }
        val count = commands.flatMap { it["continuationItems"].array() }
            .firstNotNullOfOrNull { it.obj()?.get("commentsHeaderRenderer").obj()?.get("countText").obj().runText() }
        val expectedContent = items.any {
            val item = it.obj()
            item?.containsKey("commentThreadRenderer") == true ||
                (replies && (item?.containsKey("commentViewModel") == true || item?.containsKey("commentRenderer") == true))
        }
        require(comments.isNotEmpty() || !expectedContent) { "Unrecognized music comment content" }
        val unavailable = comments.isEmpty() && items.any { it.obj()?.containsKey("messageRenderer") == true }
        return SongCommentsPage(comments, token, count, unavailable)
    }

    private fun parseItem(item: JsonObject?, entities: Map<String, JsonObject>, allowBare: Boolean, includeReplies: Boolean = true): SongComment? {
        item ?: return null
        val thread = item["commentThreadRenderer"].obj()
        val content = thread ?: item.takeIf { allowBare } ?: return null
        val legacy = content["comment"].obj()?.get("commentRenderer").obj() ?: content["commentRenderer"].obj()
        val comment = if (legacy != null) {
            SongComment(
                id = legacy["commentId"].text() ?: return null,
                author = legacy["authorText"].obj().runText().orEmpty(),
                avatarUrl = legacy["authorThumbnail"].obj()?.get("thumbnails").array().lastOrNull().obj()?.get("url").text(),
                text = legacy["contentText"].obj().runText() ?: return null,
                publishedTime = legacy["publishedTimeText"].obj().runText(),
                likeCount = legacy["voteCount"].obj().runText(),
            )
        } else {
            val wrapper = content["commentViewModel"].obj() ?: return null
            val view = wrapper["commentViewModel"].obj() ?: wrapper
            val entity = entities[view["commentKey"].text()] ?: return null
            val properties = entity["properties"].obj() ?: return null
            val author = entity["author"].obj()
            SongComment(
                id = properties["commentId"].text() ?: view["commentId"].text() ?: return null,
                author = author?.get("displayName").text().orEmpty(),
                avatarUrl = author?.get("avatarThumbnailUrl").text()
                    ?: entity["avatar"].obj()?.get("image").obj()?.get("sources").array().lastOrNull().obj()?.get("url").text(),
                text = properties["content"].obj()?.get("content").text() ?: return null,
                publishedTime = properties["publishedTime"].text(),
                likeCount = entity["toolbar"].obj()?.get("likeCountNotliked").text(),
            )
        }
        if (!includeReplies) return comment
        val replyRenderer = thread?.get("replies").obj()?.get("commentRepliesRenderer").obj() ?: return comment
        val replyItems = replyRenderer["subThreads"].array() + replyRenderer["contents"].array()
        val replyToken = replyItems.firstNotNullOfOrNull { it.obj()?.get("continuationItemRenderer").obj()?.token() }
            ?: replyRenderer["continuations"].array().firstNotNullOfOrNull {
                it.obj()?.get("nextContinuationData").obj()?.get("continuation").text()
            }
        val label = replyRenderer["viewReplies"].obj()?.get("buttonRenderer").obj()?.get("text").obj().runText()
        // Replies form a flat thread. Ignore nested reply controls rather than recursively walking them.
        val preview = replyItems.mapNotNull { parseItem(it.obj(), entities, allowBare = true, includeReplies = false) }
            .distinctBy { it.id }
        return comment.copy(repliesLabel = label, repliesContinuation = replyToken, previewReplies = preview)
    }
}
