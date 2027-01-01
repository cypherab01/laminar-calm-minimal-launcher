package com.cypherab01.laminar.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import java.time.LocalDate
import java.time.ZoneId

data class UsageSummary(
    /** Total foreground time today across apps (excluding Laminar). */
    val screenTimeMs: Long,
    /** Longest screen-off stretch since local midnight; null when the OS doesn't report screen events (< Android 9). */
    val longestBreakMs: Long?,
    /** Times the phone was unlocked since local midnight; null when the OS doesn't report screen events (< Android 9). */
    val unlocks: Int?,
    val perPackageMs: Map<String, Long>,
    /** Every time an app came to the front today, oldest first (see [UsageCalculator.opens]). */
    val opens: List<AppOpen> = emptyList(),
) {
    val perPackageOpens: Map<String, Int> = opens.groupingBy { it.pkg }.eachCount()
}

class UsageRepository(private val context: Context) {
    private val usm = context.getSystemService(UsageStatsManager::class.java)

    fun hasAccess(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Walks today's usage events (plus a look-back before midnight). Must be called off the main thread. */
    fun today(): UsageSummary? {
        if (!hasAccess()) return null
        val dayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val now = System.currentTimeMillis()
        val windowStart = dayStart - UsageCalculator.LOOK_BACK_MS
        val events = usm.queryEvents(windowStart, now) ?: return null

        val list = ArrayList<UsageCalculator.Ev>(4096)
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.eventType in UsageCalculator.RELEVANT) {
                list += UsageCalculator.Ev(e.eventType, e.packageName, e.className, e.timeStamp)
            }
        }
        return UsageCalculator.summarize(
            events = list,
            windowStart = windowStart,
            dayStart = dayStart,
            now = now,
            exclude = setOf(context.packageName),
            screenEventsSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
        ).copy(opens = UsageCalculator.opens(list, dayStart, setOf(context.packageName)))
    }

    /** App opens over the [HISTORY_DAYS] days before today (as far as Android still has them), for suggestions. */
    fun history(): List<AppOpen> {
        if (!hasAccess()) return emptyList()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val from = today.minusDays(HISTORY_DAYS).atStartOfDay(zone).toInstant().toEpochMilli()
        val events = usm.queryEvents(from, today.atStartOfDay(zone).toInstant().toEpochMilli()) ?: return emptyList()
        val list = ArrayList<UsageCalculator.Ev>(4096)
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.eventType == UsageCalculator.RESUMED) list += UsageCalculator.Ev(e.eventType, e.packageName, null, e.timeStamp)
        }
        return UsageCalculator.opens(list, from, setOf(context.packageName))
    }

    private companion object {
        const val HISTORY_DAYS = 7L
    }
}

/**
 * Pure screen-time maths, matched to how Digital Wellbeing counts:
 * - Time is tracked **per activity** (package + class) from RESUMED to PAUSED/STOPPED, then summed per
 *   package. Tracking per package lost time when a second activity of the same app resumed before
 *   the first one paused.
 * - Events are read from [LOOK_BACK_MS] before midnight so an app already open at midnight counts
 *   its after-midnight part; every interval is clipped to [dayStart].
 * - Unlocks = keyguard dismissals (KEYGUARD_HIDDEN) since midnight, as Digital Wellbeing counts them.
 *   On a phone with no lock screen there are no keyguard events, so each screen-on counts instead.
 * - Screen off, keyguard shown and shutdown end every open interval (the OS doesn't always send PAUSED,
 *   e.g. when a process dies), so a missed event can't keep counting while the phone sits idle.
 */
object UsageCalculator {
    data class Ev(val type: Int, val pkg: String, val cls: String?, val ts: Long)

    const val RESUMED = 1          // ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
    const val PAUSED = 2           // ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
    const val SCREEN_INTERACTIVE = 15
    const val SCREEN_NON_INTERACTIVE = 16
    const val KEYGUARD_SHOWN = 17
    const val KEYGUARD_HIDDEN = 18
    const val STOPPED = 23         // ACTIVITY_STOPPED (Android 10+)
    const val DEVICE_SHUTDOWN = 26
    const val DEVICE_STARTUP = 27

