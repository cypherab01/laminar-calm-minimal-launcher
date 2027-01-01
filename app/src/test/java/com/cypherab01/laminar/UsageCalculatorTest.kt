package com.cypherab01.laminar

import com.cypherab01.laminar.data.UsageCalculator
import com.cypherab01.laminar.data.UsageCalculator.Ev
import org.junit.Assert.assertEquals
import org.junit.Test

class UsageCalculatorTest {
    private val min = 60_000L
    private val day = 1_000_000_000_000L          // local midnight
    private val window = day - UsageCalculator.LOOK_BACK_MS

    private fun run(vararg ev: Ev, now: Long = day + 600 * min) =
        UsageCalculator.summarize(ev.toList(), window, day, now, setOf("laminar"), screenEventsSupported = true)

    private fun ev(type: Int, pkg: String, cls: String?, at: Long) = Ev(type, pkg, cls, at)

    @Test fun twoActivitiesOfOneAppOverlapping() {
        // B resumes before A pauses: the old per-package tracking dropped B's time.
        val s = run(
            ev(UsageCalculator.RESUMED, "app", "A", day + 10 * min),
            ev(UsageCalculator.RESUMED, "app", "B", day + 20 * min),
            ev(UsageCalculator.PAUSED, "app", "A", day + 20 * min),
            ev(UsageCalculator.PAUSED, "app", "B", day + 50 * min),
        )
        assertEquals(40 * min, s.screenTimeMs)
    }

    @Test fun appOpenAcrossMidnightCountsOnlyToday() {
        val s = run(
            ev(UsageCalculator.RESUMED, "app", "A", day - 30 * min),
            ev(UsageCalculator.PAUSED, "app", "A", day + 15 * min),
        )
        assertEquals(15 * min, s.screenTimeMs)
    }

    @Test fun appStillOpenFromBeforeMidnightCountsUntilNow() {
        val s = run(ev(UsageCalculator.RESUMED, "app", "A", day - 30 * min), now = day + 5 * min)
        assertEquals(5 * min, s.screenTimeMs)
    }

    @Test fun screenOffEndsAnIntervalWithoutPause() {
        val s = run(
            ev(UsageCalculator.SCREEN_INTERACTIVE, "android", null, day + 60 * min),
            ev(UsageCalculator.RESUMED, "app", "A", day + 61 * min),
            ev(UsageCalculator.SCREEN_NON_INTERACTIVE, "android", null, day + 71 * min),
        )
        assertEquals(10 * min, s.screenTimeMs)
    }

    @Test fun laminarIsExcluded() {
        val s = run(
            ev(UsageCalculator.RESUMED, "laminar", "Main", day + 10 * min),
            ev(UsageCalculator.PAUSED, "laminar", "Main", day + 20 * min),
        )
        assertEquals(0L, s.screenTimeMs)
    }

    @Test fun overnightBreakIsCountedFromMidnight() {
        val s = run(
            ev(UsageCalculator.SCREEN_NON_INTERACTIVE, "android", null, day - 90 * min),
            ev(UsageCalculator.SCREEN_INTERACTIVE, "android", null, day + 420 * min),
            ev(UsageCalculator.SCREEN_NON_INTERACTIVE, "android", null, day + 430 * min),
            ev(UsageCalculator.SCREEN_INTERACTIVE, "android", null, day + 500 * min),
        )
        assertEquals(420 * min, s.longestBreakMs)
    }

    @Test fun shutdownCountsAsABreak() {
        val s = run(
            ev(UsageCalculator.SCREEN_INTERACTIVE, "android", null, day + 10 * min),
            ev(UsageCalculator.DEVICE_SHUTDOWN, "android", null, day + 100 * min),
            ev(UsageCalculator.DEVICE_STARTUP, "android", null, day + 200 * min),
            ev(UsageCalculator.SCREEN_INTERACTIVE, "android", null, day + 201 * min),
        )
        assertEquals(101 * min, s.longestBreakMs)
    }

    @Test fun unlocksCountKeyguardDismissalsSinceMidnight() {
        val s = run(
            ev(UsageCalculator.KEYGUARD_HIDDEN, "android", null, day - 10 * min),   // yesterday
            ev(UsageCalculator.SCREEN_INTERACTIVE, "android", null, day + 60 * min),
            ev(UsageCalculator.KEYGUARD_HIDDEN, "android", null, day + 60 * min),
            ev(UsageCalculator.SCREEN_NON_INTERACTIVE, "android", null, day + 70 * min),
            ev(UsageCalculator.SCREEN_INTERACTIVE, "android", null, day + 80 * min), // woke, not unlocked
            ev(UsageCalculator.SCREEN_NON_INTERACTIVE, "android", null, day + 81 * min),
            ev(UsageCalculator.SCREEN_INTERACTIVE, "android", null, day + 90 * min),
            ev(UsageCalculator.KEYGUARD_HIDDEN, "android", null, day + 90 * min),
        )
        assertEquals(2, s.unlocks)
    }

    @Test fun opensCountComingToTheFront() {
        fun r(pkg: String, at: Long, cls: String = "A") = ev(UsageCalculator.RESUMED, pkg, cls, at)
        val opens = UsageCalculator.opens(listOf(
            r("app", day - 5 * min),                 // yesterday, still open at midnight
            r("app", day + 1 * min, "B"),            // its own second screen
            r("laminar", day + 2 * min),
            r("app", day + 3 * min),                 // 1
            r("com.android.permissioncontroller", day + 4 * min),
            r("app", day + 5 * min),                 // back from a permission dialog
            r("other", day + 6 * min),               // other: 1
            ev(UsageCalculator.SCREEN_NON_INTERACTIVE, "android", null, day + 7 * min),
            r("other", day + 9 * min),               // unlocked back into it
            r("app", day + 10 * min),                // 2
        ), day, setOf("laminar"))
        assertEquals(mapOf("app" to 2, "other" to 1), opens.groupingBy { it.pkg }.eachCount())
    }

    @Test fun unlocksWithoutLockScreenCountScreenOns() {
        val s = run(
            ev(UsageCalculator.SCREEN_INTERACTIVE, "android", null, day + 60 * min),
            ev(UsageCalculator.SCREEN_NON_INTERACTIVE, "android", null, day + 70 * min),
            ev(UsageCalculator.SCREEN_INTERACTIVE, "android", null, day + 80 * min),
        )
        assertEquals(2, s.unlocks)
    }
}
