package app.fortyseah.engine.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ZmanimTableTest {
    @Test
    fun theStartingTimesAreUnchangedByThisRelease() {
        // Rabbeinu Tam's 72 minutes and candles 18 minutes before sunset; dawn at 16.1° and chatzos on the page.
        // A change here changes every phone that never set them: say so in the pull request, with its source.
        assertEquals(TimeRules(TwilightRule.MinutesAfterSunset(72), 18), ZmanimTable.timeRules { null })
        assertEquals(listOf("16.1-degrees"), LuachZman.DAWN.starting.map { it.key })
        assertEquals(listOf("chatzos"), LuachZman.MIDDAY.starting.map { it.key })
        // The dawn the rules count from is the earlier one, 19.8°, until the rav answers question 26.
        assertEquals(Dawn.DEGREES_19_8, TimeRules().dawn)
    }

    @Test
    fun theTableKeepsThePresetsDawn() {
        val base = TimeRules(dawn = Dawn.DEGREES_16_1)
        assertEquals(Dawn.DEGREES_16_1, ZmanimTable.timeRules(base) { null }.dawn)
    }

    @Test
    fun onlyAChangedTimeHasARow() {
        assertEquals(setOf(null), ZmanimTable.rows(TimeRules()).values.toSet())
        val rules = TimeRules(TwilightRule.DegreesBelowHorizon(8.5), 18)
        val rows = ZmanimTable.rows(rules)
        assertEquals(mapOf(CalendarTime.NIGHTFALL.key to "degrees:8.5", CalendarTime.CANDLE_LIGHTING.key to null), rows)
        assertEquals(rules, ZmanimTable.timeRules(stored = rows::get))
        val candles = TimeRules(candleLightingMinutes = 40)
        assertEquals(candles, ZmanimTable.timeRules(stored = ZmanimTable.rows(candles)::get))
    }

    @Test
    fun aRowThisVersionCannotReadIsTheStartingValue() {
        val bad = mapOf(CalendarTime.NIGHTFALL.key to "minutes:abc", CalendarTime.CANDLE_LIGHTING.key to "91")
        assertEquals(TimeRules(), ZmanimTable.timeRules(stored = bad::get))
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
        assertNull(ZmanimTable.zmanOf("zman.renamed"))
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
