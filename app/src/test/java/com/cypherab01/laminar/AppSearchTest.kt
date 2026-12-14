package com.cypherab01.laminar

import com.cypherab01.laminar.data.SuggestionRepository
import com.cypherab01.laminar.ui.RANK_IN_ORDER
import com.cypherab01.laminar.ui.RANK_INITIALS
import com.cypherab01.laminar.ui.RANK_TYPO
import com.cypherab01.laminar.ui.RANK_WORD
import com.cypherab01.laminar.ui.matchApp
import com.cypherab01.laminar.ui.matchRank
import com.cypherab01.laminar.ui.typoDistance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppSearchTest {
    @Test fun lettersInOrder() {
        assertEquals(RANK_IN_ORDER, matchRank("Facebook", "fce"))
        assertEquals(listOf(0, 2, 3), matchApp("Facebook", "fce")!!.highlight)
        assertEquals(RANK_INITIALS, matchRank("YouTube Music", "ytm")) // YouTube is two words (camel case)
        assertEquals(RANK_IN_ORDER, matchRank("Telegram", "tgm"))
    }

    @Test fun lettersInOrderMustStartAWordAndStayClose() {
        assertNull(matchRank("Facebook", "ceo"))          // doesn't start a word
        assertNull(matchRank("Files by Google", "fbe"))   // f…b…e spread over 11 letters
    }

    @Test fun camelCaseWords() {
        assertEquals(RANK_WORD, matchRank("WhatsApp", "app"))
        assertEquals(RANK_INITIALS, matchRank("WhatsApp", "wa"))
    }

    @Test fun oneTypo() {
        assertEquals(RANK_TYPO, matchRank("YouTube", "yuotube"))   // swapped
        assertEquals(RANK_IN_ORDER, matchRank("WhatsApp", "whtsapp")) // letters in order wins over the typo
        assertEquals(RANK_TYPO, matchRank("Instagram", "instagarm"))
        assertEquals(RANK_TYPO, matchRank("Calculator", "calcualtor"))
        assertEquals(RANK_IN_ORDER, matchRank("Spotify", "spotfy"))      // a missing letter is still "in order"
    }

    @Test fun typoNeedsRightFirstLetterAndFourLetters() {
        assertNull(matchRank("Facebook", "gacebook"))
        assertNull(matchRank("Maps", "mpa"))
        assertNull(matchRank("Gmail", "game"))
    }

    @Test fun exactOnlyForPickers() {
        assertNull(matchRank("Facebook", "fce", fuzzy = false))
        assertEquals(0, matchRank("Facebook", "fac", fuzzy = false))
    }

    @Test fun distance() {
        assertEquals(1, typoDistance("yuotube", "youtube"))
        assertEquals(2, typoDistance("game", "gmai"))
        assertEquals(0, typoDistance("abc", "abc"))
    }

    @Test fun parsesSuggestionsDroppingTheQuery() {
        val body = """["face",["face","facebook","Facebook","face id","faceapp","facetime"]]"""
        assertEquals(listOf("facebook", "face id", "faceapp", "facetime"), SuggestionRepository.parseSuggestions(body, "Face"))
        assertEquals(emptyList<String>(), SuggestionRepository.parseSuggestions("<html>", "x"))
    }
}
