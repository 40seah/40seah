package app.fortyseah.zmanim

import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.degreesClock
import app.fortyseah.testing.startingClock
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ZmanimTableTest {
    @Test
    fun theStartingTimesAreUnchangedByThisRelease() {
        // Rabbeinu Tam's 72 minutes and candles 18 minutes before sunset.
        // A change here changes every phone that never set them: say so in the pull request, with its source.
        assertEquals(TimeRules(TwilightRule.MinutesAfterSunset(72), 18), ZmanimTable.timeRules(TimeRules()) { null })
    }

    @Test
    fun theTableKeepsThePresetsDawn() {
        val base = TimeRules(dawn = Dawn.DEGREES_19_8)
        assertEquals(Dawn.DEGREES_19_8, ZmanimTable.timeRules(base) { null }.dawn)
    }

    @Test
    fun onlyAChangedTimeHasARow() {
        val changed = degreesClock.rules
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
        assertEquals(emptyList(), ZmanimTable.shitos(dawn, emptyList()))
        // A shita this version does not know is skipped; the rest keep the luach's order.
        val stored = listOf("72-minutes", "1-degree", "16.1-degrees")
        assertEquals(dawn.shitos.take(2), ZmanimTable.shitos(dawn, stored))
        assertEquals(dawn, ZmanimTable.zmanOf(ZmanimTable.key(dawn)))
        assertEquals(CalendarTime.NIGHTFALL, CalendarTime.of("zman.nightfall"))
        assertNull(CalendarTime.of(ZmanimTable.key(dawn)))
        assertEquals("zman.dawn", ZmanimTable.key(dawn))
    }

    @Test
    fun eachCalendarTimeSaysHowItIsMeasured() {
        val rules = TimeRules(TwilightRule.DegreesBelowHorizon(8.5), 40)
        assertEquals(Measure.Degrees(8.5), CalendarTime.NIGHTFALL.measure(rules))
        assertEquals(Measure.Minutes(40.0), CalendarTime.CANDLE_LIGHTING.measure(rules))
        assertEquals(Measure.Minutes(72.0), CalendarTime.NIGHTFALL.measure(TimeRules()))
    }

    @Test
    fun eachShitaSaysHowItIsMeasured() {
        val dawns =
            listOf(Measure.Degrees(16.1), Measure.Minutes(72.0), Measure.Minutes(90.0), Measure.SeasonalMinutes(72.0))
        val hours = listOf(dawns[1], dawns[0], dawns[3]).map(Measure::MagenAvraham) + Measure.By(Authority.GRA)
        val chametz = hours - hours[2]
        val measures =
            mapOf(
                LuachZman.DAWN to dawns,
                LuachZman.MISHEYAKIR to listOf(11.5, 11.0, 10.2, 7.65).map(Measure::Degrees),
                LuachZman.LATEST_SHEMA to hours,
                LuachZman.LATEST_SHACHARIS to hours,
                LuachZman.LATEST_EATING_CHAMETZ to chametz,
                LuachZman.LATEST_BURNING_CHAMETZ to chametz,
                LuachZman.MIDDAY to listOf(null),
                LuachZman.MINCHA_GEDOLAH to
                    listOf(
                        Measure.By(Authority.GRA),
                        Measure.AfterMidday(30.0),
                        Measure.LaterOf(Measure.AfterMidday(30.0), Measure.By(Authority.GRA)),
                    ),
                LuachZman.MINCHA_KETANAH to listOf(Measure.By(Authority.GRA), hours[0]),
                LuachZman.PLAG_HAMINCHA to listOf(Measure.By(Authority.GRA), hours[0]),
                LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS to listOf(Measure.Minutes(58.5), null),
                LuachZman.MIDNIGHT to listOf(null),
                LuachZman.EARLIEST_KIDDUSH_LEVANA to listOf(7, 3).map(Measure::AfterMolad),
                LuachZman.LATEST_KIDDUSH_LEVANA to listOf(null, Measure.AfterMolad(15)),
            )
        assertEquals(measures, LuachZman.entries.associateWith { zman -> zman.shitos.map { it.measure } })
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

    @Test
    fun kiddushLevanaBeginsAtNightfallAndEndsAtDawnWhenItsTimeIsByDay() {
        val ends = listOf(LuachZman.EARLIEST_KIDDUSH_LEVANA, LuachZman.LATEST_KIDDUSH_LEVANA)
        // In June the sun gives London no dawn, and the calendar's own stands in for it.
        for (place in listOf(brooklyn, london)) {
            val times =
                List(90) { LocalDate(2027, 4, 15).plusDays(it) }.flatMap { date ->
                    val day = startingClock.boundaries(date, place)
                    startingClock.luach(date, place, ends.associateWith { it.shitos }).map { it to day }
                }
            assertTrue(times.none { (time, day) -> time.exact!! > day.dawn && time.exact < day.nightfall }, "$times")
            assertTrue(times.any { (time, day) -> time.zman == ends[0] && time.exact == day.nightfall })
            assertTrue(times.any { (time, day) -> time.zman == ends[1] && time.exact == day.dawn })
        }
    }
}
