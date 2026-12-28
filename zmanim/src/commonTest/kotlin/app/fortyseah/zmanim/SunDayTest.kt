package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.at
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.degreesClock
import app.fortyseah.testing.startingClock
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** What a day goes by where the sun does not set, rise or go down far enough (ADR 0127). */
class SunDayTest {
    private val june = LocalDate(2026, 6, 21)
    private val december = LocalDate(2026, 12, 21)

    private fun kind(
        date: LocalDate,
        place: Place,
        clock: HalachicClock = degreesClock,
    ) = clock.sunDay(date, place).kind

    @Test
    fun anOrdinaryDayHasTheClocksOwnTimes() {
        val dates = listOf(TestPlaces.brooklyn to june, TestPlaces.tromso to LocalDate(2026, 3, 21))
        for ((place, date) in dates) {
            assertEquals(
                SunDay(SunKind.ORDINARY, KosherZmanim(degreesClock.rules).day(date, place)),
                degreesClock.sunDay(date, place),
            )
        }
    }

    @Test
    fun whereItIsNeverDarkTheNightBeginsAtMidnight() {
        for (place in listOf(TestPlaces.helsinki, TestPlaces.fairbanks)) {
            val day = degreesClock.sunDay(june, place)
            assertEquals(SunKind.NEVER_DARK, day.kind)
            assertEquals(degreesClock.boundaries(june, place).sunset, day.times.sunset)
            assertEquals(midnight(june, place), day.times.nightfall)
            assertEquals(day.times.nightfall, day.times.havdalah)
        }
        // Minutes give a night wherever the sun sets.
        assertEquals(SunKind.ORDINARY, kind(june, TestPlaces.helsinki, startingClock))
    }

    @Test
    fun aHavdalahTheSunDoesNotReachIsAtMidnightThoughNightfallCame() {
        // Helsinki's sun goes 6 degrees down in June, but not 8.5.
        val times = chabadClock.sunDay(june, TestPlaces.helsinki).times
        assertEquals(chabadClock.boundaries(june, TestPlaces.helsinki).nightfall, times.nightfall)
        assertEquals(midnight(june, TestPlaces.helsinki), times.havdalah)
        assertEquals(SunKind.NEVER_DARK, kind(june, TestPlaces.helsinki, chabadClock))
    }

    @Test
    fun whereTheSunNeverSetsTheDayGoesFromDueWestToMidnight() {
        val tromso = TestPlaces.tromso
        for (clock in listOf(degreesClock, startingClock)) {
            val (kind, times) = clock.sunDay(june, tromso)
            assertEquals(SunKind.NEVER_SETS, kind)
            assertEquals(tromso.at("2026-06-21T18:09"), times.sunset?.roundedEarlier())
            assertEquals(times.sunset!! - clock.rules.candleLightingMinutes.minutes, times.candleLighting)
            assertEquals(tromso.at("2026-06-22T00:46"), times.nightfall?.roundedEarlier())
            assertEquals(times.nightfall, times.havdalah)
        }
    }

    @Test
    fun theFirstDayWithoutASunsetIsOneTheSunNeverSetsOn() {
        val first = LocalDate(2026, 5, 18)
        val times = degreesClock.sunDay(first, TestPlaces.tromso).times
        assertNotNull(times.sunrise)
        assertEquals(SunKind.NEVER_SETS, kind(first, TestPlaces.tromso))
        assertTrue(times.sunset!! < times.nightfall!!)
    }

    @Test
    fun aDayInAutumnWithASunriseButNoSunsetIsNotOneTheSunStaysUpOn() {
        // Tromsø's sun rises for the last time on 27 November 2046 by so little that the library has no sunset for it.
        val last = LocalDate(2046, 11, 27)
        val (kind, times) = degreesClock.sunDay(last, TestPlaces.tromso)
        assertNotNull(times.sunrise)
        assertNull(times.sunset)
        assertEquals(SunKind.NEVER_RISES, kind)
        assertTrue(times.nightfall!! < TestPlaces.tromso.at("2046-11-27T16:00"))
    }

    @Test
    fun aSingleNightWithoutASunsetIsOneTheSunNeverSetsOn() {
        // In Kemi the sun stays up on 20 June 2028 alone: it sets the evening before and the evening after.
        val kemi = Place(65.7364, 24.5637, "Europe/Helsinki")
        val dates = LocalDate(2028, 6, 19)..LocalDate(2028, 6, 21)
        val expected = listOf(SunKind.NEVER_DARK, SunKind.NEVER_SETS, SunKind.NEVER_DARK)
        assertEquals(expected, dates.map { kind(it, kemi) })
    }

    @Test
    fun whereTheSunNeverRisesNightfallIsByDegreesAlone() {
        val tromso = TestPlaces.tromso
        val (kind, times) = degreesClock.sunDay(december, tromso)
        assertEquals(SunKind.NEVER_RISES, kind)
        assertEquals(tromso.at("2026-12-21T14:42"), times.nightfall?.roundedEarlier())
        assertNull(times.sunset)
        assertNull(times.candleLighting)
        assertNull(startingClock.sunDay(december, tromso).times.nightfall)
        assertEquals(SunKind.NEVER_RISES, kind(december, tromso, startingClock))
        // Shabbos ends no earlier than nightfall, so it has no end by degrees either.
        val mixed = HalachicClock(startingClock.rules.copy(havdalah = chabadClock.rules.havdalah))
        assertNull(mixed.sunDay(december, tromso).times.havdalah)
    }

    @Test
    fun whereItIsPastNightfallAllDayNoTimeIsGiven() {
        val (kind, times) = degreesClock.sunDay(december, TestPlaces.longyearbyen)
        assertEquals(SunKind.ALWAYS_DARK, kind)
        assertEquals(DayZmanim(december, null, true, null, null, null, null, null), times)
        // By minutes it is dark where the sun does not reach even the first dawn, nearer to the pole.
        assertEquals(SunKind.NEVER_RISES, kind(december, TestPlaces.longyearbyen, startingClock))
        assertEquals(SunKind.ALWAYS_DARK, kind(december, Place(86.0, 15.0, "Europe/Oslo"), startingClock))
    }

    @Test
    fun aDayEndsAfterItBeginsToEnd() {
        val places = listOf(TestPlaces.helsinki, TestPlaces.fairbanks, TestPlaces.naryanMar, TestPlaces.tromso)
        for (place in places + TestPlaces.longyearbyen) {
            for (date in LocalDate(2026, 1, 1)..LocalDate(2026, 12, 31)) {
                val (kind, times) = degreesClock.sunDay(date, place)
                val sunset = times.sunset ?: continue
                assertTrue(sunset < times.nightfall!!, "$place $date $kind: $times")
                assertTrue(times.nightfall!! <= times.havdalah!!, "$place $date $kind: $times")
            }
        }
    }

    /** Solar midnight as the luach has it. */
    private fun midnight(
        date: LocalDate,
        place: Place,
    ) = KosherZmanim(degreesClock.rules).momentOf(LuachZman.MIDNIGHT.only!!, date, place)
}
