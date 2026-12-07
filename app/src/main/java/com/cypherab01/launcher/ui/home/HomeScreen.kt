package com.cypherab01.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cypherab01.launcher.LauncherViewModel
import com.cypherab01.launcher.Overlay
import com.cypherab01.launcher.data.AppEntry
import com.cypherab01.launcher.data.CalendarEvent
import com.cypherab01.launcher.data.CalendarState
import com.cypherab01.launcher.data.HomeWidget
import com.cypherab01.launcher.data.SlotRow
import com.cypherab01.launcher.data.WeatherState
import com.cypherab01.launcher.system.MediaInfo
import com.cypherab01.launcher.ui.SlotView
import com.cypherab01.launcher.ui.apps.AlphabetRail
import com.cypherab01.launcher.ui.apps.AppList
import com.cypherab01.launcher.ui.slotSize
import com.cypherab01.launcher.ui.theme.LocalLaminarColors
import com.cypherab01.launcher.ui.theme.Radii
import com.cypherab01.launcher.ui.theme.glass
import com.cypherab01.launcher.ui.theme.glassInset
import com.cypherab01.launcher.ui.weatherIcon
import com.cypherab01.launcher.util.Format
import com.cypherab01.launcher.util.NepaliDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * The single home page: widgets on top, essential rows at the bottom, and an A–Z rail on
 * the right that opens the full app list in place (Niagara style).
 */
@Composable
fun HomeScreen(
    vm: LauncherViewModel,
    resumeTick: Int,
    onEditSlot: (SlotRow, Int) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onRequestCalendar: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenUsageAccess: () -> Unit,
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val appsByKey by vm.appsByKey.collectAsStateWithLifecycle()
    val appIndex by vm.appIndex.collectAsStateWithLifecycle()
    val states by vm.actionStates.collectAsStateWithLifecycle()
    val usage by vm.usage.collectAsStateWithLifecycle()
    val calendar by vm.calendar.collectAsStateWithLifecycle()
    val weather by vm.weather.collectAsStateWithLifecycle()
    val media by vm.media.collectAsStateWithLifecycle()
    val overlay by vm.overlay.collectAsStateWithLifecycle()
    val now = rememberMinuteClock(resumeTick)

    val density = LocalDensity.current
    val threshold = with(density) { 56.dp.toPx() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var middle by remember { mutableStateOf(Rect.Zero) }

    // Fade the home widgets out completely while any layer is open, so translucent layers
    // never stack on top of other translucent content (the "opacity overlap").
    val homeVisible = overlay == Overlay.NONE && settings.onboarded
    val homeAlpha by animateFloatAsState(if (homeVisible) 1f else 0f, tween(180), label = "homeAlpha")

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = homeAlpha }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { vm.lockScreen() },
                        onLongPress = { vm.openSettings() },
                    )
                }
                .pointerInput(Unit) {
                    var total = 0f
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            when {
                                total < -threshold -> vm.openSearch()
                                total > threshold -> vm.expandNotifications()
                            }
                        },
                        onVerticalDrag = { change, delta ->
                            total += delta
                            change.consume()
                        },
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            if (settings.shows(HomeWidget.HEADER)) {
                Header(now, weather, onDateClick = vm::openCalendar, onWeatherClick = {
                    if (weather is WeatherState.NoPermission) onRequestLocation() else vm.refreshWeather(force = true)
                })
                Spacer(Modifier.height(14.dp))
            }
            if (settings.shows(HomeWidget.INFO_STRIP)) {
                InfoStrip(
                    clockLabel = settings.clockLabel,
                    clockTime = Format.clock(now, runCatching { ZoneId.of(settings.clockZoneId) }.getOrDefault(ZoneId.systemDefault())),
                    longestBreak = usage?.longestBreakMs?.let(Format::duration),
                    screenTime = usage?.screenTimeMs?.let(Format::duration),
                    onUsageClick = { if (usage == null || !openWellbeing(vm)) onOpenUsageAccess() },
                )
                Spacer(Modifier.height(12.dp))
            }
            if (settings.shows(HomeWidget.TODAY)) {
                TodayCard(calendar, now, onRequestCalendar, vm::openEvent)
                Spacer(Modifier.height(12.dp))
            }
            val playing = media
            if (settings.shows(HomeWidget.MEDIA) && playing != null) {
                MediaCard(playing, onOpen = vm.mediaRepo::openPlayer, onPrev = { vm.mediaRepo.previous() },
                    onPlayPause = vm.mediaRepo::playPause, onNext = { vm.mediaRepo.next() })
            }

            Spacer(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { middle = it.boundsInRoot() },
            )

            SlotRowView(SlotRow.ACTIONS, settings.row(SlotRow.ACTIONS), appsByKey, states, vm, onEditSlot, glassContainer = false)
            Spacer(Modifier.height(14.dp))
            SlotRowView(SlotRow.DOCK, settings.row(SlotRow.DOCK), appsByKey, states, vm, onEditSlot, glassContainer = true)
        }

        // Full A–Z list, shown in place while browsing with the rail.
        AnimatedVisibility(visible = overlay == Overlay.APPS, enter = fadeIn(), exit = fadeOut()) {
            val bars = WindowInsets.statusBars.asPaddingValues()
            val nav = WindowInsets.navigationBars.asPaddingValues()
            Box(Modifier.fillMaxSize().background(LocalLaminarColors.current.overlayScrim)) {
                AppList(
                    index = appIndex,
                    state = listState,
                    contentPadding = PaddingValues(
                        top = bars.calculateTopPadding() + 12.dp,
                        bottom = nav.calculateBottomPadding() + 24.dp,
                        end = 36.dp,
                    ),
                    onLaunch = vm::launch,
                    onLongPress = onAppLongPress,
                    onDismiss = vm::closeOverlay,
                )
            }
        }

        // Letter rail: lives in the empty middle of the page, but is never shorter than 280dp.
        val railVisible = settings.onboarded && (overlay == Overlay.NONE || overlay == Overlay.APPS)
        if (middle != Rect.Zero && appIndex.letters.isNotEmpty() && railVisible) {
            val minHeight = with(density) { 280.dp.toPx() }
            val top = minOf(middle.top, middle.bottom - minHeight).coerceAtLeast(0f)
            val height = middle.bottom - top
            AlphabetRail(
                letters = appIndex.letters,
                onTouch = vm::openApps,
                onLetter = { i -> scope.launch { listState.scrollToItem(appIndex.letterStart[i]) } },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, top.roundToInt()) }
                    .height(with(density) { height.toDp() })
                    .padding(end = 2.dp),
            )
        }
    }
}

