package com.cypherab01.launcher.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cypherab01.launcher.LauncherViewModel
import com.cypherab01.launcher.data.CalendarEvent
import com.cypherab01.launcher.data.CalendarState
import com.cypherab01.launcher.data.SlotRow
import com.cypherab01.launcher.data.WeatherState
import com.cypherab01.launcher.system.MediaInfo
import com.cypherab01.launcher.ui.SlotView
import com.cypherab01.launcher.ui.theme.BorderWidth
import com.cypherab01.launcher.ui.theme.LocalLaminarColors
import com.cypherab01.launcher.ui.theme.Retro
import com.cypherab01.launcher.ui.weatherIcon
import com.cypherab01.launcher.util.Format
import com.cypherab01.launcher.util.NepaliDate
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    vm: LauncherViewModel,
    resumeTick: Int,
    onEditSlot: (SlotRow, Int) -> Unit,
    onRequestCalendar: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenUsageAccess: () -> Unit,
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val appsByKey by vm.appsByKey.collectAsStateWithLifecycle()
    val states by vm.actionStates.collectAsStateWithLifecycle()
    val usage by vm.usage.collectAsStateWithLifecycle()
    val calendar by vm.calendar.collectAsStateWithLifecycle()
    val weather by vm.weather.collectAsStateWithLifecycle()
    val media by vm.media.collectAsStateWithLifecycle()
    val now = rememberMinuteClock(resumeTick)

    val threshold = with(LocalDensity.current) { 56.dp.toPx() }

    Column(
        Modifier
            .fillMaxSize()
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
                            total < -threshold -> vm.openDrawer()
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
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Header(now, weather, onDateClick = vm::openCalendar, onWeatherClick = {
            if (weather is WeatherState.NoPermission) onRequestLocation() else vm.refreshWeather(force = true)
        })
        Spacer(Modifier.height(10.dp))
        InfoStrip(
            clockLabel = settings.clockLabel,
            clockTime = Format.clock(now, runCatching { ZoneId.of(settings.clockZoneId) }.getOrDefault(ZoneId.systemDefault())),
            longestBreak = usage?.longestBreakMs?.let(Format::duration),
            screenTime = usage?.screenTimeMs?.let(Format::duration),
            onUsageClick = { if (usage == null || !openWellbeing(vm)) onOpenUsageAccess() },
        )
        Spacer(Modifier.height(14.dp))
        TodayCard(calendar, now, onRequestCalendar, vm::openEvent)
        media?.let {
            Spacer(Modifier.height(14.dp))
            MediaCard(it, onOpen = vm.mediaRepo::openPlayer, onPrev = { vm.mediaRepo.previous() },
                onPlayPause = vm.mediaRepo::playPause, onNext = { vm.mediaRepo.next() })
        }

        Spacer(Modifier.weight(1f))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            settings.actionsRow.forEachIndexed { i, slot ->
                SlotView(slot, appsByKey, states, 52.dp,
                    onClick = { vm.launchSlot(slot) },
                    onLongClick = { onEditSlot(SlotRow.ACTIONS, i) })
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .border(BorderWidth, LocalLaminarColors.current.line, RoundedCornerShape(36.dp))
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            settings.dock.forEachIndexed { i, slot ->
                SlotView(slot, appsByKey, states, 52.dp,
                    onClick = { vm.launchSlot(slot) },
                    onLongClick = { onEditSlot(SlotRow.DOCK, i) })
            }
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

@Composable
private fun Header(now: Long, weather: WeatherState, onDateClick: () -> Unit, onWeatherClick: () -> Unit) {
    val colors = LocalLaminarColors.current
    val bs = NepaliDate.shortLabel(LocalDate.now())
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = Format.headerDate(now) + (bs?.let { "  |  $it" } ?: ""),
            color = colors.content,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f).clickable(onClick = onDateClick).padding(vertical = 6.dp),
        )
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onWeatherClick).padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (weather) {
                is WeatherState.Ready -> {
                    Icon(weatherIcon(weather.weather.code), null, tint = colors.content, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${weather.weather.temperatureC.roundToInt()}°C", color = colors.content, fontSize = 16.sp)
                }
                WeatherState.NoPermission ->
                    Icon(Icons.Outlined.LocationOff, "Enable location for weather", tint = colors.muted, modifier = Modifier.size(18.dp))
                WeatherState.Unavailable -> Text("--°C", color = colors.muted, fontSize = 16.sp)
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
            .border(BorderWidth, colors.line, RoundedCornerShape(6.dp)),
    ) {
        InfoCell(clockLabel, clockTime, Modifier.weight(1f), onClick = null)
        VerticalDivider(thickness = BorderWidth, color = colors.line)
        InfoCell("Longest Break", longestBreak ?: "—", Modifier.weight(1f), onClick = onUsageClick)
        VerticalDivider(thickness = BorderWidth, color = colors.line)
        InfoCell("Screen Time", screenTime ?: "—", Modifier.weight(1f), onClick = onUsageClick)
    }
}

@Composable
private fun InfoCell(label: String, value: String, modifier: Modifier, onClick: (() -> Unit)?) {
    val colors = LocalLaminarColors.current
    Column(
        modifier
            .fillMaxHeight()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = colors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = colors.content, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1)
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
            .border(BorderWidth, colors.line, RoundedCornerShape(6.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text("Today", color = colors.content, fontFamily = Retro.Serif, fontSize = 19.sp)
        Spacer(Modifier.height(6.dp))
        when (state) {
            CalendarState.NoPermission -> Text(
                "Tap to show events from your calendars",
                color = colors.muted,
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onRequestPermission).padding(vertical = 6.dp),
            )
            is CalendarState.Events -> {
                if (state.events.isEmpty()) {
                    Text("Nothing else on today.", color = colors.muted, fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 6.dp))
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
            .clip(RoundedCornerShape(6.dp))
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
            .clip(RoundedCornerShape(14.dp))
            .background(colors.chip)
            .border(BorderWidth, colors.line, RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).background(colors.chip),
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
            Text(media.title, color = colors.content, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            media.artist?.let {
                Text(it, color = colors.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, "Previous", tint = colors.content) }
        IconButton(
            onClick = onPlayPause,
            modifier = Modifier.border(BorderWidth, colors.line, CircleShape),
        ) {
            Icon(
                if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (media.isPlaying) "Pause" else "Play",
                tint = colors.content,
            )
        }
        IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, "Next", tint = colors.content) }
    }
}
