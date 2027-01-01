package com.cypherab01.laminar

import com.cypherab01.laminar.data.AppOpen
import com.cypherab01.laminar.data.AppPredictor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class AppPredictorTest {
    // A Friday; the days before it are weekdays back to Monday.
    private fun at(daysAgo: Long, hour: Int, minute: Int = 0) =
        LocalDateTime.of(2027, 1, 8, hour, minute).minusDays(daysAgo).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun rank(opens: List<AppOpen>, now: Long) = AppPredictor.rank(opens.sortedBy { it.at }, now, ZoneOffset.UTC)

    @Test fun timeOfDayDecides() {
        val opens = (1L..4L).flatMap { listOf(AppOpen("news", at(it, 8)), AppOpen("video", at(it, 21)), AppOpen("other", at(it, 23))) }
        assertEquals("news", rank(opens, at(0, 8, 15)).first())
        assertEquals("video", rank(opens, at(0, 21, 10)).first())
    }

    @Test fun habitChainBeatsPlainFrequency() {
        // At this hour both are used equally, but maps always follows the taxi app.
        val opens = (1L..3L).flatMap {
            listOf(AppOpen("chat", at(it, 9)), AppOpen("taxi", at(it, 10)), AppOpen("maps", at(it, 10, 2)))
        } + AppOpen("taxi", at(0, 9, 30))
        assertEquals("maps", rank(opens, at(0, 9, 31)).first())
    }

    @Test fun theAppJustLeftIsNotSuggested() {
        val ranked = rank(listOf(AppOpen("a", at(1, 9)), AppOpen("b", at(0, 9))), at(0, 9, 5))
        assertEquals(listOf("a"), ranked)
        assertTrue(rank(emptyList(), at(0, 9)).isEmpty())
    }
}
