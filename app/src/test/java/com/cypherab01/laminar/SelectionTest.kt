package com.cypherab01.laminar

import com.cypherab01.laminar.data.reselectCells
import org.junit.Assert.assertEquals
import org.junit.Test

/** Choosing home apps at once: strings stand in for slots ("btn:" = widget button, never touched). */
class SelectionTest {
    private val managed: (String) -> Boolean = { !it.startsWith("btn:") }

    @Test fun freshDefaultFillsAroundButtons() {
        // Wi-Fi bottom-left, Lock bottom-right of a 4-wide grid; apps fill the gaps, then the row above.
        val cells = reselectCells(mapOf(0 to "btn:wifi", 3 to "btn:lock"), listOf("yt", "wa", "settings", "gallery"),
            managed, 32, 32)
        assertEquals(mapOf(0 to "btn:wifi", 1 to "yt", 2 to "wa", 3 to "btn:lock", 4 to "settings", 5 to "gallery"), cells)
    }

    @Test fun keptAppsStayNewOnesFillGaps() {
        val cells = reselectCells(mapOf(0 to "btn:wifi", 1 to "a", 2 to "b", 5 to "c"), listOf("c", "d", "a"),
            managed, 8, 32)
        // b left (cell 2 frees up), a and c stay, d takes the first free cell.
        assertEquals(mapOf(0 to "btn:wifi", 1 to "a", 2 to "d", 5 to "c"), cells)
    }

    @Test fun overflowGoesPastVisibleCells() {
        val cells = reselectCells(mapOf(0 to "btn:x"), listOf("a", "b"), managed, 2, 4)
        assertEquals(mapOf(0 to "btn:x", 1 to "a", 2 to "b"), cells)
    }
}
