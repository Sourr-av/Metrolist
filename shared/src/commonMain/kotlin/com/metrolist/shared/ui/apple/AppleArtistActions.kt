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
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.metrolist.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleArtistActions(
    subscribed: Boolean, showSubscribe: Boolean, blocked: Boolean,
    play: () -> Unit, shuffle: () -> Unit, subscribe: () -> Unit,
    unblock: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                AppleIconButton(AppleIcons.Shuffle, stringResource(Res.string.shuffle), shuffle,
                    modifier = Modifier.appleGlass(CircleShape), size = 56.dp)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                AppleIconButton(AppleIcons.Play, stringResource(Res.string.play), play,
                    modifier = Modifier.background(Color.White, CircleShape), size = 56.dp, tint = Color.Black)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (showSubscribe) AppleIconButton(if (subscribed) AppleIcons.StarFilled else AppleIcons.Star,
                    stringResource(if (subscribed) Res.string.subscribed else Res.string.subscribe), subscribe,
                    modifier = Modifier.appleGlass(CircleShape), selected = subscribed, size = 56.dp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            if (blocked) Text(stringResource(Res.string.unblock), style = AppleStyleTypography.caption, color = Color.White,
                modifier = Modifier.clickable(onClick = unblock).padding(vertical = 8.dp))
            else {
                // Keep the removed action row's measured height; do not pull the shelves upward.
                Text(" ", style = AppleStyleTypography.caption, modifier = Modifier.padding(vertical = 8.dp)
                    .clearAndSetSemantics {})
            }
        }
    }
}