@Composable
private fun SlotRowView(
    row: SlotRow,
    slots: List<com.cypherab01.launcher.data.Slot>,
    appsByKey: Map<com.cypherab01.launcher.data.AppKey, AppEntry>,
    states: com.cypherab01.launcher.system.ActionStates,
    vm: LauncherViewModel,
    onEditSlot: (SlotRow, Int) -> Unit,
    glassContainer: Boolean,
) {
    val colors = LocalLaminarColors.current
    val size = slotSize(slots.size)
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (glassContainer) Modifier.glass(colors, Radii.dock).padding(vertical = 12.dp) else Modifier),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        slots.forEachIndexed { i, slot ->
            SlotView(slot, appsByKey, states, size,
                onClick = { vm.launchSlot(slot) },
                onLongClick = { onEditSlot(row, i) })
        }
    }
}

/** Opens Digital Wellbeing if installed; returns false so the caller can fall back. */
private fun openWellbeing(vm: LauncherViewModel): Boolean {
    val app = vm.appsByKey.value.values.firstOrNull { it.packageName == "com.google.android.apps.wellbeing" }
        ?: return false
    vm.launch(app)
    return true
}

/** Current time, re-emitted on each minute boundary and whenever the launcher resumes. */
@Composable
private fun rememberMinuteClock(resumeTick: Int): Long {
    val now by produceState(System.currentTimeMillis(), resumeTick) {
        while (true) {
            value = System.currentTimeMillis()
            delay(60_000 - value % 60_000 + 50)
        }
    }
    return now
}

/** Soft shadow so text stays legible on bright wallpapers. */
@Composable
private fun wallpaperText(): TextStyle {
    val colors = LocalLaminarColors.current
    return if (colors.isDark) TextStyle(shadow = Shadow(Color(0x66000000), Offset(0f, 1f), 8f)) else TextStyle.Default
}

