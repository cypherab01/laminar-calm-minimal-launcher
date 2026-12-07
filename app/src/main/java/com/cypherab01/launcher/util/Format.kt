package com.cypherab01.launcher.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Format {
    private val clock = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val headerDate = DateTimeFormatter.ofPattern("EEE MMM d", Locale.ENGLISH)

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

    fun headerDate(millis: Long): String =
        headerDate.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

    /** "in 27m", "in 1h 5m", "now". */
    fun relative(beginMs: Long, endMs: Long, nowMs: Long): String? = when {
        nowMs in beginMs until endMs -> "now"
        beginMs > nowMs && beginMs - nowMs <= 3 * 60 * 60_000L -> "in " + duration(beginMs - nowMs + 59_999)
        else -> null
    }
}
