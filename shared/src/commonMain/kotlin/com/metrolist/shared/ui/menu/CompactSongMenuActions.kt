package com.metrolist.shared.ui.menu

import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.icons.MetrolistIcons

/** Only the modern compact song presentation is reduced; other menu hosts retain their actions. */
internal fun compactSongContextActions(actions: List<PlayerMenuAction>): List<PlayerMenuAction> {
    val omitted = setOf(
        MetrolistIcons.Rounded.PlayArrow,
        MetrolistIcons.Filled.PlayArrow,
        MetrolistIcons.AutoMirrored.Outlined.PlaylistAdd,
        MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
        MetrolistIcons.Filled.PushPin,
        MetrolistIcons.Outlined.KeepOff,
        MetrolistIcons.Outlined.Edit,
        MetrolistIcons.Outlined.Info,
    )
    return actions.filterNot { it.icon in omitted }
}
