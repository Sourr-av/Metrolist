package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleArtistActions(
    subscribed: Boolean, showSubscribe: Boolean, blocked: Boolean,
    play: () -> Unit, shuffle: () -> Unit, subscribe: () -> Unit, mix: () -> Unit,
    unblock: () -> Unit, refresh: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            AppleIconButton(AppleIcons.Play, stringResource(Res.string.play), play,
                modifier = Modifier.background(Color.White, CircleShape), size = 56.dp, tint = Color.Black)
            AppleIconButton(AppleIcons.Shuffle, stringResource(Res.string.shuffle), shuffle,
                modifier = Modifier.appleGlass(CircleShape), size = 56.dp)
            Spacer(Modifier.weight(1f))
            if (showSubscribe) Text(stringResource(if (subscribed) Res.string.subscribed else Res.string.subscribe),
                style = AppleStyleTypography.button, color = Color.White,
                modifier = Modifier.appleGlass(CircleShape).clickable(onClick = subscribe).padding(horizontal = 18.dp, vertical = 14.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Text(stringResource(Res.string.mix), style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary,
                modifier = Modifier.clickable(onClick = mix).padding(vertical = 8.dp))
            Text(stringResource(Res.string.refresh), style = AppleStyleTypography.caption, color = AppleStyleColors.Secondary,
                modifier = Modifier.clickable(onClick = refresh).padding(vertical = 8.dp))
            if (blocked) Text(stringResource(Res.string.unblock), style = AppleStyleTypography.caption, color = Color.White,
                modifier = Modifier.clickable(onClick = unblock).padding(vertical = 8.dp))
        }
    }
}
