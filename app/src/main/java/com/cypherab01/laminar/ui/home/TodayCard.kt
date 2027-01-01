package com.cypherab01.laminar.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cypherab01.laminar.data.Agenda
import com.cypherab01.laminar.data.AgendaDay
import com.cypherab01.laminar.data.AgendaView
import com.cypherab01.laminar.data.CalendarEvent
import com.cypherab01.laminar.data.CalendarRepository
import com.cypherab01.laminar.data.CalendarState
import com.cypherab01.laminar.data.CalendarSystem
import com.cypherab01.laminar.ui.theme.LocalLaminarColors
import com.cypherab01.laminar.ui.theme.Motion
import com.cypherab01.laminar.ui.theme.Radii
import com.cypherab01.laminar.ui.theme.TabularStyle
import com.cypherab01.laminar.ui.theme.glass
import com.cypherab01.laminar.ui.theme.pressable
import com.cypherab01.laminar.util.Format
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * What's ahead, as a full-width widget: today, this week (a strip of days, then the events) or the rest of this
 * month. The same height in every view: [rows] event rows (Settings, default 3), or less if the app grid needs
 * the space; the rest scrolls inside.
 */
@Composable
internal fun TodayCard(
    state: CalendarState,
    now: Long,
    rows: Int,
    view: AgendaView,
    calendar: CalendarSystem,
    weekStart: DayOfWeek,
    onView: (AgendaView) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenCalendar: () -> Unit,
    onAddEvent: (LocalDate) -> Unit,
    onOpenEvent: (CalendarEvent) -> Unit,
) {
    val colors = LocalLaminarColors.current
    val rowPx = with(LocalDensity.current) { EventRowHeight.toPx() }
    val areaPx = animateFloatAsState(rows * rowPx, Motion.snappy, label = "todayHeight")

    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val all = (state as? CalendarState.Events)?.events.orEmpty()
    val allowed = state is CalendarState.Events
    /** Day tapped in the week strip; again to go back to the whole week. */
    var picked by remember(view, today) { mutableStateOf<LocalDate?>(null) }
    val week = remember(today, weekStart) { Agenda.week(today, weekStart) }
    val days = remember(all, view, picked, week, calendar, now) {
        when (view) {
            AgendaView.TODAY -> Agenda.days(all, today, today, zone, now)
            // A picked day shows everything on it, past or not.
            AgendaView.WEEK -> picked?.let { Agenda.days(all, it, it, zone) } ?: Agenda.days(all, today, week.last(), zone, now)
            AgendaView.MONTH -> Agenda.days(all, today, Agenda.monthEnd(today, calendar), zone, now)
        }
    }
    val count = days.sumOf { it.events.size }

    Box {
        // The whole card opens the calendar; events, days and the + have their own taps.
        Column(
            Modifier
                .fillMaxWidth()
                .pressable(onClick = if (allowed) onOpenCalendar else onRequestPermission)
                .glass(colors, Radii.card)
                .padding(start = 16.dp, end = 16.dp, top = HeaderHeight, bottom = 14.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val h = minOf(areaPx.value.roundToInt(), constraints.maxHeight)
                        val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
                        layout(placeable.width, h) { placeable.place(0, 0) }
                    },
            ) {
                if (!allowed) {
                    Text("Tap to show events from your calendars", color = colors.muted, fontSize = 15.sp)
                    return@Column
                }
                if (view == AgendaView.WEEK) {
                    val busy = remember(all, week) { Agenda.busy(all, week, zone) }
                    WeekStrip(week, today, picked, busy, calendar) { picked = if (picked == it) null else it }
                }
                if (days.isEmpty()) {
                    Nothing(view, picked, all, today, zone, calendar, onOpenEvent)
                } else {
                    val list = remember(view, picked) { LazyListState() }
                    LazyColumn(Modifier.fillMaxWidth().weight(1f).fadingBottomEdge(list), state = list) {
                        days.forEach { day ->
                            if (view != AgendaView.TODAY) item(contentType = "day") { DayLabel(day, today, calendar) }
                            items(day.events.size, contentType = { "event" }) { EventRow(day.events[it], now, onOpenEvent) }
                        }
                    }
                }
            }
        }
        // Over the card, not inside it: taps here don't press the whole card.
        Row(Modifier.fillMaxWidth().height(HeaderHeight).padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            AgendaView.entries.forEach { ViewTab(it, it == view) { onView(it) } }
            Spacer(Modifier.weight(1f))
            val more = if (view == AgendaView.TODAY) "+${count - rows} more".takeIf { count > rows }
                else if (count == 1) "1 event" else "$count events".takeIf { count > 0 }
            if (more != null && allowed) Text(more, color = colors.faint, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Box(Modifier.size(44.dp, HeaderHeight).pressable { onAddEvent(picked ?: today) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, "New event", tint = colors.muted, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private val HeaderHeight = 42.dp
private val EventRowHeight = 48.dp

@Composable
private fun ViewTab(view: AgendaView, on: Boolean, onClick: () -> Unit) {
    val colors = LocalLaminarColors.current
    Box(
        Modifier.fillMaxHeight().pressable(onClick = onClick).semantics { selected = on }.padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(view.label, color = if (on) colors.content else colors.faint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Seven days from the chosen week start, a dot under those with something on. */
@Composable
private fun WeekStrip(
    week: List<LocalDate>, today: LocalDate, picked: LocalDate?, busy: Set<LocalDate>, calendar: CalendarSystem,
    onPick: (LocalDate) -> Unit,
) {
    val colors = LocalLaminarColors.current
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        week.forEach { day ->
            val number = remember(day, calendar) { Format.dateParts(day, calendar == CalendarSystem.BS).day }
            val on = day == (picked ?: today)
            Column(
                Modifier.weight(1f).pressable { onPick(day) }.semantics(mergeDescendants = true) {
                    selected = day == picked
                    contentDescription = day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH) +
                        " $number" + if (day in busy) ", has events" else ""
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH), color = colors.faint, fontSize = 10.sp,
                    lineHeight = 12.sp, fontWeight = FontWeight.Medium)
                Box(
                    Modifier.size(26.dp).then(
                        when {
                            day == picked -> Modifier.background(colors.selected, CircleShape)
                            day == today -> Modifier.background(colors.content.copy(alpha = 0.14f), CircleShape)
                            else -> Modifier
                        },
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(number, fontSize = 13.sp, lineHeight = 16.sp, style = TabularStyle,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        color = if (day == picked) colors.onSelected else if (day < today) colors.faint else colors.content)
                }
                Box(Modifier.padding(top = 2.dp).size(4.dp).background(if (day in busy) colors.accent else Color.Transparent, CircleShape))
            }
        }
    }
}

@Composable
private fun DayLabel(day: AgendaDay, today: LocalDate, calendar: CalendarSystem) {
    val colors = LocalLaminarColors.current
    Text(dayName(day.date, today, calendar), color = if (day.date == today) colors.content else colors.muted,
        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(top = 4.dp, bottom = 2.dp))
}

/** `Today`, `Tomorrow`, else `Sunday, 19 Poush`. */
private fun dayName(date: LocalDate, today: LocalDate, calendar: CalendarSystem): String = when (date) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    else -> Format.dateParts(date, calendar == CalendarSystem.BS).let { "${it.weekday}, ${it.day} ${it.month}" }
}

/** Nothing in view: says so, and names the next thing coming so a quiet day doesn't hide tomorrow's early start. */
@Composable
private fun Nothing(
    view: AgendaView, picked: LocalDate?, all: List<CalendarEvent>, today: LocalDate, zone: ZoneId, calendar: CalendarSystem,
    onOpenEvent: (CalendarEvent) -> Unit,
) {
    val colors = LocalLaminarColors.current
    Text(
        when {
            picked != null -> "Nothing on this day"
            view == AgendaView.TODAY -> "Free for the rest of the day"
            view == AgendaView.WEEK -> "Nothing more this week"
            else -> "Nothing more this month"
        },
        color = colors.content, fontSize = 16.sp, fontWeight = FontWeight.Medium,
    )
    if (picked != null) return
    val next = remember(all, today) {
        Agenda.days(all.filter { Agenda.firstDay(it, zone) > today }, today, today.plusDays(CalendarRepository.DAYS_AHEAD), zone).firstOrNull()
    }
    if (next == null) {
        Text("Tap to open your calendar", color = colors.muted, fontSize = 13.sp)
        return
    }
    val event = next.events.first()
    val time = if (event.allDay) "" else " ${Format.hm(event.begin)}"
    Text("Next: ${event.title} · ${dayName(next.date, today, calendar)}$time", color = colors.muted, fontSize = 13.sp, maxLines = 2,
        overflow = TextOverflow.Ellipsis, modifier = Modifier.pressable { onOpenEvent(event) }.padding(vertical = 4.dp))
}

/** Fades the last few dp while there's more to scroll, so a cut-off row reads as "scroll me". */
private fun Modifier.fadingBottomEdge(list: LazyListState): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (list.canScrollForward) {
            val h = 24.dp.toPx()
            drawRect(
                Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = size.height - h, endY = size.height),
                topLeft = Offset(0f, size.height - h),
                blendMode = BlendMode.DstIn,
            )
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
            .height(EventRowHeight)
            .pressable { onOpen(event) }
            .padding(vertical = 5.dp),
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
            Text(subtitle, color = colors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TabularStyle)
        }
    }
}
