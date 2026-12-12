package com.metrolist.shared.ui.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppleArtistActions(
    subscribed: Boolean, showSubscribe: Boolean, blocked: Boolean,
    play: () -> Unit, shuffle: () -> Unit, subscribe: () -> Unit,
    unblock: () -> Unit,
) {
    val playInteractions = remember { MutableInteractionSource() }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Match AppleCollectionActions: 40dp side buttons, 132x40dp pill, 12dp gaps.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically) {
            AppleRoundButton(AppleIcons.Shuffle, stringResource(Res.string.shuffle), shuffle)
            Row(Modifier.width(132.dp).height(40.dp).applePressResponse(playInteractions).background(AppleStyleColors.Text, AppleContinuousPillShape)
                .clickable(interactionSource = playInteractions, indication = null,
                    role = Role.Button, onClick = play),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(AppleIcons.Play, null, Modifier.size(16.dp), tint = Color.Black)
                Spacer(Modifier.size(6.dp))
                Text(stringResource(Res.string.play), style = AppleStyleTypography.button, color = Color.Black, maxLines = 1)
            }
            if (showSubscribe) AppleRoundButton(if (subscribed) AppleIcons.StarFilled else AppleIcons.Star,
                stringResource(if (subscribed) Res.string.subscribed else Res.string.subscribe), subscribe,
                selected = subscribed)
            else Spacer(Modifier.size(40.dp)) // Keep Play centered even when subscribing is unavailable.
        }
        if (blocked) Text(stringResource(Res.string.unblock), style = AppleStyleTypography.caption, color = Color.White,
            modifier = Modifier.align(Alignment.CenterHorizontally).clickable(onClick = unblock).padding(vertical = 8.dp))
    }
}
