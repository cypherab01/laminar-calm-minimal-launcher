package com.cypherab01.laminar

import com.cypherab01.laminar.data.Agenda
import com.cypherab01.laminar.data.CalendarEvent
import com.cypherab01.laminar.data.CalendarSystem
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class AgendaTest {
    private val zone = ZoneId.of("Asia/Kathmandu")
    private val friday = LocalDate.of(2027, 1, 1)

    private fun at(day: LocalDate, hour: Int) = day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    private fun timed(name: String, day: LocalDate, from: Int, hours: Int) =
        CalendarEvent(0, name, at(day, from), at(day, from) + hours * 3_600_000L, false, 0, null)
    private fun allDay(name: String, day: LocalDate, days: Long = 1) = CalendarEvent(0, name,
        day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        day.plusDays(days).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), true, 0, null)

    @Test fun weekBeginsOnTheChosenDay() {
        assertEquals(LocalDate.of(2026, 12, 27), Agenda.week(friday, DayOfWeek.SUNDAY).first())
        assertEquals(friday, Agenda.week(friday, DayOfWeek.FRIDAY).first())
        assertEquals(LocalDate.of(2026, 12, 26), Agenda.week(friday, DayOfWeek.SATURDAY).first())
        assertEquals(DayOfWeek.SUNDAY, Agenda.weekStart(null, CalendarSystem.BS))
        assertEquals(DayOfWeek.MONDAY, Agenda.weekStart(DayOfWeek.MONDAY, CalendarSystem.BS))
    }

    @Test fun monthEndsByTheCalendarInUse() {
        assertEquals(LocalDate.of(2027, 1, 31), Agenda.monthEnd(friday, CalendarSystem.AD))
        // Poush 2083 has 30 days from 16 December.
        assertEquals(LocalDate.of(2027, 1, 14), Agenda.monthEnd(friday, CalendarSystem.BS))
    }

    @Test fun finishedEventsGoAndAllDayLeads() {
        val events = listOf(timed("late", friday, 18, 1), timed("early", friday, 8, 1), allDay("holiday", friday))
        val days = Agenda.days(events, friday, friday, zone, now = at(friday, 12))
        assertEquals(listOf("holiday", "late"), days.single().events.map { it.title })
        assertEquals(3, Agenda.days(events, friday, friday, zone).single().events.size)
    }

    @Test fun longEventsAppearOnceUnderTheirFirstDayInView() {
        val trip = allDay("trip", friday.minusDays(2), days = 5)
        val days = Agenda.days(listOf(trip, timed("call", friday.plusDays(1), 9, 1)), friday, friday.plusDays(6), zone)
        assertEquals(listOf(friday, friday.plusDays(1)), days.map { it.date })
        assertEquals(listOf("call"), days[1].events.map { it.title })
        // Its dots cover every day of it, and the end day isn't one of them.
        val week = Agenda.week(friday, DayOfWeek.SUNDAY)
        assertEquals(week.drop(3).toSet(), Agenda.busy(listOf(trip), week, zone))
        assertEquals(friday.plusDays(2), Agenda.lastDay(trip, zone))
    }

    @Test fun endingAtMidnightIsNotTheNextDay() {
        assertEquals(friday, Agenda.lastDay(timed("party", friday, 20, 4), zone))
        assertEquals(friday.plusDays(1), Agenda.lastDay(timed("night", friday, 22, 4), zone))
    }
}