@Composable
private fun Header(now: Long, weather: WeatherState, onDateClick: () -> Unit, onWeatherClick: () -> Unit) {
    val colors = LocalLaminarColors.current
    val style = wallpaperText()
    val bs = NepaliDate.shortLabel(LocalDate.now())
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clip(Radii.row).clickable(onClick = onDateClick).padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(Format.headerDate(now), color = colors.content, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, style = style)
            if (bs != null) {
                Text("  $bs", color = colors.muted, fontSize = 16.sp, fontWeight = FontWeight.Medium, style = style,
                    modifier = Modifier.padding(bottom = 2.dp))
            }
        }
        Row(
            Modifier.clip(Radii.pill).clickable(onClick = onWeatherClick).padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (weather) {
                is WeatherState.Ready -> {
                    Icon(weatherIcon(weather.weather.code), null, tint = colors.content, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${weather.weather.temperatureC.roundToInt()}°", color = colors.content, fontSize = 22.sp,
                        fontWeight = FontWeight.Medium, style = style)
                }
                WeatherState.NoPermission ->
                    Icon(Icons.Outlined.LocationOff, "Enable location for weather", tint = colors.muted, modifier = Modifier.size(20.dp))
                WeatherState.Unavailable -> Text("--°", color = colors.muted, fontSize = 22.sp, style = style)
            }
        }
    }
}

@Composable
private fun InfoStrip(
    clockLabel: String,
    clockTime: String,
    longestBreak: String?,
    screenTime: String?,
    onUsageClick: () -> Unit,
) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .glass(colors, Radii.card)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InfoCell(clockLabel, clockTime, Modifier.weight(1f), onClick = null)
        Hairline()
        InfoCell("Longest break", longestBreak ?: "—", Modifier.weight(1f), onClick = onUsageClick)
        Hairline()
        InfoCell("Screen time", screenTime ?: "—", Modifier.weight(1f), onClick = onUsageClick)
    }
}

@Composable
private fun Hairline() {
    Box(
        Modifier
            .padding(vertical = 12.dp)
            .width(0.75.dp)
            .fillMaxHeight()
            .background(LocalLaminarColors.current.faint),
    )
}

@Composable
private fun InfoCell(label: String, value: String, modifier: Modifier, onClick: (() -> Unit)?) {
    val colors = LocalLaminarColors.current
    Column(
        modifier
            .fillMaxHeight()
            .then(if (onClick != null) Modifier.clip(Radii.row).clickable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = colors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(value, color = colors.content, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun TodayCard(
    state: CalendarState,
    now: Long,
    onRequestPermission: () -> Unit,
    onOpen: (CalendarEvent) -> Unit,
) {
    val colors = LocalLaminarColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .glass(colors, Radii.card)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text("Today", color = colors.content, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        when (state) {
            CalendarState.NoPermission -> Text(
                "Tap to show events from your calendars",
                color = colors.muted,
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().clip(Radii.row).clickable(onClick = onRequestPermission).padding(vertical = 6.dp),
            )
            is CalendarState.Events -> {
                if (state.events.isEmpty()) {
                    Text("Nothing else on today", color = colors.muted, fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 4.dp))
                }
                state.events.take(4).forEach { EventRow(it, now, onOpen) }
                if (state.events.size > 4) {
                    Text("+${state.events.size - 4} more", color = colors.muted, fontSize = 12.sp,
                        modifier = Modifier.padding(start = 13.dp, top = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun EventRow(event: CalendarEvent, now: Long, onOpen: (CalendarEvent) -> Unit) {
    val colors = LocalLaminarColors.current
    val subtitle = if (event.allDay) {
        listOfNotNull("All day", event.location).joinToString(" · ")
    } else {
        val range = "${Format.hm(event.begin)}–${Format.hm(event.end)}"
        listOfNotNull(range, Format.relative(event.begin, event.end, now) ?: event.location).joinToString(" · ")
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onOpen(event) }
            .padding(vertical = 5.dp)
            .height(IntrinsicSize.Min),
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(Color(event.color).copy(alpha = 1f), RoundedCornerShape(2.dp)),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(event.title, color = colors.content, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = colors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MediaCard(
    media: MediaInfo,
    onOpen: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .glass(colors, Radii.card)
            .clickable(onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(54.dp).glassInset(colors, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (media.art != null) {
                Image(media.art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Outlined.MusicNote, null, tint = colors.muted)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(media.title, color = colors.content, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            media.artist?.let {
                Text(it, color = colors.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, "Previous", tint = colors.content) }
        IconButton(
            onClick = onPlayPause,
            modifier = Modifier.clip(CircleShape).background(colors.selected),
        ) {
            Icon(
                if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (media.isPlaying) "Pause" else "Play",
                tint = colors.onSelected,
            )
        }
        IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, "Next", tint = colors.content) }
    }
}
