package com.cypherab01.laminar

import com.cypherab01.laminar.data.Background
import com.cypherab01.laminar.data.BackgroundStyle
import com.cypherab01.laminar.data.GENERATED_COUNT
import com.cypherab01.laminar.data.BackgroundFilter
import com.cypherab01.laminar.ui.theme.CURATED_COUNT
import com.cypherab01.laminar.ui.theme.CURATED_GENERATED
import com.cypherab01.laminar.ui.theme.CURATED_INDICES
import com.cypherab01.laminar.ui.theme.computeCuratedIndices
import com.cypherab01.laminar.ui.theme.dailyBackground
import com.cypherab01.laminar.ui.theme.fits
import com.cypherab01.laminar.ui.theme.galleryFor
import com.cypherab01.laminar.ui.theme.generatedPalette
import com.cypherab01.laminar.ui.theme.traitDistance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundTest {
    @Test fun idsRoundTrip() {
        listOf(Background.DEFAULT, Background.SYSTEM, Background.Preset(BackgroundStyle.SAGE), Background.Generated(0),
            Background.Generated(GENERATED_COUNT - 1)).forEach { assertEquals(it, Background.fromId(it.id)) }
    }

    @Test fun unknownOrOutOfRangeFallsBackToDefault() {
        assertEquals(Background.DEFAULT, Background.fromId(null))
        assertEquals(Background.DEFAULT, Background.fromId("gen:x"))
        assertEquals(Background.DEFAULT, Background.fromId("gen:$GENERATED_COUNT"))
        assertEquals(Background.DEFAULT, Background.fromId("gen:-1"))
    }

    @Test fun curatedIsFullAndClearlyDifferent() {
        val curated = CURATED_GENERATED
        assertEquals(CURATED_COUNT, curated.size)
        curated.forEachIndexed { i, (_, a) ->
            curated.drop(i + 1).forEach { (_, b) -> assertTrue(traitDistance(a, b) >= 1f) }
        }
    }

    @Test fun bakedCuratedMatchesTheRecipe() = assertEquals(computeCuratedIndices(), CURATED_INDICES)

    @Test fun lightAndDarkShareTraits() {
        (0 until 200).forEach { i ->
            assertEquals(generatedPalette(i, dark = true).traits, generatedPalette(i, dark = false).traits)
        }
    }

    @Test fun galleryFilters() {
        val all = galleryFor(BackgroundFilter.ALL)
        assertEquals(Background.PRESETS.size + CURATED_COUNT, all.size)
        assertTrue(Background.SYSTEM in all)
        BackgroundFilter.entries.filter { it != BackgroundFilter.ALL }.forEach { f ->
            val some = galleryFor(f)
            assertTrue("$f is empty", some.isNotEmpty())
            assertTrue(Background.SYSTEM !in some)
            assertTrue(all.containsAll(some))
        }
    }

    @Test fun dailyChangesEveryDayAndIsStable() {
        val days = (20_000L until 20_060L).map { Background.daily(it) }
        assertEquals(days, (20_000L until 20_060L).map { Background.daily(it) })
        days.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
        days.forEach { assertTrue(it.index in 0 until GENERATED_COUNT) }
    }

    @Test fun dailyStaysInItsCategory() {
        val range = 20_000L until 20_365L
        assertEquals(range.map { Background.daily(it) }, range.map { dailyBackground(it, BackgroundFilter.ALL) })
        BackgroundFilter.entries.forEach { f ->
            val days = range.map { dailyBackground(it, f) }
            assertEquals(days, range.map { dailyBackground(it, f) })
            days.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
            days.forEach { assertTrue("$it isn't $f", generatedPalette((it as Background.Generated).index, dark = true).traits!!.fits(f)) }
        }
    }

    @Test fun categoryIdsRoundTrip() {
        BackgroundFilter.entries.forEach { assertEquals(it, BackgroundFilter.fromId(it.id)) }
        assertEquals(BackgroundFilter.ALL, BackgroundFilter.fromId(null))
    }

    @Test fun generatedIsDeterministicAndVaried() {
        assertEquals(generatedPalette(42, dark = true), generatedPalette(42, dark = true))
        val bases = (0 until 50).map { generatedPalette(it, dark = true).base }.toSet()
        assertTrue("expected variety, got ${bases.size}", bases.size > 40)
    }

    @Test fun generatedStaysDarkInDarkModeAndLightInLightMode() {
        (0 until 300).forEach { i ->
            val dark = generatedPalette(i, dark = true)
            val light = generatedPalette(i, dark = false)
            assertTrue("base too bright in #$i: ${dark.base}", dark.base.luminance() < 0.08f)
            assertTrue("base too dark in #$i", light.base.luminance() > 0.75f)
            dark.blobs.forEach { assertTrue("blob too bright in #$i", it.color.luminance() < 0.41f) }
            light.blobs.forEach { assertTrue("blob too dark in #$i", it.color.luminance() > 0.67f) }
        }
    }

    private fun androidx.compose.ui.graphics.Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue
}
