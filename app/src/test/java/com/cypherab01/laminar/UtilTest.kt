package com.cypherab01.laminar

import com.cypherab01.laminar.util.Format
import com.cypherab01.laminar.util.NepaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class NepaliDateTest {
    @Test fun anchorIsFirstDayOf2070() =
        assertEquals(NepaliDate.Bs(2070, 1, 1), NepaliDate.fromGregorian(LocalDate.of(2013, 4, 14)))

    @Test fun newYear2081() =
        assertEquals(NepaliDate.Bs(2081, 1, 1), NepaliDate.fromGregorian(LocalDate.of(2024, 4, 13)))

    @Test fun newYear2082() =
        assertEquals(NepaliDate.Bs(2082, 1, 1), NepaliDate.fromGregorian(LocalDate.of(2025, 4, 14)))

    @Test fun mangsir2083() =
        assertEquals(NepaliDate.Bs(2083, 8, 21), NepaliDate.fromGregorian(LocalDate.of(2026, 12, 7)))

    @Test fun shortLabelUsesDevanagari() =
        assertEquals("मङ्सिर २१", NepaliDate.shortLabel(LocalDate.of(2026, 12, 7)))

    @Test fun latinLabel() = assertEquals("Mangsir 21", NepaliDate.latinLabel(LocalDate.of(2026, 12, 7)))

    @Test fun latinLabelPadsDay() = assertEquals("Poush 01", NepaliDate.latinLabel(LocalDate.of(2026, 12, 16)))

    @Test fun outOfRangeIsNull() = assertNull(NepaliDate.fromGregorian(LocalDate.of(2010, 1, 1)))
}

class FormatTest {
    @Test fun durations() {
        assertEquals("1h 30m", Format.duration(90 * 60_000L))
        assertEquals("51m", Format.duration(51 * 60_000L))
        assertEquals("0m", Format.duration(10_000L))
    }

    @Test fun relative() {
        val now = 1_000_000_000L
        assertEquals("in 27m", Format.relative(now + 27 * 60_000L, now + 90 * 60_000L, now))
        assertEquals("now", Format.relative(now - 1, now + 1, now))
        assertNull(Format.relative(now + 5 * 60 * 60_000L, now + 6 * 60 * 60_000L, now))
    }
}

class SearchRankTest {
    @Test fun prefixBeatsWordPrefixBeatsSubstring() {
        assertEquals(0, com.cypherab01.laminar.ui.matchRank("YouTube", "you"))
        assertEquals(1, com.cypherab01.laminar.ui.matchRank("Google Maps", "ma"))
        assertEquals(2, com.cypherab01.laminar.ui.matchRank("Instagram", "gram"))
        assertEquals(3, com.cypherab01.laminar.ui.matchRank("Google Maps", "gm"))
        assertNull(com.cypherab01.laminar.ui.matchRank("Camera", "xyz"))
    }
}

class GlanceFormatTest {
    private val utc = java.time.ZoneOffset.UTC
    private val now = java.time.LocalDateTime.of(2026, 12, 8, 22, 0).toInstant(utc).toEpochMilli()
    private val hour = 60 * 60_000L

    @Test fun alarmWithin12hShowsCountdown() =
        assertEquals("in 8h 30m", com.cypherab01.laminar.util.Format.alarmCaption(now + 8 * hour + 30 * 60_000L, now, utc))

    @Test fun alarmLaterShowsDay() {
        assertEquals("Tomorrow", com.cypherab01.laminar.util.Format.alarmCaption(now + 20 * hour, now, utc))
        assertEquals("Friday", com.cypherab01.laminar.util.Format.alarmCaption(now + 70 * hour, now, utc))
    }

    @Test fun zoneDifference() {
        val ktm = java.time.ZoneId.of("Asia/Kathmandu")
        assertEquals("Same time", com.cypherab01.laminar.util.Format.zoneDifference(ktm, now, ktm))
        assertEquals("−5h 45m", com.cypherab01.laminar.util.Format.zoneDifference(utc, now, ktm))
        assertEquals("+1h", com.cypherab01.laminar.util.Format.zoneDifference(java.time.ZoneId.of("Europe/Berlin"), now, utc))
    }
}

