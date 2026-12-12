package com.metrolist.shared.ui.apple

import androidx.compose.ui.graphics.vector.ImageVector
import com.metrolist.shared.ui.apple.symbols.SfSymbolVectors

/** Presentation-only translation for modern menus; unknown and branded icons pass through. */
internal fun appleMenuSymbol(icon: ImageVector): ImageVector =
    when (icon.name) {
        "Filled.Favorite", "Rounded.Favorite" -> SfSymbolVectors.HeartFill
        "Outlined.FavoriteBorder", "Filled.FavoriteBorder", "Rounded.FavoriteBorder" -> SfSymbolVectors.Heart
        "Outlined.Share" -> SfSymbolVectors.SquareAndArrowUp
        "Rounded.PlayArrow", "Outlined.PlayArrow" -> SfSymbolVectors.PlayFill
        "Filled.PlayArrow" -> SfSymbolVectors.PlayFill
        "Rounded.Shuffle" -> SfSymbolVectors.Shuffle
        "AutoMirrored.Filled.PlaylistPlay" -> SfSymbolVectors.TextLineFirstAndArrowtriangleForward
        "AutoMirrored.Outlined.QueueMusic" -> SfSymbolVectors.TextAppend
        "AutoMirrored.Outlined.PlaylistAdd" -> SfSymbolVectors.TextBadgePlus
        "Outlined.LibraryMusic" -> SfSymbolVectors.SquareStack
        "Outlined.LibraryAdd" -> SfSymbolVectors.RectangleStackBadgePlus
        "Outlined.Download" -> SfSymbolVectors.ArrowDownCircle
        "Outlined.OfflinePin" -> SfSymbolVectors.CheckmarkCircleFill
        "Outlined.Delete" -> SfSymbolVectors.Trash
        "Outlined.Edit" -> SfSymbolVectors.Pencil
        "Outlined.Info" -> SfSymbolVectors.InfoCircle
        "Outlined.Person" -> SfSymbolVectors.PersonCropCircle
        "Outlined.AccountCircle" -> SfSymbolVectors.PersonCropCircle
        "Outlined.NotificationsNone" -> SfSymbolVectors.Bell
        "Outlined.AddAlert" -> SfSymbolVectors.BellBadge
        "Outlined.Block" -> SfSymbolVectors.Nosign
        "Filled.Remove" -> SfSymbolVectors.Minus
        "Filled.PushPin" -> SfSymbolVectors.PinFill
        "Outlined.KeepOff" -> SfSymbolVectors.PinSlash
        "Filled.VisibilityOff" -> SfSymbolVectors.EyeSlash
        "Outlined.History" -> SfSymbolVectors.Clock
        "Outlined.Tune" -> SfSymbolVectors.SliderHorizontal3
        "Filled.Groups" -> SfSymbolVectors.Person2
        "Filled.ChevronLeft" -> SfSymbolVectors.ChevronLeft
        "Filled.ChevronRight" -> SfSymbolVectors.ChevronRight
        "Outlined.Headphones" -> SfSymbolVectors.Headphones
        "Outlined.SmartDisplay" -> SfSymbolVectors.Tv
        "Outlined.Radio" -> SfSymbolVectors.DotRadiowavesLeftAndRight
        "Outlined.Refresh" -> SfSymbolVectors.ArrowClockwise
        "Outlined.Close" -> SfSymbolVectors.Xmark
        "Filled.Close" -> SfSymbolVectors.Xmark
        "Rounded.MoreVert" -> SfSymbolVectors.Ellipsis
        "Outlined.MoreVert" -> SfSymbolVectors.Ellipsis
        "Filled.MoreVert" -> SfSymbolVectors.Ellipsis
        "Rounded.Repeat" -> SfSymbolVectors.Repeat
        "Outlined.Repeat" -> SfSymbolVectors.Repeat
        "Filled.Repeat" -> SfSymbolVectors.Repeat
        "Rounded.RepeatOne" -> SfSymbolVectors.Repeat1
        "Outlined.RepeatOne" -> SfSymbolVectors.Repeat1
        "Filled.RepeatOne" -> SfSymbolVectors.Repeat1
        else -> icon
    }
