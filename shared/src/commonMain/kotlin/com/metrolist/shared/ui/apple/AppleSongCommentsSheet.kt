package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.metrolist.shared.api.SongComment
import com.metrolist.shared.api.SongCommentsPage
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.comment_replies
import com.metrolist.shared.generated.resources.comment_replies_empty
import com.metrolist.shared.generated.resources.comment_replies_failed
import com.metrolist.shared.generated.resources.comment_view_replies
import com.metrolist.shared.generated.resources.comment_more_replies
import com.metrolist.shared.generated.resources.comments_song_version
import com.metrolist.shared.generated.resources.comments_video_version
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.comments
import com.metrolist.shared.generated.resources.comments_empty
import com.metrolist.shared.generated.resources.comments_failed
import com.metrolist.shared.generated.resources.comments_unavailable
import com.metrolist.shared.generated.resources.comments_youtube
import com.metrolist.shared.generated.resources.likes
import com.metrolist.shared.generated.resources.loading
import com.metrolist.shared.generated.resources.retry
import com.metrolist.shared.generated.resources.show_less
import com.metrolist.shared.generated.resources.show_more
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.components.ModalBottomSheet
import com.metrolist.shared.ui.components.rememberModalSheetState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppleSongCommentsSheet(songId: String?, songTitle: String?, isVideoVersion: Boolean, onDismiss: () -> Unit) {
    AppleStyleTheme {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalSheetState(enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            containerColor = Color(0xFF171719), contentColor = Color.White,
            dragHandle = {
                Box(Modifier.padding(top = 10.dp, bottom = 8.dp).size(36.dp, 5.dp)
                    .clip(CircleShape).background(Color.White.copy(alpha = 0.25f)))
            },
        ) {
            // Track changes dispose both the list and its requests. No previous-song comments.
            key(songId, isVideoVersion) { SongCommentsBody(songId, songTitle, isVideoVersion, onDismiss) }
        }
    }
}

