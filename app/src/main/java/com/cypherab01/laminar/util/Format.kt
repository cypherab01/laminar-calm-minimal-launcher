package com.cypherab01.laminar.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Format {
    private val clock = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val clock12 = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val clock24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    private val weekday = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)

    /** 5_400_000 → "1h 30m", 3_060_000 → "51m". */
    fun duration(ms: Long): String {
        val totalMin = ms / 60_000
        val h = totalMin / 60
        val m = totalMin % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }

    fun hm(millis: Long): String = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()).format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

    /** "9:31 am" in the given zone. */
    fun clock(millis: Long, zone: ZoneId): String =
        clock.format(Instant.ofEpochMilli(millis).atZone(zone)).lowercase(Locale.ENGLISH)

    /** "7:05 am" (12h) or "07:05" (24h) — compact time for glance cards. */
    fun clockShort(millis: Long, zone: ZoneId, is24h: Boolean): String {
        val t = Instant.ofEpochMilli(millis).atZone(zone)
        return if (is24h) clock24.format(t) else clock12.format(t).lowercase(Locale.ENGLISH)
    }

    /** "in 6h 20m" when the alarm is within 12h, else "Tomorrow" / "Wed". */
    fun alarmCaption(alarmMs: Long, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        if (alarmMs - nowMs in 0..12 * 60 * 60_000L) return "in " + duration(alarmMs - nowMs + 59_999)
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val day = Instant.ofEpochMilli(alarmMs).atZone(zone).toLocalDate()
        return when (day) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            else -> weekday.format(day)
        }
    }

    /** Offset of [zone] relative to the phone's zone: "+5h 45m", "−2h", or "" when it's the same. */
    fun zoneDifference(zone: ZoneId, nowMs: Long, local: ZoneId = ZoneId.systemDefault()): String {
        val instant = Instant.ofEpochMilli(nowMs)
        val diffMin = (zone.rules.getOffset(instant).totalSeconds - local.rules.getOffset(instant).totalSeconds) / 60
        if (diffMin == 0) return ""
        val sign = if (diffMin > 0) "+" else "−"
        return sign + duration(kotlin.math.abs(diffMin) * 60_000L).removeSuffix(" 0m")
    }

    /** "in 27m", "in 1h 5m", "now". */
    fun relative(beginMs: Long, endMs: Long, nowMs: Long): String? = when {
        nowMs in beginMs until endMs -> "now"
        beginMs > nowMs && beginMs - nowMs <= 3 * 60 * 60_000L -> "in " + duration(beginMs - nowMs + 59_999)
        else -> null
    }

    /** The home date header split into its parts (so the UI can style each one). */
    data class DateParts(val weekday: String, val day: String, val month: String, val year: String, val isBs: Boolean)

    /**
     * 2026-12-08, AD → Tuesday · 8 · December · 2026. With [bs] → Tuesday · 22 · Mangsir · 2083;
     * outside the Bikram Sambat table's range it falls back to AD.
     */
    fun dateParts(date: java.time.LocalDate, bs: Boolean): DateParts {
        val weekday = date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)
        val nepali = if (bs) NepaliDate.fromGregorian(date) else null
        return if (nepali != null) {
            DateParts(weekday, nepali.day.toString(), NepaliDate.monthLatin(nepali.month), nepali.year.toString(), isBs = true)
        } else {
            DateParts(weekday, date.dayOfMonth.toString(),
                date.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH), date.year.toString(), isBs = false)
        }
    }
}
