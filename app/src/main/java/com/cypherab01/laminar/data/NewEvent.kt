package com.cypherab01.laminar.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** An event filled in on the Today card. [start] null = all day. */
data class NewEvent(val title: String, val date: LocalDate, val start: LocalTime?, val minutes: Int) {
    fun beginMs(zone: ZoneId): Long {
        if (start != null) return date.atTime(start).atZone(zone).toInstant().toEpochMilli()
        // Calendar apps read an all-day start as a date in UTC or in the phone's zone, depending on the app.
        // The middle of the hours both zones share on that day is the right date either way.
        val from = maxOf(midnight(date, zone), midnight(date, ZoneOffset.UTC))
        val to = minOf(midnight(date.plusDays(1), zone), midnight(date.plusDays(1), ZoneOffset.UTC))
        return from + (to - from) / 2
    }

    /** Null for all day: the calendar then makes it one day long. */
    fun endMs(zone: ZoneId): Long? = if (start == null) null else beginMs(zone) + minutes * 60_000L

    private fun midnight(day: LocalDate, zone: ZoneId) = day.atStartOfDay(zone).toInstant().toEpochMilli()
}
