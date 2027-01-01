package com.cypherab01.laminar.data

import com.cypherab01.laminar.util.MonthPage
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

/** What the Today card looks at. */
enum class AgendaView(val id: String, val label: String) {
    TODAY("today", "Today"), WEEK("week", "Week"), MONTH("month", "Month");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id } ?: TODAY
    }
}

data class AgendaDay(val date: LocalDate, val events: List<CalendarEvent>)

/** Sorts calendar events into days. Pure, so the card only draws. */
object Agenda {
    /** [chosen] in Settings, else Sunday with BS dates (as Nepali calendars do) and the phone's own habit with AD. */
    fun weekStart(chosen: DayOfWeek?, calendar: CalendarSystem): DayOfWeek =
        chosen ?: if (calendar == CalendarSystem.BS) DayOfWeek.SUNDAY else WeekFields.of(Locale.getDefault()).firstDayOfWeek

    fun week(today: LocalDate, start: DayOfWeek): List<LocalDate> {
        val first = today.with(TemporalAdjusters.previousOrSame(start))
        return List(7) { first.plusDays(it.toLong()) }
    }

    /** Last day of the month [today] is in, by the calendar in use. */
    fun monthEnd(today: LocalDate, calendar: CalendarSystem): LocalDate =
        (MonthPage.of(today, calendar == CalendarSystem.BS) ?: MonthPage.of(today, false)!!).last

    fun firstDay(e: CalendarEvent, zone: ZoneId): LocalDate = day(e.begin, e, zone)

    fun lastDay(e: CalendarEvent, zone: ZoneId): LocalDate =
        // The end itself isn't part of the event: one that ends at midnight is over the day before.
        maxOf(firstDay(e, zone), day(maxOf(e.begin, e.end - 1), e, zone))

    // All-day events are stored as UTC dates.
    private fun day(ms: Long, e: CalendarEvent, zone: ZoneId) =
        Instant.ofEpochMilli(ms).atZone(if (e.allDay) ZoneOffset.UTC else zone).toLocalDate()

    /**
     * Events from [from] to [to], each once, under its first day in that range. All-day ones lead their day.
     * With [now], timed events that are over are left out.
     */
    fun days(events: List<CalendarEvent>, from: LocalDate, to: LocalDate, zone: ZoneId, now: Long? = null): List<AgendaDay> =
        events.filter { (now == null || it.allDay || it.end > now) && firstDay(it, zone) <= to && lastDay(it, zone) >= from }
            .sortedWith(compareBy({ !it.allDay }, { it.begin }))
            .groupBy { maxOf(firstDay(it, zone), from) }
            .toSortedMap().map { AgendaDay(it.key, it.value) }

    /** Which of [days] have something on. */
    fun busy(events: List<CalendarEvent>, days: List<LocalDate>, zone: ZoneId): Set<LocalDate> {
        val spans = events.map { firstDay(it, zone)..lastDay(it, zone) }
        return days.filter { day -> spans.any { day in it } }.toSet()
    }
}
