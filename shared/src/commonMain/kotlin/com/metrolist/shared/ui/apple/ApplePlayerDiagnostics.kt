package com.metrolist.shared.ui.apple

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import com.metrolist.shared.utils.Logger

internal val LocalModernPlayerLayoutLog = staticCompositionLocalOf<ModernPlayerLayoutLog?> { null }

/** Window dimensions/insets are observed rather than guessed from device model or aspect ratio. */
@Composable
internal fun rememberModernPlayerLayoutLog(): ModernPlayerLayoutLog {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current.containerSize
    val navigation = WindowInsets.navigationBars
    val navBottom = navigation.getBottom(density)
    val navLeft = navigation.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr)
    val navRight = navigation.getRight(density, androidx.compose.ui.unit.LayoutDirection.Ltr)
    val statusTop = WindowInsets.statusBars.getTop(density)
    val log = remember(window, density.density, density.fontScale, navBottom, navLeft, navRight, statusTop) {
        ModernPlayerLayoutLog(density.density, window.height, navBottom)
    }
    LaunchedEffect(log) {
        Logger.d("ModernLayout", "state=Split screenWidthDp=${window.width / density.density} " +
            "screenHeightDp=${window.height / density.density} density=${density.density} fontScale=${density.fontScale} " +
            "statusBarTopDp=${statusTop / density.density} navigationBarBottomDp=${navBottom / density.density} " +
            "navigationBarLeftDp=${navLeft / density.density} navigationBarRightDp=${navRight / density.density} " +
            "navigationMode=unavailable(common_WindowInsets_does_not_expose_gesture_vs_3button)")
        Logger.d("ModernLayout", "bottomOffsetsDp(relativeToNavigationSafeBottom): " +
            "utilityCenter=${ApplePlayerMetrics.UtilityCenter.value} volumeCenter=${ApplePlayerMetrics.VolumeCenter.value} " +
            "transportCenter=${ApplePlayerMetrics.TransportCenter.value} seekCenter=${ApplePlayerMetrics.SeekCenter.value} " +
            "timeLineBoxCenter=244 titleCenter=${ApplePlayerMetrics.TitleCenter.value} artistCenter=305(at_fontScale_1); " +
            "bottomPadding=${ApplePlayerMetrics.BottomPadding.value} " +
            "titleToProgress=${ApplePlayerMetrics.TitleToProgress.value} progressToTransport=${ApplePlayerMetrics.ProgressToTransport.value} " +
            "transportToVolume=${ApplePlayerMetrics.TransportToVolume.value} volumeToUtility=${ApplePlayerMetrics.VolumeToActions.value} " +
            "navigationInsetsApplied=WindowInsets.navigationBars")
    }
    return log
}

internal class ModernPlayerLayoutLog(
    private val density: Float,
    private val windowHeightPx: Int,
    private val navBottomPx: Int,
) {
    private val previous = mutableMapOf<String, Rect>()

    fun measured(role: String, coordinates: LayoutCoordinates) {
        val size = coordinates.size
        val position = coordinates.positionInWindow()
        val bounds = Rect(position.x, position.y, position.x + size.width, position.y + size.height)
        if (previous[role] == bounds) return
        previous[role] = bounds
        val centerY = bounds.center.y
        Logger.d("ModernLayout", "$role widthDp=${size.width / density} heightDp=${size.height / density} " +
            "leftPx=${bounds.left} rightPx=${bounds.right} topPx=${bounds.top} bottomPx=${bounds.bottom} " +
            "centerFromWindowBottomDp=${(windowHeightPx - centerY) / density} " +
            "centerFromNavigationSafeBottomDp=${(windowHeightPx - navBottomPx - centerY) / density}")
    }
}

/** Optional presentation hook; no callback or modifier is installed in legacy player branches. */
@Composable
internal fun modernPlayerMeasuredRow(role: String): Modifier {
    val log = LocalModernPlayerLayoutLog.current ?: return Modifier
    return Modifier.onGloballyPositioned { log.measured(role, it) }
}