@Composable
private fun SongCommentsBody(
    songId: String?,
    songTitle: String?,
    isVideoVersion: Boolean,
    onDismiss: () -> Unit,
    thread: SongComment? = null,
    onBack: () -> Unit = {},
) {
    val repository = remember { GlobalYouTubeRepository.instance }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var selectedThread by remember { mutableStateOf<SongComment?>(null) }
    var page by remember { mutableStateOf(SongCommentsPage(continuation = thread?.repliesContinuation)) }
    var comments by remember { mutableStateOf(thread?.previewReplies.orEmpty()) }
    var countLabel by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(thread != null) }
    val consumedTokens = remember { mutableSetOf<String>() }
    suspend fun load() {
        if (busy) return
        busy = true
        failed = false
        val token = page.continuation.takeIf { initialized }
        try {
            val result = when {
                songId == null -> SongCommentsPage(unavailable = true)
                thread != null -> if (token == null) SongCommentsPage() else repository.getSongCommentReplies(songId, token)
                else -> repository.getSongComments(songId, token)
            }
            if (token != null) consumedTokens.add(token)
            page = result.copy(continuation = result.continuation?.takeUnless { it in consumedTokens })
            comments = (comments + result.comments).distinctBy { it.id }
            countLabel = result.countLabel ?: countLabel
            initialized = true
        } catch (_: TimeoutCancellationException) {
            failed = true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Tokens, comment bodies and account information never enter logs/error text.
            failed = true
        } finally {
            busy = false
        }
    }
    LaunchedEffect(songId, thread?.id) {
        if (thread == null || page.continuation != null) load()
    }
    if (thread != null) NavigationBackHandler(onBack = onBack)
    selectedThread?.let { selected ->
        key(selected.id) {
            SongCommentsBody(songId, songTitle, isVideoVersion, onDismiss, selected, onBack = { selectedThread = null })
        }
        return
    }
    Column(Modifier.fillMaxWidth().fillMaxHeight(0.86f)) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (thread != null) IconButton(onClick = onBack) { Icon(AppleIcons.ChevronBack, stringResource(Res.string.back)) }
            Column(Modifier.weight(1f)) {
                Text(stringResource(if (thread == null) Res.string.comments else Res.string.comment_replies), style = AppleStyleTypography.sectionTitle)
                Text(songTitle.orEmpty(), style = AppleStyleTypography.caption, color = AppleStyleColors.Muted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                Text(stringResource(Res.string.close), style = AppleStyleTypography.button)
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp)) {
            item(key = "source") {
                Column(Modifier.padding(bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(Res.string.comments_youtube), style = AppleStyleTypography.caption, color = AppleStyleColors.Muted)
                    Text(stringResource(if (isVideoVersion) Res.string.comments_video_version else Res.string.comments_song_version),
                        style = AppleStyleTypography.caption, color = AppleStyleColors.Muted)
                    countLabel?.let { Text(it, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted) }
                }
            }
            if (thread != null) item(key = "parent") {
                CommentRow(thread)
                HorizontalDivider(Modifier.padding(vertical = 20.dp), color = Color.White.copy(alpha = 0.1f))
            }
            items(comments, key = { it.id }) { comment ->
                CommentRow(comment, onReplies = if (thread == null &&
                    (comment.repliesContinuation != null || comment.previewReplies.isNotEmpty())) {
                    { selectedThread = comment }
                } else null)
                HorizontalDivider(Modifier.padding(start = 52.dp, top = 18.dp, bottom = 20.dp),
                    color = Color.White.copy(alpha = 0.07f))
            }
            item(key = "status") {
                Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        busy -> {
                            val loadingLabel = stringResource(Res.string.loading)
                            CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = loadingLabel },
                                color = Color.White, strokeWidth = 2.dp)
                        }
                        failed -> {
                            Text(stringResource(if (thread == null) Res.string.comments_failed else Res.string.comment_replies_failed), style = AppleStyleTypography.caption, color = AppleStyleColors.Muted)
                            CommentAction(stringResource(Res.string.retry)) { scope.launch { load() } }
                        }
                        page.continuation != null -> CommentAction(stringResource(if (thread == null) Res.string.show_more else Res.string.comment_more_replies)) { scope.launch { load() } }
                        comments.isEmpty() && initialized -> Text(
                            stringResource(when {
                                thread != null -> Res.string.comment_replies_empty
                                page.unavailable -> Res.string.comments_unavailable
                                else -> Res.string.comments_empty
                            }),
                            style = AppleStyleTypography.row, color = AppleStyleColors.Muted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentRow(comment: SongComment, onReplies: (() -> Unit)? = null) {
    var expanded by remember(comment.id) { mutableStateOf(false) }
    var canExpand by remember(comment.id) { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
            Text(comment.author.take(1), style = AppleStyleTypography.row, color = AppleStyleColors.Muted)
            AsyncImage(model = comment.avatarUrl, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
        }
        Column(Modifier.weight(1f)) {
            Text(comment.author, style = AppleStyleTypography.button, maxLines = 1, overflow = TextOverflow.Ellipsis)
            comment.publishedTime?.let {
                Text(it, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted,
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
            }
            SelectionContainer {
                Text(comment.text, style = AppleStyleTypography.row, color = Color.White.copy(alpha = 0.9f),
                    maxLines = if (expanded) Int.MAX_VALUE else 7, overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (!expanded) canExpand = it.hasVisualOverflow })
            }
            if (expanded || canExpand) CommentAction(stringResource(if (expanded) Res.string.show_less else Res.string.show_more)) {
                expanded = !expanded
            }
            comment.likeCount?.let { count ->
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppleIcons.ThumbUp, stringResource(Res.string.likes), Modifier.size(13.dp), tint = AppleStyleColors.Muted)
                    Text(count, style = AppleStyleTypography.caption, color = AppleStyleColors.Muted)
                }
            }
            if (onReplies != null) CommentAction(comment.repliesLabel ?: stringResource(Res.string.comment_view_replies), onReplies)
        }
    }
}

@Composable
private fun CommentAction(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
        Text(label, style = AppleStyleTypography.button)
    }
}
