package app.fortyseah.zmanim

import app.fortyseah.testing.chabadClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ZmanimTableTest {
    @Test
    fun theStartingTimesAreUnchangedByThisRelease() {
        // Rabbeinu Tam's 72 minutes and candles 18 minutes before sunset; dawn at 16.1° and chatzos on the page.
        // A change here changes every phone that never set them: say so in the pull request, with its source.
        assertEquals(TimeRules(TwilightRule.MinutesAfterSunset(72), 18), ZmanimTable.timeRules(TimeRules()) { null })
        assertEquals(listOf("16.1-degrees"), LuachZman.DAWN.starting.map { it.key })
        assertEquals(listOf("chatzos"), LuachZman.MIDDAY.starting.map { it.key })
    }

    @Test
    fun theTableKeepsThePresetsDawn() {
        val base = TimeRules(dawn = Dawn.DEGREES_19_8)
        assertEquals(Dawn.DEGREES_19_8, ZmanimTable.timeRules(base) { null }.dawn)
    }

    @Test
    fun onlyAChangedTimeHasARow() {
        val changed = TimeRules(TwilightRule.DegreesBelowHorizon(8.5), 18)
        val candles = TimeRules(candleLightingMinutes = 40)
        val rows = ZmanimTable.rows(changed, TimeRules())
        assertEquals(mapOf(CalendarTime.NIGHTFALL.key to "degrees:8.5", CalendarTime.CANDLE_LIGHTING.key to null), rows)
        // Over each minhag's times, hers read back, and the minhag's own have no row.
        listOf(TimeRules(), chabadClock.rules).forEach { base ->
            assertEquals(setOf(null), ZmanimTable.rows(base, base).values.toSet())
            listOf(TimeRules(), changed, candles).map { it.copy(dawn = base.dawn, havdalah = base.havdalah) }.forEach {
                assertEquals(it, ZmanimTable.timeRules(base, stored = ZmanimTable.rows(it, base)::get))
            }
        }
    }

    @Test
    fun aRowThisVersionCannotReadIsTheStartingValue() {
        val bad = mapOf(CalendarTime.NIGHTFALL.key to "minutes:abc", CalendarTime.CANDLE_LIGHTING.key to "91")
        assertEquals(TimeRules(), ZmanimTable.timeRules(TimeRules(), stored = bad::get))
    }

    @Test
    fun aLuachRowHoldsTheShitosThatAreOn() {
        val dawn = LuachZman.DAWN
        assertEquals(dawn.starting, ZmanimTable.shitos(dawn, null))
        assertNull(ZmanimTable.row(dawn, dawn.starting))
        assertEquals(emptyList(), ZmanimTable.row(dawn, emptyList()))
        assertEquals(emptyList(), ZmanimTable.shitos(dawn, emptyList()))
        val both = ZmanimTable.row(dawn, dawn.shitos)
        assertEquals(listOf("16.1-degrees", "72-minutes"), both)
        // A shita this version does not know is skipped; the rest keep the luach's order.
        assertEquals(dawn.shitos, ZmanimTable.shitos(dawn, listOf("72-minutes", "19.8-degrees", "16.1-degrees")))
        assertEquals(dawn, ZmanimTable.zmanOf(ZmanimTable.key(dawn)))
        assertEquals(CalendarTime.NIGHTFALL, CalendarTime.of("zman.nightfall"))
        assertNull(CalendarTime.of(ZmanimTable.key(dawn)))
        assertEquals("zman.dawn", ZmanimTable.key(dawn))
    }

    @Test
    fun eachCalendarTimeSaysHowItIsMeasured() {
        val rules = TimeRules(TwilightRule.DegreesBelowHorizon(8.5), 40)
        assertEquals(Measure.Degrees(8.5), CalendarTime.NIGHTFALL.measure(rules))
        assertEquals(Measure.Minutes(40), CalendarTime.CANDLE_LIGHTING.measure(rules))
        assertEquals(Measure.Minutes(72), CalendarTime.NIGHTFALL.measure(TimeRules()))
    }

    @Test
    fun eachShitaSaysHowItIsMeasured() {
        assertEquals(
            listOf(Measure.Degrees(16.1), Measure.Minutes(72)),
            LuachZman.DAWN.shitos.map { it.measure },
        )
        assertNull(
            LuachZman.MIDDAY.shitos
                .single()
                .measure,
        )
        LuachZman.entries.forEach { zman ->
            assertEquals(
                zman.shitos.size,
                zman.shitos
                    .map { it.key }
                    .toSet()
                    .size,
                zman.key,
            )
        }
    }
}
