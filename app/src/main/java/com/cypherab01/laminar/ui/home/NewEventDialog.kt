package com.cypherab01.laminar.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import com.cypherab01.laminar.data.Agenda
import com.cypherab01.laminar.data.CalendarSystem
import com.cypherab01.laminar.data.NewEvent
import com.cypherab01.laminar.ui.DialogPill
import com.cypherab01.laminar.ui.LaminarDialog
import com.cypherab01.laminar.ui.theme.Inter
import com.cypherab01.laminar.ui.theme.TabularStyle
import com.cypherab01.laminar.util.Format
import com.cypherab01.laminar.util.MonthPage
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

/**
 * New event from the Today card: title, a day picked in AD or BS, all day or a time. The calendar app then opens
 * with it filled in; saving, reminders, repeats and which account stay there.
 */
@Composable
fun NewEventDialog(startInBs: Boolean, startDay: Long, weekStart: DayOfWeek?, onContinue: (NewEvent) -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var title by rememberSaveable { mutableStateOf("") }
    var epochDay by rememberSaveable { mutableLongStateOf(startDay) }
    var bs by rememberSaveable { mutableStateOf(startInBs) }
    var allDay by rememberSaveable { mutableStateOf(true) }
    // The next full hour, but never past midnight into a day that isn't the one shown.
    var startMinute by rememberSaveable { mutableIntStateOf((LocalTime.now().hour + 1).coerceAtMost(23) * 60) }
    var minutes by rememberSaveable { mutableIntStateOf(60) }
    var pickingTime by remember { mutableStateOf(false) }

    val date = LocalDate.ofEpochDay(epochDay)
    val start = LocalTime.of(startMinute / 60, startMinute % 60)
    val event = NewEvent(title.trim(), date, if (allDay) null else start, minutes)

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = scheme.surfaceContainerHigh) {
            Column(Modifier.padding(top = 22.dp, bottom = 18.dp)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
                    // The title is the heading: no box, no separate "New event" line.
                    Box {
                        val big = TextStyle(color = scheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, fontFamily = Inter)
                        if (title.isEmpty()) Text("New event", style = big, color = scheme.onSurface.copy(alpha = 0.38f))
                        BasicTextField(
                            title, { title = it }, singleLine = true, textStyle = big, cursorBrush = SolidColor(scheme.primary),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Event title" },
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    // The picked day in the calendar being used, and the same day in the other one under it.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            val shown = Format.dateParts(date, bs)
                            val other = Format.dateParts(date, !bs)
                            Text("${shown.weekday.take(3)}, ${shown.day} ${shown.month} ${shown.year}", fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (other.isBs != shown.isBs) {
                                Text("${other.day} ${other.month} ${other.year} ${if (other.isBs) "BS" else "AD"}", fontSize = 13.sp,
                                    color = scheme.onSurface.copy(alpha = 0.6f), maxLines = 1)
                            }
                        }
                        Segments(listOf(false to "AD", true to "BS"), bs) { bs = it }
                    }
                    Spacer(Modifier.height(10.dp))
                    MonthPicker(date, bs, weekStart, onPick = { epochDay = it.toEpochDay() })
                    Spacer(Modifier.height(8.dp))
                    Segments(listOf(true to "All day", false to "At a time"), allDay, Modifier.fillMaxWidth()) { allDay = it }
                    AnimatedVisibility(!allDay) {
                        val zone = ZoneId.systemDefault()
                        val timed = event.copy(start = start)
                        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { pickingTime = true }
                                    .background(scheme.onSurface.copy(alpha = 0.06f)).padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(Format.hm(timed.beginMs(zone)), color = scheme.primary, fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold, style = TabularStyle)
                                Text("to ${Format.hm(timed.endMs(zone)!!)}", color = scheme.onSurface.copy(alpha = 0.6f),
                                    fontSize = 12.sp, style = TabularStyle)
                            }
                            Spacer(Modifier.width(10.dp))
                            Segments(DURATIONS, minutes) { minutes = it }
                        }
                    }
                }
                Row(Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DialogPill("Cancel", scheme.onSurface.copy(alpha = 0.08f), scheme.onSurface, Modifier.weight(1f), onDismiss)
                    DialogPill("Next", scheme.primary, scheme.onPrimary, Modifier.weight(1f)) { onContinue(event) }
                }
            }
        }
    }
    if (pickingTime) {
        TimeDialog(start, onPick = { startMinute = it.hour * 60 + it.minute; pickingTime = false }, onDismiss = { pickingTime = false })
    }
}

