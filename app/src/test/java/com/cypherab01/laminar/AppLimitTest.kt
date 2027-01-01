package com.cypherab01.laminar

import com.cypherab01.laminar.data.AppLimit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLimitTest {
    private val day = 20_000L

    @Test fun newAndLowerLimitsCountAtOnce() {
        assertEquals(AppLimit(10), AppLimit.change(null, 10, day))
        assertEquals(3, AppLimit.change(AppLimit(10), 3, day)!!.on(day))
    }

    @Test fun raisingOrRemovingWaitsForTomorrow() {
        val raised = AppLimit.change(AppLimit(5), 20, day)!!
        assertEquals(5, raised.on(day))
        assertEquals(20, raised.pendingOn(day))
        assertEquals(20, raised.on(day + 1))
        assertNull(raised.pendingOn(day + 1))
        val removed = AppLimit.change(AppLimit(5), 0, day)!!
        assertEquals(5, removed.on(day))
        assertEquals(0, removed.on(day + 1))
    }

    @Test fun askingAgainDoesNotSkipTheWait() {
        val twice = AppLimit.change(AppLimit.change(AppLimit(5), 20, day), 50, day)!!
        assertEquals(5, twice.on(day))
        assertEquals(50, twice.on(day + 1))
        // Picking today's number again calls the change off.
        assertEquals(AppLimit(5), AppLimit.change(twice, 5, day))
    }

    @Test fun encodeRoundTrip() {
        val limits = mapOf("com.a" to AppLimit(3), "com.b" to AppLimit(5, 0, day + 1))
        assertEquals(limits, AppLimit.decode(AppLimit.encode(limits)))
        assertEquals(emptyMap<String, AppLimit>(), AppLimit.decode(null))
        assertEquals(emptyMap<String, AppLimit>(), AppLimit.decode("junk|=4|x=y"))
    }
}
