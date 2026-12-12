package com.metrolist.shared.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.choose_cover_image
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.edit_playlist_cover
import com.metrolist.shared.generated.resources.playlist_cover_update_failed
import com.metrolist.shared.generated.resources.remove_custom_image
import com.metrolist.shared.ui.apple.modernCollectionLayoutEnabled
import com.metrolist.shared.ui.theme.MdSpacing
import com.metrolist.shared.ui.tv.tvFocusHighlight
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionCoverDialog(
    hasCover: Boolean,
    busy: Boolean,
    failed: Boolean,
    onChoose: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    coverUrl: String? = null,
) {
    val modern = modernCollectionLayoutEnabled()
    val rowShape = RoundedCornerShape(18.dp)
    val actionModifier = if (modern) Modifier.fillMaxWidth().clip(rowShape)
        .background(Color.White.copy(alpha = 0.08f)).border(0.5.dp, Color.White.copy(alpha = 0.14f), rowShape)
    else Modifier.tvFocusHighlight(CircleShape)
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(Res.string.edit_playlist_cover)) },
        text = {
            Column(modifier = if (modern) Modifier.verticalScroll(rememberScrollState()) else Modifier,
                verticalArrangement = Arrangement.spacedBy(if (modern) 12.dp else MdSpacing.xs)) {
                if (modern && coverUrl != null) {
                    Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
                        PlaylistCoverImage(coverUrl, Modifier.size(144.dp).clip(RoundedCornerShape(24.dp)))
                    }
                }
                TextButton(
                    onClick = onChoose,
                    enabled = !busy,
                    modifier = actionModifier,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.choose_cover_image))
                }
                if (hasCover) {
                    TextButton(
                        onClick = onRemove,
                        enabled = !busy,
                        modifier = actionModifier,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(Res.string.remove_custom_image))
                    }
                }
                if (failed) {
                    Text(
                        stringResource(Res.string.playlist_cover_update_failed),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !busy, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.close))
            }
        },
    )
}