    val RELEVANT = setOf(RESUMED, PAUSED, STOPPED, SCREEN_INTERACTIVE, SCREEN_NON_INTERACTIVE,
        KEYGUARD_SHOWN, KEYGUARD_HIDDEN, DEVICE_SHUTDOWN, DEVICE_STARTUP)

    const val LOOK_BACK_MS = 6 * 60 * 60_000L

    /** System dialogs that come up over an app: coming back from one isn't opening the app again. */
    private val PASSING = setOf("android", "com.android.systemui", "com.android.intentresolver", "com.google.android.gms",
        "com.android.permissioncontroller", "com.google.android.permissioncontroller",
        "com.android.packageinstaller", "com.google.android.packageinstaller")

    /**
     * App opens from [from] on: an app counts each time it comes to the front after another app or home was there.
     * Moving between its own screens, or unlocking the phone back into it, doesn't count.
     */
    fun opens(events: List<Ev>, from: Long, exclude: Set<String>): List<AppOpen> {
        var front: String? = null
        val out = ArrayList<AppOpen>()
        for (e in events) {
            if (e.type != RESUMED || e.pkg in PASSING || e.pkg == front) continue
            front = e.pkg
            if (e.ts >= from && e.pkg !in exclude) out += AppOpen(e.pkg, e.ts)
        }
        return out
    }

    fun summarize(
        events: List<Ev>,
        windowStart: Long,
        dayStart: Long,
        now: Long,
        exclude: Set<String>,
        screenEventsSupported: Boolean,
    ): UsageSummary {
        val open = HashMap<String, Pair<String, Long>>()   // "pkg/class" -> (pkg, resumed at)
        val seen = HashSet<String>()
        val totals = HashMap<String, Long>()

        var screenOffSince: Long? = null
        var sawScreenEvent = false
        var longestBreak = 0L
        var keyguardHidden = 0
        var screenOns = 0
        var sawKeyguard = false

        fun add(pkg: String, start: Long, end: Long) {
            val ms = end - maxOf(start, dayStart)
            if (ms > 0) totals[pkg] = (totals[pkg] ?: 0L) + ms
        }

        fun closeAll(ts: Long) {
            for ((pkg, start) in open.values) add(pkg, start, ts)
            open.clear()
        }

        fun screenOff(ts: Long) {
            closeAll(ts)
            if (screenOffSince == null) screenOffSince = ts
            sawScreenEvent = true
        }

        for (e in events) {
            val ts = e.ts
            val key = e.pkg + "/" + e.cls
            when (e.type) {
                RESUMED -> {
                    if (key !in open) open[key] = e.pkg to ts
                    seen += key
                }
                PAUSED, STOPPED -> {
                    val start = open.remove(key)
                    when {
                        start != null -> add(e.pkg, start.second, ts)
                        // Opened before the look-back window and still open: count from the window start.
                        key !in seen && e.type == PAUSED -> add(e.pkg, windowStart, ts)
                    }
                    seen += key
                }
                SCREEN_INTERACTIVE -> {
                    // No screen event yet: the screen was off since before the window.
                    val offStart = screenOffSince ?: if (!sawScreenEvent) windowStart else null
                    if (offStart != null && ts > dayStart) {
                        longestBreak = maxOf(longestBreak, ts - maxOf(offStart, dayStart))
                    }
                    if (ts >= dayStart) screenOns++
                    screenOffSince = null
                    sawScreenEvent = true
                }
                KEYGUARD_HIDDEN -> {
                    sawKeyguard = true
                    if (ts >= dayStart) keyguardHidden++
                }
                SCREEN_NON_INTERACTIVE, DEVICE_SHUTDOWN -> screenOff(ts)
                KEYGUARD_SHOWN -> {
                    sawKeyguard = true
                    closeAll(ts)
                }
                DEVICE_STARTUP -> open.clear()   // anything still "open" died with the shutdown
            }
        }
        closeAll(now)
        exclude.forEach(totals::remove)

        return UsageSummary(
            screenTimeMs = totals.values.sum(),
            longestBreakMs = if (screenEventsSupported && sawScreenEvent) longestBreak else null,
            unlocks = if (screenEventsSupported && sawScreenEvent) {
                if (sawKeyguard) keyguardHidden else screenOns
            } else null,
            perPackageMs = totals,
        )
    }
}
