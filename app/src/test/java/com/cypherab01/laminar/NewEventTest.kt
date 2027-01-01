package com.cypherab01.laminar

import com.cypherab01.laminar.data.NewEvent
import com.cypherab01.laminar.util.MonthPage
import com.cypherab01.laminar.util.NepaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

class NewEventTest {
    private val date = LocalDate.of(2027, 1, 1)

    @Test fun allDayIsTheRightDateInUtcAndLocally() {
        for (id in listOf("Asia/Kathmandu", "UTC", "America/Los_Angeles", "Pacific/Auckland", "Pacific/Kiritimati", "Pacific/Pago_Pago")) {
            val zone = ZoneId.of(id)
            val begin = Instant.ofEpochMilli(NewEvent("", date, null, 60).beginMs(zone))
            assertEquals(id, date, begin.atZone(zone).toLocalDate())
            assertEquals(id, date, begin.atZone(ZoneOffset.UTC).toLocalDate())
        }
        assertNull(NewEvent("", date, null, 60).endMs(ZoneOffset.UTC))
    }

    @Test fun timedEventUsesLocalTimeAndMayPassMidnight() {
        val zone = ZoneId.of("Asia/Kathmandu")
        val event = NewEvent("", date, LocalTime.of(23, 0), 120)
        assertEquals(date.atTime(23, 0), Instant.ofEpochMilli(event.beginMs(zone)).atZone(zone).toLocalDateTime())
        assertEquals(date.plusDays(1).atTime(1, 0), Instant.ofEpochMilli(event.endMs(zone)!!).atZone(zone).toLocalDateTime())
    }

    @Test fun bsMonthsFollowOneAnotherWithoutGaps() {
        var page = MonthPage.of(LocalDate.of(2013, 4, 14), bs = true)!!
        var count = 1
        while (true) {
            for (n in 1..page.length) assertEquals(n, NepaliDate.fromGregorian(page.day(n))!!.day)
            val next = MonthPage.of(page.last.plusDays(1), bs = true) ?: break
            assertEquals(page.last.plusDays(1), next.first)
            page = next
            count++
        }
        assertEquals(21 * 12, count)
        assertEquals("Chaitra 2090", page.label)
    }

    @Test fun pagesKnowTheirNameAndFirstWeekday() {
        val bs = MonthPage.of(LocalDate.of(2026, 12, 16), bs = true)!!
        assertEquals("Poush 2083", bs.label)
        assertEquals(LocalDate.of(2026, 12, 16), bs.first)
        assertEquals(3, bs.lead(DayOfWeek.SUNDAY)) // a Wednesday
        val ad = MonthPage.of(date, bs = false)!!
        assertEquals("January 2027", ad.label)
        assertEquals(31, ad.length)
        assertEquals(4, ad.lead(DayOfWeek.MONDAY)) // a Friday
    }
}