class AzLetterTest {
    @Test fun lettersAreUppercaseOrHash() {
        assertEquals('Y', com.cypherab01.laminar.data.azLetter("youtube"))
        assertEquals('#', com.cypherab01.laminar.data.azLetter("9GAG"))
        assertEquals('#', com.cypherab01.laminar.data.azLetter("खबर"))
    }
}

class PlacementTest {
    private val lock = com.cypherab01.laminar.data.Slot.Action(com.cypherab01.laminar.data.QuickAction.LOCK)
    private val wifi = com.cypherab01.laminar.data.Slot.Action(com.cypherab01.laminar.data.QuickAction.WIFI)
    private val torch = com.cypherab01.laminar.data.Slot.Action(com.cypherab01.laminar.data.QuickAction.FLASHLIGHT)

    @Test fun insertShiftsOthers() =
        assertEquals(listOf(lock, torch, wifi), com.cypherab01.laminar.data.placeItem(listOf(lock, wifi), torch, 1, 6))

    @Test fun existingItemMoves() =
        assertEquals(listOf(wifi, torch, lock), com.cypherab01.laminar.data.placeItem(listOf(lock, wifi, torch), lock, 5, 6))

    @Test fun fullZoneRejectsNewItem() =
        assertNull(com.cypherab01.laminar.data.placeItem(listOf(lock, wifi), torch, 0, 2))

    @Test fun dockSpreadsIndexAcrossWidth() {
        val area = androidx.compose.ui.geometry.Rect(0f, 0f, 300f, 80f)
        fun at(x: Float) = com.cypherab01.laminar.ui.home.gridIndexAt(
            androidx.compose.ui.geometry.Offset(x, 40f), area, listOf(lock, wifi), torch, 6, 6, 80f, spread = true)
        // 3 items once dropped → thirds of the bar.
        assertEquals(0, at(50f)); assertEquals(1, at(150f)); assertEquals(2, at(290f))
    }

    private val data = com.cypherab01.laminar.data.Slot.Action(com.cypherab01.laminar.data.QuickAction.MOBILE_DATA)

    @Test fun itemCanGoInAnyEmptyCell() {
        // Bottom row has only cell 0; dropping into cell 13 (4th row up, 2nd column) just works.
        val out = com.cypherab01.laminar.data.placeInCell(mapOf(0 to lock), wifi, 13, 16)
        assertEquals(mapOf(0 to lock, 13 to wifi), out)
    }

    @Test fun movingOntoAnItemSwapsWithIt() {
        val out = com.cypherab01.laminar.data.placeInCell(mapOf(0 to lock, 5 to wifi), lock, 5, 16)
        assertEquals(mapOf(5 to lock, 0 to wifi), out)
    }

    @Test fun newItemPushesOccupantToNearestFreeCell() {
        val out = com.cypherab01.laminar.data.placeInCell(mapOf(0 to lock, 1 to wifi), torch, 0, 8)
        // Cell 1 is taken, so lock moves to cell 4 (directly above), the nearest free one.
        assertEquals(mapOf(0 to torch, 1 to wifi, 4 to lock), out)
    }

    @Test fun fullGridRejectsNewItemOnTaken() =
        assertNull(com.cypherab01.laminar.data.placeInCell(mapOf(0 to lock, 1 to wifi), torch, 0, 2))

    @Test fun cellHitTestCountsFromTheBottom() {
        val area = androidx.compose.ui.geometry.Rect(0f, 0f, 400f, 1000f)
        fun at(x: Float, y: Float) = com.cypherab01.laminar.ui.home.homeCellAt(
            androidx.compose.ui.geometry.Offset(x, y), area, 4, 4, 100f, emptyMap(), data)
        // 4 rows at the bottom: y 600–1000. Bottom-left = cell 0, top-right = cell 15.
        assertEquals(0, at(10f, 990f))
        assertEquals(15, at(390f, 610f))
        assertNull(at(10f, 500f)) // above the grid
    }