private val DURATIONS = listOf(30 to "30m", 60 to "1h", 120 to "2h", 180 to "3h")

@Composable
private fun MonthPicker(selected: LocalDate, bs: Boolean, chosenWeekStart: DayOfWeek?, onPick: (LocalDate) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // Any day of the month on show; switching calendars lands on the month holding the picked day.
    var anchor by remember(bs, selected) { mutableStateOf(selected) }
    val page = remember(anchor, bs) { MonthPage.of(anchor, bs) ?: MonthPage.of(anchor, false)!! }
    val previous = remember(page, bs) { MonthPage.of(page.first.minusDays(1), bs) }
    val next = remember(page, bs) { MonthPage.of(page.last.plusDays(1), bs) }
    val weekStart = remember(bs, chosenWeekStart) { Agenda.weekStart(chosenWeekStart, if (bs) CalendarSystem.BS else CalendarSystem.AD) }
    val today = LocalDate.now()

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton({ previous?.let { anchor = it.first } }, enabled = previous != null, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Previous month")
        }
        Text(page.label, color = scheme.onSurface.copy(alpha = 0.8f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
            textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        IconButton({ next?.let { anchor = it.first } }, enabled = next != null, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Next month")
        }
    }
    Row(Modifier.padding(vertical = 4.dp)) {
        repeat(7) {
            Text(weekStart.plus(it.toLong()).getDisplayName(java.time.format.TextStyle.NARROW, Locale.ENGLISH),
                color = scheme.onSurface.copy(alpha = 0.5f), fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f))
        }
    }
    val lead = page.lead(weekStart)
    // Always six weeks, so the dialog doesn't change height from month to month.
    repeat(6) { week ->
        Row {
            repeat(7) { column ->
                val number = week * 7 + column - lead + 1
                Box(Modifier.weight(1f).height(38.dp), contentAlignment = Alignment.Center) {
                    if (number in 1..page.length) {
                        val day = page.day(number)
                        val on = day == selected
                        Box(
                            Modifier.size(36.dp).clip(CircleShape)
                                .background(if (on) scheme.primary else Color.Transparent)
                                .clickable { onPick(day) }
                                .semantics { this.selected = on },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$number", fontSize = 15.sp, style = TabularStyle,
                                fontWeight = if (on || day == today) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    on -> scheme.onPrimary
                                    day == today -> scheme.primary
                                    else -> scheme.onSurface
                                })
                        }
                    }
                }
            }
        }
    }
}

/** One-of-a-few switch in a single pill. Stretched, its parts share the width. */
@Composable
private fun <T> Segments(options: List<Pair<T, String>>, current: T, modifier: Modifier = Modifier, onPick: (T) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val stretch = modifier != Modifier
    Row(modifier.clip(CircleShape).background(scheme.onSurface.copy(alpha = 0.07f)).padding(3.dp)) {
        options.forEach { (value, label) ->
            val on = value == current
            val fill by animateColorAsState(if (on) scheme.primary else Color.Transparent, label = "segment")
            Box(
                Modifier.then(if (stretch) Modifier.weight(1f) else Modifier).clip(CircleShape).background(fill)
                    .clickable { onPick(value) }.semantics { selected = on }.padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (on) scheme.onPrimary else scheme.onSurface.copy(alpha = 0.8f), fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(start: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val is24h = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
    val state = rememberTimePickerState(start.hour, start.minute, is24h)
    LaminarDialog("Starts at", onDismiss) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).fillMaxWidth().padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) { TimePicker(state) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onDismiss) { Text("Cancel") }
            TextButton({ onPick(LocalTime.of(state.hour, state.minute)) }) { Text("OK") }
        }
    }
}
