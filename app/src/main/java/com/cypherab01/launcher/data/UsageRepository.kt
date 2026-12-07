package com.cypherab01.launcher.data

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
    /** Longest screen-off stretch today; null when the OS doesn't report screen events (< Android 9). */
    val longestBreakMs: Long?,
    val perPackageMs: Map<String, Long>,
)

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

    /** Walks today's usage events. Must be called off the main thread. */
    fun today(): UsageSummary? {
        if (!hasAccess()) return null
        val dayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val now = System.currentTimeMillis()
        val events = usm.queryEvents(dayStart, now) ?: return null

        val self = context.packageName
        val openSince = HashMap<String, Long>()   // package -> resumed timestamp
        val seen = HashSet<String>()
        val totals = HashMap<String, Long>()

        var screenOffSince: Long? = null
        var sawScreenEvent = false
        var longestBreak = 0L

        fun add(pkg: String, ms: Long) {
            if (ms > 0) totals[pkg] = (totals[pkg] ?: 0L) + ms
        }

        fun closeAll(ts: Long) {
            for ((pkg, start) in openSince) add(pkg, ts - start)
            openSince.clear()
        }

        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            val ts = e.timeStamp
            when (e.eventType) {
                EVENT_RESUMED -> {
                    openSince.putIfAbsent(e.packageName, ts)
                    seen += e.packageName
                }
                EVENT_PAUSED, EVENT_STOPPED -> {
                    val start = openSince.remove(e.packageName)
                    when {
                        start != null -> add(e.packageName, ts - start)
                        // Session that started before midnight: count today's part only.
                        e.packageName !in seen && e.eventType == EVENT_PAUSED -> add(e.packageName, ts - dayStart)
                    }
                    seen += e.packageName
                }
                EVENT_SCREEN_INTERACTIVE -> {
                    val offStart = screenOffSince ?: if (!sawScreenEvent) dayStart else null
                    if (offStart != null) longestBreak = maxOf(longestBreak, ts - offStart)
                    screenOffSince = null
                    sawScreenEvent = true
                }
                EVENT_SCREEN_NON_INTERACTIVE -> {
                    closeAll(ts)
                    screenOffSince = ts
                    sawScreenEvent = true
                }
            }
        }
        closeAll(now)
        totals.remove(self)

        return UsageSummary(
            screenTimeMs = totals.values.sum(),
            longestBreakMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && sawScreenEvent) longestBreak else null,
            perPackageMs = totals,
        )
    }

    private companion object {
        const val EVENT_RESUMED = 1        // ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
        const val EVENT_PAUSED = 2         // ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
        const val EVENT_SCREEN_INTERACTIVE = 15
        const val EVENT_SCREEN_NON_INTERACTIVE = 16
        const val EVENT_STOPPED = 23       // ACTIVITY_STOPPED (Android 10+)
    }
}