    @Test fun oldListLayoutKeepsScreenPositions() {
        // 5 items used to render as rows [a b c d] / [e] bottom-aligned: e bottom-left, a–d above.
        val bright = com.cypherab01.laminar.data.Slot.Action(com.cypherab01.laminar.data.QuickAction.AUTO_BRIGHTNESS)
        val out = com.cypherab01.laminar.data.listToCells(listOf(lock, wifi, torch, data, bright))
        assertEquals(mapOf(4 to lock, 5 to wifi, 6 to torch, 7 to data, 0 to bright), out)
    }

    @Test fun cellHitTestUsesColumnCount() {
        val area = androidx.compose.ui.geometry.Rect(0f, 0f, 700f, 1000f)
        val cell = com.cypherab01.laminar.ui.home.homeCellAt(
            androidx.compose.ui.geometry.Offset(690f, 610f), area, 4, 7, 100f, emptyMap(), data)
        assertEquals(27, cell) // top-right of a 7 × 4 grid
    }

    @Test fun widerGridKeepsRowAndColumn() {
        // 4 wide: lock bottom-left (0), wifi one row up, 3rd column (6).
        val out = com.cypherab01.laminar.data.reflowCells(mapOf(0 to lock, 6 to wifi), 4, 6)
        assertEquals(mapOf(0 to lock, 8 to wifi), out)
    }

    @Test fun narrowerGridRepacksInReadingOrder() {
        // 6 wide, one row: lock torch _ _ _ wifi → 4 wide keeps the order and closes the gap:
        // rows [lock torch wifi] read top-left first, bottom-aligned → one row of 3.
        val out = com.cypherab01.laminar.data.reflowCells(mapOf(0 to lock, 1 to torch, 5 to wifi), 6, 4)
        assertEquals(mapOf(0 to lock, 1 to torch, 2 to wifi), out)
    }

    @Test fun narrowerGridKeepsTopRowsOnTop() {
        // 5 wide: data on the row above, lock wifi torch bright in the bottom row (cells 0–3).
        val bright = com.cypherab01.laminar.data.Slot.Action(com.cypherab01.laminar.data.QuickAction.AUTO_BRIGHTNESS)
        val out = com.cypherab01.laminar.data.reflowCells(mapOf(5 to data, 0 to lock, 1 to wifi, 2 to torch, 3 to bright), 5, 4)
        // Reading order: data, lock, wifi, torch, bright → [data lock wifi torch] / [bright].
        assertEquals(mapOf(4 to data, 5 to lock, 6 to wifi, 7 to torch, 0 to bright), out)
    }

    @Test fun narrowerGridRejectsWhenAppsDoNotFit() {
        val many = (0 until 33).associateWith { com.cypherab01.laminar.data.Slot.Action(com.cypherab01.laminar.data.QuickAction.LOCK) }
        assertNull(com.cypherab01.laminar.data.reflowCells(many, 5, 4))
    }
}

class SearchRevealTest {
    private fun open(p: Float, v: Float) = com.cypherab01.laminar.ui.search.shouldOpenSearch(p, v)

    @Test fun slowReleasePastMidOpens() = org.junit.Assert.assertTrue(open(0.6f, 0f))
    @Test fun slowReleaseNearStartCloses() = org.junit.Assert.assertFalse(open(0.2f, 0f))
    @Test fun upwardFlickOpensFromLow() = org.junit.Assert.assertTrue(open(0.1f, 3f))
    @Test fun downwardFlickClosesFromHigh() = org.junit.Assert.assertFalse(open(0.9f, -3f))
}

class DatePartsTest {
    private val day = LocalDate.of(2026, 12, 7)

    @Test fun adByDefault() =
        assertEquals(Format.DateParts("Monday", "7", "December", "2026", isBs = false), Format.dateParts(day, bs = false))

    @Test fun bikramSambat() =
        assertEquals(Format.DateParts("Monday", "21", "Mangsir", "2083", isBs = true), Format.dateParts(day, bs = true))

    @Test fun bsOutOfRangeFallsBackToAd() =
        assertEquals("2010", Format.dateParts(LocalDate.of(2010, 1, 1), bs = true).year)
}
