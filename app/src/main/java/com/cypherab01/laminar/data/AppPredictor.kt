package com.cypherab01.laminar.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

/** One time an app came to the front. */
data class AppOpen(val pkg: String, val at: Long)

/**
 * Guesses the next app from the last days' opens, on the phone only (pure maths, no model, nothing stored):
 * - **time of day**: opens around this hour count most, more so on the same kind of day (weekday / weekend);
 * - **habit chains**: what usually follows the app used just before;
 * - **how often** it's used at all, with older days fading out.
 */
object AppPredictor {
    fun rank(opens: List<AppOpen>, now: Long, zone: ZoneId): List<String> {
        if (opens.isEmpty()) return emptyList()
        val last = opens.last().pkg
        val (nowHour, nowWeekend) = place(now, zone)
        val scores = HashMap<String, Double>()
        opens.forEachIndexed { i, open ->
            val age = (now - open.at).coerceAtLeast(0) / DAY_MS
            val (hour, weekend) = place(open.at, zone)
            val apart = abs(hour - nowHour).let { minOf(it, 24 - it) }
            var score = BASE + exp(-(apart * apart) / (2 * HOUR_SPREAD * HOUR_SPREAD)) * if (weekend == nowWeekend) 1.25 else 1.0
            val before = opens.getOrNull(i - 1)
            if (before != null && before.pkg == last && open.at - before.at <= CHAIN_MS) score += CHAIN
            scores[open.pkg] = (scores[open.pkg] ?: 0.0) + score * FADE_PER_DAY.pow(age)
        }
        // The app just left is one tap away in recents; suggesting it would only pull the user back in.
        return (scores - last).entries.sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
            .map { it.key }
    }

    private fun place(at: Long, zone: ZoneId): Pair<Double, Boolean> {
        val t = Instant.ofEpochMilli(at).atZone(zone)
        return (t.hour + t.minute / 60.0) to (t.dayOfWeek == DayOfWeek.SATURDAY || t.dayOfWeek == DayOfWeek.SUNDAY)
    }

    private const val DAY_MS = 24 * 60 * 60_000.0
    private const val CHAIN_MS = 10 * 60_000L
    private const val HOUR_SPREAD = 1.5
    private const val BASE = 0.2
    private const val CHAIN = 0.8
    private const val FADE_PER_DAY = 0.85
}
