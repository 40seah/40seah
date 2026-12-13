package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.thorough
import app.fortyseah.testing.TestPlaces
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class HalachicClockTest {
    private val clock = HalachicClock()
    private val brooklyn = TestPlaces.brooklyn

    private fun at(
        place: Place,
        dateTime: String,
    ): Instant = LocalDateTime.parse(dateTime).toInstant(TimeZone.of(place.tzId))

    private fun window(moment: HalachicMoment): OnahWindow = clock.onahWindow(moment.dayDate, moment.onah, moment.place)

    @Test
    fun noonIsTheDayOnahOfTheSameHebrewDate() {
        val moment = clock.classify(at(brooklyn, "2026-12-10T12:00"), brooklyn)
        assertEquals(Onah.DAY, moment.onah)
        assertEquals(clock.boundaries(LocalDate(2026, 12, 10), brooklyn).sunrise, window(moment).start)
        assertEquals(clock.boundaries(LocalDate(2026, 12, 10), brooklyn).sunset, window(moment).end)
        assertEquals(KosherZmanim().hebrewDate(LocalDate(2026, 12, 10)), moment.hebrewDate)
        assertFalse(moment.isBeinHashmashos)
        assertFalse(moment.isApproximate)
    }

    @Test
    fun afterSunsetIsTheNightOnahOfTheNextHebrewDate() {
        val sunset = clock.boundaries(LocalDate(2026, 12, 10), brooklyn).sunset
        val justAfter = clock.classify(sunset + 1.minutes, brooklyn)
        assertEquals(Onah.NIGHT, justAfter.onah)
        assertEquals(sunset, window(justAfter).start)
        assertEquals(KosherZmanim().hebrewDate(LocalDate(2026, 12, 11)), justAfter.hebrewDate)
        assertTrue(justAfter.isBeinHashmashos)

        val justBefore = clock.classify(sunset - 1.minutes, brooklyn)
        assertEquals(Onah.DAY, justBefore.onah)
        assertFalse(justBefore.isBeinHashmashos)

        val later = clock.classify(sunset + 2.hours, brooklyn)
        assertEquals(Onah.NIGHT, later.onah)
        assertFalse(later.isBeinHashmashos)
    }

    @Test
    fun earlyMorningBelongsToTheNightThatBeganYesterday() {
        val moment = clock.classify(at(brooklyn, "2026-12-10T03:00"), brooklyn)
        assertEquals(Onah.NIGHT, moment.onah)
        assertEquals(clock.boundaries(LocalDate(2026, 12, 9), brooklyn).sunset, window(moment).start)
        assertEquals(clock.boundaries(LocalDate(2026, 12, 10), brooklyn).sunrise, window(moment).end)
        assertEquals(KosherZmanim().hebrewDate(LocalDate(2026, 12, 10)), moment.hebrewDate)
    }

    @Test
    fun nightCanBeginAtNightfallInstead() {
        val rules = TimeRules(nightBegins = NightBegins.NIGHTFALL)
        val laterClock = HalachicClock(rules)
        val day = laterClock.boundaries(LocalDate(2026, 12, 10), brooklyn)
        val inBetween = laterClock.classify(day.sunset + 10.minutes, brooklyn)
        assertEquals(Onah.DAY, inBetween.onah)
        assertTrue(inBetween.isBeinHashmashos)
        assertEquals(KosherZmanim(rules).hebrewDate(LocalDate(2026, 12, 10)), inBetween.hebrewDate)
        assertEquals(Onah.NIGHT, laterClock.classify(day.nightfall + 1.minutes, brooklyn).onah)
    }

    @Test
    fun onahsChainWithoutGapsAcrossAYearAndDaylightSaving() {
        // The whole year, or (see `thorough`) the weeks around every daylight saving change in these four places.
        val ranges =
            if (thorough) {
                listOf("2026-01-01" to "2027-01-01")
            } else {
                listOf("2026-03-05" to "2026-04-08", "2026-09-30" to "2026-11-04")
            }
        for (place in listOf(brooklyn, TestPlaces.jerusalem, TestPlaces.melbourne, TestPlaces.london)) {
            for ((from, to) in ranges) {
                var instant = at(place, "${from}T00:00")
                val end = at(place, "${to}T00:00")
                var previous = clock.classify(instant, place)
                while (instant < end) {
                    instant += 1.hours
                    val current = clock.classify(instant, place)
                    if (window(current).start != window(previous).start) {
                        assertEquals(window(previous).end, window(current).start, "gap at $instant in ${place.label}")
                        assertTrue(
                            current.onah != previous.onah,
                            "onah did not alternate at $instant in ${place.label}",
                        )
                        if (current.onah == Onah.NIGHT) {
                            assertTrue(current.hebrewDate != previous.hebrewDate, "date did not advance at $instant")
                        } else {
                            assertEquals(previous.hebrewDate, current.hebrewDate)
                        }
                    }
                    assertTrue(
                        window(current).start <= instant && instant < window(current).end,
                        "outside its onah at $instant",
                    )
                    previous = current
                }
            }
        }
    }

    @Test
    fun southernHemisphereSummerHasLateSunset() {
        val sunset = clock.boundaries(LocalDate(2026, 12, 21), TestPlaces.melbourne).sunset
        val local = sunset.toLocalDateTimeAt(TestPlaces.melbourne)
        assertEquals(20, local.hour)
    }

    @Test
    fun farNorthSummerFallsBackToSolarMidnightForNightfallInDegrees() {
        val helsinki = TestPlaces.helsinki
        val rules = TimeRules(nightfall = TwilightRule.DegreesBelowHorizon(8.5))
        val degreesClock = HalachicClock(rules)
        val day = degreesClock.boundaries(LocalDate(2026, 6, 21), helsinki)
        assertTrue(day.isApproximate)
        assertNotNull(KosherZmanim(rules).day(LocalDate(2026, 6, 21), helsinki).sunset)
        assertNull(KosherZmanim(rules).day(LocalDate(2026, 6, 21), helsinki).nightfall)
        assertTrue(day.nightfall > day.sunset)
        assertFalse(degreesClock.boundaries(LocalDate(2026, 12, 21), helsinki).isApproximate)
    }

    @Test
    fun nightfallDefaultsToSeventyTwoMinutesAfterSunset() {
        assertEquals(TwilightRule.MinutesAfterSunset(72), TimeRules().nightfall)
        for (place in listOf(TestPlaces.brooklyn, TestPlaces.jerusalem, TestPlaces.helsinki)) {
            val day = clock.boundaries(LocalDate(2026, 6, 21), place)
            assertEquals(day.sunset + 72.minutes, day.nightfall)
            assertFalse(day.isApproximate)
        }
    }

    @Test
    fun polarDayAndNightUseClockFallbacksAndAreFlagged() {
        val tromso = TestPlaces.tromso
        for (date in listOf(LocalDate(2026, 6, 21), LocalDate(2026, 12, 21))) {
            val moment = clock.classify(at(tromso, "${date}T12:00"), tromso)
            assertTrue(moment.isApproximate, "$date")
            assertEquals(Onah.DAY, moment.onah)
            assertEquals(Onah.NIGHT, clock.classify(at(tromso, "${date}T21:00"), tromso).onah)
        }
    }

    @Test
    fun aRegularShabbosRunsFromCandleLightingToHavdalah() {
        val windows = clock.restWindows(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13), brooklyn)
        assertEquals(1, windows.size)
        val shabbos = windows.single()
        assertEquals(listOf(LocalDate(2026, 12, 12)), shabbos.days.map { it.date })
        val friday = clock.boundaries(LocalDate(2026, 12, 11), brooklyn)
        val saturday = clock.boundaries(LocalDate(2026, 12, 12), brooklyn)
        assertEquals(friday.sunset - 18.minutes, shabbos.start)
        assertEquals(saturday.sunset + 72.minutes, shabbos.end)
        assertTrue(at(brooklyn, "2026-12-12T12:00") in shabbos)
        assertFalse(at(brooklyn, "2026-12-11T12:00") in shabbos)
        assertTrue(at(brooklyn, "2026-12-11T23:00") in shabbos)
    }

    @Test
    fun pesachNextToShabbosIsOneThreeDayWindowOutsideIsrael() {
        val windows = clock.restWindows(LocalDate(2026, 3, 30), LocalDate(2026, 4, 5), brooklyn)
        val pesach = windows.single()
        assertEquals(
            listOf(LocalDate(2026, 4, 2), LocalDate(2026, 4, 3), LocalDate(2026, 4, 4)),
            pesach.days.map { it.date },
        )
        assertEquals(clock.boundaries(LocalDate(2026, 4, 1), brooklyn).candleLighting, pesach.start)
        assertEquals(clock.boundaries(LocalDate(2026, 4, 4), brooklyn).havdalah, pesach.end)
    }

    @Test
    fun pesachInIsraelIsOneDayThenShabbosSeparately() {
        val jerusalem = TestPlaces.jerusalem
        val windows = clock.restWindows(LocalDate(2026, 3, 30), LocalDate(2026, 4, 5), jerusalem)
        assertEquals(
            listOf(listOf(LocalDate(2026, 4, 2)), listOf(LocalDate(2026, 4, 4))),
            windows.map { window -> window.days.map { it.date } },
        )
    }

    @Test
    fun yomTovDaysCanBeForced() {
        val diasporaInJerusalem = HalachicClock(TimeRules(yomTovDays = YomTovDays.TWO_DAYS_DIASPORA))
        assertFalse(diasporaInJerusalem.inIsrael(TestPlaces.jerusalem))
        assertTrue(HalachicClock(TimeRules(yomTovDays = YomTovDays.ONE_DAY_ISRAEL)).inIsrael(brooklyn))
        assertTrue(clock.inIsrael(TestPlaces.jerusalem))
        assertFalse(clock.inIsrael(brooklyn))
    }

    @Test
    fun roshHashanaOnShabbosAndSundayIsOneWindow() {
        val windows = clock.restWindows(LocalDate(2026, 9, 10), LocalDate(2026, 9, 14), TestPlaces.jerusalem)
        assertEquals(
            listOf(LocalDate(2026, 9, 12), LocalDate(2026, 9, 13)),
            windows.single().days.map { it.date },
        )
    }

    @Test
    fun windowsOverlappingTheRangeEdgesAreWhole() {
        // Asking only for the middle day still returns the whole three-day Pesach window.
        val windows = clock.restWindows(LocalDate(2026, 4, 3), LocalDate(2026, 4, 3), brooklyn)
        assertEquals(3, windows.single().days.size)
    }

    @Test
    fun configurableTwilightRules() {
        val rules =
            TimeRules(
                nightfall = TwilightRule.MinutesAfterSunset(50),
                havdalah = TwilightRule.DegreesBelowHorizon(8.5),
                candleLightingMinutes = 40,
            )
        val custom = HalachicClock(rules)
        val day = custom.boundaries(LocalDate(2026, 12, 11), TestPlaces.jerusalem)
        assertEquals(day.sunset + 50.minutes, day.nightfall)
        val seaLevelSunset = KosherZmanim().day(LocalDate(2026, 12, 11), TestPlaces.jerusalem).sunset!!
        assertEquals(seaLevelSunset - 40.minutes, day.candleLighting)
    }

    @Test
    fun elevationMovesSunsetLaterWhenTurnedOn() {
        val date = LocalDate(2026, 12, 11)
        val seaLevel = KosherZmanim().day(date, TestPlaces.jerusalem).sunset!!
        val elevated = KosherZmanim(TimeRules(useElevation = true)).day(date, TestPlaces.jerusalem).sunset!!
        assertTrue(elevated > seaLevel)
    }

    private fun Instant.toLocalDateTimeAt(place: Place) = toLocalDateTime(TimeZone.of(place.tzId))
}
