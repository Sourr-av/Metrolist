@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.metrolist.shared.ui.apple

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.playback.SleepTimerDefaults
import com.metrolist.shared.playback.SleepTimerState
import com.metrolist.shared.playback.sleepTimerDurationMs
import com.metrolist.shared.playback.sleepTimerFieldValue
import com.metrolist.shared.settings.SleepTimerGlassElement
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.formatSleepTimerRemaining
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

private val TimerOrange = Color(0xFFFF9F0A)

/** Modern touch presentation only; the existing controller still owns all timer behavior. */
@Composable
internal fun AppleSleepTimerContent(
    state: SleepTimerState,
    onDismiss: () -> Unit,
    onStart: (Long, Boolean, Boolean) -> Unit,
    onStopAfterCurrentSong: (Boolean) -> Unit,
    onCancelTimer: () -> Unit,
    allowEndOfSong: Boolean,
) {
    val saved = remember { Settings.shared.sleepTimerDefaults }
    var duration by rememberSaveable { mutableIntStateOf(saved.durationMinutes.coerceIn(1, 1439)) }
    var hours by rememberSaveable { mutableStateOf((duration / 60).toString().padStart(2, '0')) }
    var minutes by rememberSaveable { mutableStateOf((duration % 60).toString().padStart(2, '0')) }
    var fadeOut by rememberSaveable { mutableStateOf(saved.fadeOut) }
    var finishSong by rememberSaveable { mutableStateOf(saved.finishCurrentSong) }
    var advanced by rememberSaveable { mutableStateOf(false) }
    val rulerValues = remember { (1..1439).toList() }
    val ruler = rememberLazyListState(initialFirstVisibleItemIndex = duration - 1)
    val rulerDragged by ruler.interactionSource.collectIsDraggedAsState()
    val scope = rememberCoroutineScope()
    val haptics = rememberMetrolistHaptics()
    val focus = LocalFocusManager.current
    val validDuration = sleepTimerDurationMs(hours, minutes)
    val minuteDisplay = validDuration?.let { "${it / 60_000}:00" } ?: "--:--"
    fun choose(value: Int) {
        duration = value.coerceIn(1, 1439)
        hours = (duration / 60).toString().padStart(2, '0')
        minutes = (duration % 60).toString().padStart(2, '0')
    }
    fun scrollTo(value: Int) {
        focus.clearFocus()
        val target = value.coerceIn(1, 1439)
        choose(target)
        scope.launch { ruler.scrollToItem(target - 1) }
    }
    LaunchedEffect(ruler, state.isActive, haptics) {
        var scrolling = false
        var lastTick = duration
        var userScrolling = false
        if (!state.isActive) snapshotFlow {
            val layout = ruler.layoutInfo
            val centre = (layout.viewportStartOffset + layout.viewportEndOffset) / 2f
            // Content padding is part of the viewport; select the tick under the fixed pointer.
            Triple(layout.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2f - centre) }?.index,
                ruler.isScrollInProgress, rulerDragged)
        }.distinctUntilChanged().collect { (index, moving, dragging) ->
            // Include the final snapped layout, not just the drag/fling frames.
            if (dragging) userScrolling = true
            if (moving) scrolling = true
            if (index != null && scrolling) {
                val minute = index + 1
                if (userScrolling && minute != lastTick) haptics.perform(HapticEvent.TIMER_TICK)
                lastTick = minute
                choose(minute)
            } else if (index != null) lastTick = index + 1
            if (!moving && !dragging) { scrolling = false; userScrolling = false }
        }
    }
    AppleModalTheme(enabled = true) {
        AppleModalSurface(Modifier.fillMaxWidth().heightIn(max = 620.dp),
            glassTuning = rememberSleepTimerGlassTuning(SleepTimerGlassElement.Panel)) {
            Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.sleep_timer), style = AppleOverlayTypography.Title,
                        color = Color.White, modifier = Modifier.weight(1f).padding(start = 4.dp))
                    TimerGlassAction(SleepTimerGlassElement.Close, stringResource(Res.string.close), onDismiss, Modifier.width(40.dp)) {
                        Icon(AppleIcons.Close, null, Modifier.size(16.dp), tint = Color.White)
                    }
                }
                if (state.isActive) {
                    Text(if (state.stopAfterCurrentSong) stringResource(Res.string.sleep_timer_end_current_song)
                        else formatSleepTimerRemaining(state.remainingMs),
                        color = TimerOrange, fontSize = if (state.stopAfterCurrentSong) 22.sp else 52.sp,
                        fontWeight = FontWeight.Light, lineHeight = 58.sp,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), textAlign = TextAlign.Center)
                    if (state.finishCurrentSong) TimerDetail(stringResource(Res.string.sleep_timer_finish_current_song))
                    if (state.fadeOut) TimerDetail(stringResource(Res.string.sleep_timer_fade_out_enabled))
                    TimerGlassAction(SleepTimerGlassElement.Cancel, stringResource(Res.string.sleep_timer_cancel), {
                        onCancelTimer(); onDismiss()
                    }, Modifier.fillMaxWidth(), primary = true)
                } else {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val inset = (maxWidth / 2 - 6.dp).coerceAtLeast(0.dp)
                        val minuteLabel = stringResource(Res.string.sleep_timer_minute)
                        LazyRow(state = ruler, flingBehavior = rememberSnapFlingBehavior(ruler),
                            contentPadding = PaddingValues(horizontal = inset),
                            modifier = Modifier.fillMaxWidth().height(88.dp)
                                .clearAndSetSemantics {
                                    contentDescription = minuteLabel
                                    stateDescription = "$duration $minuteLabel"
                                    progressBarRangeInfo = ProgressBarRangeInfo(duration.toFloat(), 1f..1439f, 1437)
                                    setProgress { value ->
                                        val minute = value.roundToInt().coerceIn(1, 1439)
                                        if (minute != duration) haptics.perform(HapticEvent.TIMER_TICK)
                                        scrollTo(minute); true
                                    }
                                }
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(Brush.horizontalGradient(0f to Color.Transparent, 0.15f to Color.Black,
                                        0.85f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                                }) {
                            items(rulerValues, key = { it }) { value ->
                                Column(Modifier.width(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    // The label is deliberately wider than its tick without affecting spacing.
                                    Box(Modifier.height(28.dp).wrapContentWidth(unbounded = true), contentAlignment = Alignment.Center) {
                                        if (value % 5 == 0) Text(value.toString(), color = TimerOrange.copy(alpha = if (value <= duration) 1f else 0.4f),
                                            fontSize = 12.sp, maxLines = 1)
                                    }
                                    Canvas(Modifier.width(3.dp).height(if (value % 5 == 0) 40.dp else 32.dp)) {
                                        drawLine(TimerOrange.copy(alpha = if (value <= duration) 1f else 0.28f),
                                            Offset(size.width / 2, 0f), Offset(size.width / 2, size.height),
                                            strokeWidth = size.width, cap = StrokeCap.Round)
                                    }
                                }
                            }
                        }
                        Text("▲", color = TimerOrange, fontSize = 16.sp,
                            modifier = Modifier.align(Alignment.BottomCenter).clearAndSetSemantics {})
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TimerGlassAction(SleepTimerGlassElement.Start, stringResource(Res.string.sleep_timer_start), {
                            focus.clearFocus()
                            validDuration?.let { onStart(it, fadeOut, finishSong && allowEndOfSong); onDismiss() }
                        }, Modifier.weight(1f), primary = true, enabled = validDuration != null)
                        Text(minuteDisplay, color = TimerOrange,
                            fontSize = if (minuteDisplay.length > 5) 28.sp else 38.sp, lineHeight = 46.sp, fontWeight = FontWeight.Light,
                            maxLines = 1, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15 to SleepTimerGlassElement.Preset15, 30 to SleepTimerGlassElement.Preset30,
                            45 to SleepTimerGlassElement.Preset45, 60 to SleepTimerGlassElement.Preset60).forEach { (value, element) ->
                            TimerGlassAction(element, "$value ${stringResource(Res.string.sleep_timer_minute)}", { scrollTo(value) },
                                Modifier.weight(1f), selected = duration == value) {
                                Text(value.toString(), style = AppleOverlayTypography.Text, color = TimerOrange)
                            }
                        }
                    }
                    if (allowEndOfSong) TimerGlassAction(SleepTimerGlassElement.EndOfSong, stringResource(Res.string.sleep_timer_end_of_song), {
                        onStopAfterCurrentSong(fadeOut); onDismiss()
                    }, Modifier.fillMaxWidth())
                    TimerGlassAction(SleepTimerGlassElement.Advanced, stringResource(Res.string.sleep_timer_advanced_options), { advanced = !advanced },
                        Modifier.fillMaxWidth(), selected = advanced)
                    if (advanced) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TimerNumberField(hours, { value -> hours = value }, stringResource(Res.string.sleep_timer_hour), Modifier.weight(1f))
                            TimerNumberField(minutes, { value -> minutes = value }, stringResource(Res.string.sleep_timer_minute), Modifier.weight(1f))
                        }
                        TimerGlassAction(SleepTimerGlassElement.Apply, stringResource(Res.string.ok), {
                            validDuration?.let { scrollTo((it / 60_000).toInt()) }
                        }, Modifier.fillMaxWidth(), enabled = validDuration != null)
                        if (allowEndOfSong) TimerGlassAction(SleepTimerGlassElement.FinishSong, stringResource(Res.string.sleep_timer_finish_current_song),
                            { finishSong = !finishSong }, Modifier.fillMaxWidth(), selected = finishSong)
                        TimerGlassAction(SleepTimerGlassElement.FadeOut, stringResource(Res.string.sleep_timer_fade_out), { fadeOut = !fadeOut },
                            Modifier.fillMaxWidth(), selected = fadeOut)
                        TimerGlassAction(SleepTimerGlassElement.SaveDefault, stringResource(Res.string.sleep_timer_set_default), {
                            validDuration?.let { Settings.shared.sleepTimerDefaults = SleepTimerDefaults((it / 60_000).toInt(), finishSong, fadeOut) }
                        }, Modifier.fillMaxWidth(), enabled = validDuration != null)
                        TimerGlassAction(SleepTimerGlassElement.Reset, stringResource(Res.string.reset), {
                            val defaults = Settings.shared.sleepTimerDefaults
                            fadeOut = defaults.fadeOut; finishSong = defaults.finishCurrentSong
                            scrollTo(defaults.durationMinutes)
                        }, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerDetail(text: String) {
    Text(text, style = AppleOverlayTypography.Text, color = Color.White.copy(alpha = 0.65f))
}

@Composable
private fun TimerNumberField(value: String, change: (String) -> Unit, label: String, modifier: Modifier) {
    val focus = LocalFocusManager.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TimerDetail(label)
        BasicTextField(value, { if (sleepTimerFieldValue(it) != null) change(it) },
            Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.08f), CircleShape)
                .padding(12.dp).semantics { contentDescription = label },
            textStyle = AppleOverlayTypography.Title.copy(color = TimerOrange, textAlign = TextAlign.Center),
            singleLine = true, cursorBrush = SolidColor(TimerOrange),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
    }
}

/** Independent recessed glass layers sampling the same passive page as the panel. */
@Composable
private fun TimerGlassAction(element: SleepTimerGlassElement, label: String, click: () -> Unit, modifier: Modifier = Modifier,
    primary: Boolean = false, enabled: Boolean = true, selected: Boolean = false,
    content: (@Composable () -> Unit)? = null) {
    val tuning = rememberSleepTimerGlassTuning(element)
    AppleGlassSurface(modifier.heightIn(min = 40.dp), shape = RoundedCornerShape(tuning.corner.coerceIn(0f, 60f).dp),
        crossWindow = true, glassTuning = tuning,
        material = if (primary) AppleGlassMaterial.PrimaryInsetAction else AppleGlassMaterial.InsetAction) {
        Box(Modifier.fillMaxWidth().heightIn(min = 40.dp)
            .background(if (selected) TimerOrange.copy(alpha = 0.16f) else Color.Transparent)
            .semantics { this.selected = selected; if (content != null) contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = click).padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center) {
            if (content != null) content() else Text(label, style = AppleOverlayTypography.Text,
                color = (if (primary) TimerOrange else Color.White).copy(alpha = if (enabled) 1f else 0.35f),
                textAlign = TextAlign.Center)
        }
    }
}
