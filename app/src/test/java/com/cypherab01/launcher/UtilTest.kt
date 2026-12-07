package com.cypherab01.launcher

import com.cypherab01.launcher.util.Format
import com.cypherab01.launcher.util.NepaliDate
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
        assertEquals(0, com.cypherab01.launcher.ui.matchRank("YouTube", "you"))
        assertEquals(1, com.cypherab01.launcher.ui.matchRank("Google Maps", "ma"))
        assertEquals(2, com.cypherab01.launcher.ui.matchRank("Instagram", "gram"))
        assertEquals(3, com.cypherab01.launcher.ui.matchRank("Google Maps", "gm"))
        assertNull(com.cypherab01.launcher.ui.matchRank("Camera", "xyz"))
    }
}

class AppIndexTest {
    @Test fun lettersAreUppercaseOrHash() {
        assertEquals('Y', com.cypherab01.launcher.ui.apps.AppIndex.letterOf("youtube"))
        assertEquals('#', com.cypherab01.launcher.ui.apps.AppIndex.letterOf("9GAG"))
        assertEquals('#', com.cypherab01.launcher.ui.apps.AppIndex.letterOf("खबर"))
    }
}
