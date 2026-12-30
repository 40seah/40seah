package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.at
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.degreesClock
import app.fortyseah.testing.restEnd
import app.fortyseah.testing.startingClock
import app.fortyseah.testing.thorough
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class HalachicClockTest {
    private val clock = startingClock
    private val brooklyn = TestPlaces.brooklyn

    private fun window(moment: HalachicMoment): OnahWindow = clock.onahWindow(moment.dayDate, moment.onah, moment.place)

    @Test
    fun noonIsTheDayOnahOfTheSameHebrewDate() {
        val moment = clock.classify(brooklyn.at("2026-12-10T12:00"), brooklyn)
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
        assertFalse(justAfter.isRabbeinuTamBeinHashmashos)
        // Rabbeinu Tam's from 58.5 of the 72 minutes.
        assertTrue(clock.classify(sunset + 59.minutes, brooklyn).isRabbeinuTamBeinHashmashos)
        assertFalse(clock.classify(sunset + 58.minutes, brooklyn).isRabbeinuTamBeinHashmashos)
        // Scaled the same way for another nightfall: 90 minutes puts it at 73⅛.
        val ninety =
            HalachicClock(TimeRules(TwilightRule.MinutesAfterSunset(90))).boundaries(LocalDate(2026, 12, 10), brooklyn)
        assertEquals(ninety.sunset + 73.125.minutes, ninety.rabbeinuTamBeinHashmashos)

        val justBefore = clock.classify(sunset - 1.minutes, brooklyn)
        assertEquals(Onah.DAY, justBefore.onah)
        assertFalse(justBefore.isBeinHashmashos)

        val later = clock.classify(sunset + 2.hours, brooklyn)
        assertEquals(Onah.NIGHT, later.onah)
        assertFalse(later.isBeinHashmashos)
    }

    @Test
    fun earlyMorningBelongsToTheNightThatBeganYesterday() {
        val moment = clock.classify(brooklyn.at("2026-12-10T03:00"), brooklyn)
        assertEquals(Onah.NIGHT, moment.onah)
        assertEquals(clock.boundaries(LocalDate(2026, 12, 9), brooklyn).sunset, window(moment).start)
        assertEquals(clock.boundaries(LocalDate(2026, 12, 10), brooklyn).sunrise, window(moment).end)
        assertEquals(KosherZmanim().hebrewDate(LocalDate(2026, 12, 10)), moment.hebrewDate)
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
        val places = listOf(brooklyn, TestPlaces.jerusalem, TestPlaces.melbourne, TestPlaces.london)
        // From May 31 the sun sets in Fairbanks after 12 AM.
        val lateSunsets = TestPlaces.fairbanks to listOf("2026-05-28" to "2026-06-12")
        for ((place, rangesThere) in places.associateWith { ranges } + lateSunsets) {
            for ((from, to) in rangesThere) {
                var instant = place.at("${from}T00:00")
                val end = place.at("${to}T00:00")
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
    fun theDayGoesOnPastMidnightUntilItsSunset() {
        val fairbanks = TestPlaces.fairbanks
        val day = LocalDate(2026, 6, 21)
        val sunset = clock.boundaries(day, fairbanks).sunset
        assertEquals(day.plusDays(1), fairbanks.dateOf(sunset))

        val stillDay = clock.classify(fairbanks.at("2026-06-22T00:30"), fairbanks)
        assertEquals(Onah.DAY, stillDay.onah)
        assertEquals(day, stillDay.dayDate)
        assertEquals(clock.hebrewDate(day), stillDay.hebrewDate)
        assertEquals(sunset, window(stillDay).end)

        val night = clock.classify(sunset, fairbanks)
        assertEquals(Onah.NIGHT, night.onah)
        assertEquals(day.plusDays(1), night.dayDate)
        assertTrue(night.isBeinHashmashos)
    }

    @Test
    fun aSunriseBeforeMidnightBeginsTheDay() {
        val naryanMar = TestPlaces.naryanMar
        val day = LocalDate(2026, 5, 28)
        val sunrise = clock.boundaries(day, naryanMar).sunrise
        assertEquals(day.plusDays(-1), naryanMar.dateOf(sunrise))
        assertEquals(Onah.NIGHT, clock.classify(sunrise - 1.minutes, naryanMar).onah)

        val moment = clock.classify(sunrise, naryanMar)
        assertEquals(Onah.DAY, moment.onah)
        assertEquals(day, moment.dayDate)
    }

    @Test
    fun southernHemisphereSummerHasLateSunset() {
        val sunset = clock.boundaries(LocalDate(2026, 12, 21), TestPlaces.melbourne).sunset
        val local = sunset.toLocalDateTimeAt(TestPlaces.melbourne)
        assertEquals(20, local.hour)
    }

    @Test
    fun farNorthSummerFallsBackToTheMiddleOfTheNightForNightfallInDegrees() {
        val helsinki = TestPlaces.helsinki
        val day = degreesClock.boundaries(LocalDate(2026, 6, 21), helsinki)
        assertTrue(day.isApproximate)
        assertNotNull(KosherZmanim(degreesClock.rules).day(LocalDate(2026, 6, 21), helsinki).sunset)
        assertNull(KosherZmanim(degreesClock.rules).day(LocalDate(2026, 6, 21), helsinki).nightfall)
        val nextSunrise = degreesClock.boundaries(LocalDate(2026, 6, 22), helsinki).sunrise
        assertHalfway(day.sunset, day.nightfall, nextSunrise)
        assertFalse(degreesClock.boundaries(LocalDate(2026, 12, 21), helsinki).isApproximate)
    }

    @Test
    fun middayIsHalfwayFromSunriseToSunset() {
        val day = clock.boundaries(LocalDate(2026, 12, 11), TestPlaces.brooklyn)
        assertHalfway(day.sunrise, day.midday, day.sunset)
    }

    /** To the microsecond: KosherKotlin halves by twelfths, which can lose a few nanoseconds. */
    private fun assertHalfway(
        from: Instant,
        middle: Instant,
        to: Instant,
    ) = assertEquals((middle - from).inWholeMicroseconds, (to - middle).inWholeMicroseconds)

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
            val moment = clock.classify(tromso.at("${date}T12:00"), tromso)
            assertTrue(moment.isApproximate, "$date")
            assertEquals(Onah.DAY, moment.onah)
            assertEquals(Onah.NIGHT, clock.classify(tromso.at("${date}T21:00"), tromso).onah)
        }
    }

    @Test
    fun aRegularShabbosRunsFromCandleLightingToHavdalah() {
        val windows = clock.restWindows(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13), brooklyn)
        assertEquals(1, windows.size)
        val shabbos = windows.single()
        assertEquals(listOf(LocalDate(2026, 12, 12)), shabbos.days.map { it.date })
        assertEquals(LocalDate(2026, 12, 11), shabbos.eve)
        val friday = clock.boundaries(LocalDate(2026, 12, 11), brooklyn)
        val saturday = clock.boundaries(LocalDate(2026, 12, 12), brooklyn)
        assertEquals(friday.sunset - 18.minutes, shabbos.start)
        assertEquals(saturday.sunset + 72.minutes, shabbos.end)
        assertTrue(brooklyn.at("2026-12-12T12:00") in shabbos)
        assertFalse(brooklyn.at("2026-12-11T12:00") in shabbos)
        assertTrue(brooklyn.at("2026-12-11T23:00") in shabbos)
    }

    @Test
    fun pesachNextToShabbosIsOneThreeDayWindowOutsideIsrael() {
        val windows = clock.restWindows(LocalDate(2026, 3, 30), LocalDate(2026, 4, 5), brooklyn)
        val pesach = windows.single()
        assertEquals(
            listOf(LocalDate(2026, 4, 2), LocalDate(2026, 4, 3), LocalDate(2026, 4, 4)),
            pesach.days.map { it.date },
        )
        assertEquals(LocalDate(2026, 4, 1), pesach.eve)
        assertEquals(clock.boundaries(LocalDate(2026, 4, 1), brooklyn).candleLighting, pesach.start)
        assertEquals(clock.boundaries(LocalDate(2026, 4, 4), brooklyn).nightfall, pesach.end)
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
    fun aRestDaysTimesAreTheCandlesBeforeSunsetThatBeginItAndTheNightfallThatEndsIt() {
        fun shown(date: LocalDate) = clock.restTimeOn(date, brooklyn)

        fun RestTime.isAt(time: Instant) = assertEquals(time.toLocalDateTime(brooklyn.timeZone).time, at)
        val friday = LocalDate(2026, 12, 11)
        val lit = assertNotNull(shown(friday))
        assertTrue(lit.begins)
        lit.isAt(clock.boundaries(friday, brooklyn).candleLighting.roundedEarlier())
        val shabbos = friday.plusDays(1)
        val ends = assertNotNull(shown(shabbos))
        assertFalse(ends.begins)
        ends.isAt(clock.boundaries(shabbos, brooklyn).nightfall.roundedLater())
        assertNull(shown(friday.plusDays(-1)))
        assertNull(shown(shabbos.plusDays(1)))
        // Pesach 5786 is Thursday April 2 and Friday: lit on Wednesday, nothing on Thursday, whose candles are lit at
        // night, lit again on Friday for Shabbos, which ends on Saturday.
        assertEquals(
            listOf(true, null, true, false),
            List(4) { shown(LocalDate(2026, 4, 1).plusDays(it))?.begins },
        )
    }

    @Test
    fun shabbosEndsAtATimeOfItsOwnButNeverBeforeNightfall() {
        val shabbos = LocalDate(2026, 12, 12)

        val later = checkNotNull(chabadClock.rules.havdalah)
        val end = chabadClock.restEnd(shabbos)
        assertEquals(HalachicClock(TimeRules(later)).boundaries(shabbos, brooklyn).nightfall, end)
        assertEquals(end.roundedLater().toLocalDateTimeAt(brooklyn).time, chabadClock.restTimeOn(shabbos, brooklyn)?.at)
        // Nightfall at 72 minutes is later than 8.5° here, so Shabbos waits for it.
        assertEquals(clock.restEnd(shabbos), HalachicClock(TimeRules(havdalah = later)).restEnd(shabbos))
        // In Helsinki in late June 6° is reached and 8.5° is not: Shabbos ends in the middle of the night.
        val june = LocalDate(2026, 6, 27)
        val night = chabadClock.boundaries(june, TestPlaces.helsinki)
        assertTrue(night.nightfall < chabadClock.restEnd(june, TestPlaces.helsinki))
        // In Tromsø in December the sun passes 8.5° but never rises or sets: the end is the clock's own nightfall.
        val dark = LocalDate(2026, 12, 19)
        val tromso = TestPlaces.tromso
        assertEquals(chabadClock.boundaries(dark, tromso).nightfall, chabadClock.restEnd(dark, tromso))
        assertNull(chabadClock.restTimeOn(dark, tromso))
    }

    @Test
    fun aMissingNightfallLeavesTheCandlesTheirTime() {
        // In Helsinki's June the sun never sinks 8.5 degrees, but it does set.
        assertNotNull(degreesClock.restTimeOn(LocalDate(2026, 6, 19), TestPlaces.helsinki))
        assertNull(degreesClock.restTimeOn(LocalDate(2026, 6, 20), TestPlaces.helsinki))
    }

    @Test
    fun theSeasonalDawnIsATenthOfTheDayBeforeSunrise() {
        // Or LeTzion 2, 6:1: 72 minutes of a day whose hours are a twelfth of it, in winter and in summer.
        val seasonal = HalachicClock(TimeRules(dawn = Dawn.SEASONAL_MINUTES_72))
        listOf(LocalDate(2026, 12, 21), LocalDate(2027, 6, 21)).forEach { date ->
            listOf(brooklyn, TestPlaces.jerusalem).forEach { place ->
                val day = seasonal.boundaries(date, place)
                val tenth = (day.sunset - day.sunrise) / 10
                assertTrue((day.sunrise - tenth - day.dawn).absoluteValue < 1.seconds, "$date ${place.label}")
            }
        }
    }

    @Test
    fun seasonalMinutesAfterSunsetAreAsLongAsTheDayMakesThemAndNoneWhereTheSunDoesNotSet() {
        // TH 2, p. רפז: each a sixtieth of a twelfth of the day, as KosherKotlin has thirteen and a half of them.
        listOf(LocalDate(2026, 12, 21), LocalDate(2027, 6, 21)).forEach { date ->
            val day = clock.boundaries(date, brooklyn)
            val length = (day.sunset - day.sunrise) / 12 * (13.5 / 60)
            val end = checkNotNull(clock.seasonalMinutesAfterSunset(13.5, date, brooklyn))
            assertTrue((end - day.sunset - length).absoluteValue < 1.seconds, "$date")
        }
        assertNull(clock.seasonalMinutesAfterSunset(13.5, LocalDate(2027, 6, 21), TestPlaces.tromso))
    }

    @Test
    fun whatIsDoneByDayGoesByTheLaterDawnOnlyWhereTheEarlierIsUsed() {
        // Yisroel Vehazmanim 1:6, p. ב. In Helsinki's June the sun reaches neither, so 72 minutes stand for 90.
        fun clock(dawn: Dawn) = HalachicClock(TimeRules(dawn = dawn))
        listOf(LocalDate(2027, 1, 8) to brooklyn, LocalDate(2027, 6, 21) to TestPlaces.helsinki).forEach { (date, at) ->
            val later = clock(Dawn.DEGREES_16_1).boundaries(date, at).dawn
            assertTrue(clock(Dawn.DEGREES_19_8).boundaries(date, at).dawn < later, at.label)
            assertEquals(later, clock(Dawn.DEGREES_19_8).dawnForTheDay(date, at), at.label)
            (Dawn.entries - Dawn.DEGREES_19_8).map(::clock).forEach {
                assertEquals(it.boundaries(date, at).dawn, it.dawnForTheDay(date, at), "${it.rules.dawn}, ${at.label}")
            }
        }
    }

    @Test
    fun configurableTwilightRules() {
        val rules =
            TimeRules(
                nightfall = TwilightRule.MinutesAfterSunset(50),
                candleLightingMinutes = 40,
            )
        val custom = HalachicClock(rules)
        val day = custom.boundaries(LocalDate(2026, 12, 11), TestPlaces.jerusalem)
        assertEquals(day.sunset + 50.minutes, day.nightfall)
        val seaLevelSunset = KosherZmanim().day(LocalDate(2026, 12, 11), TestPlaces.jerusalem).sunset!!
        assertEquals(seaLevelSunset - 40.minutes, day.candleLighting)
    }

    @Test
    fun aTimeTheClockSkipsOrRepeatsIsReadByTheClockBeforeTheChange() {
        // New York skips 2:00 to 3:00 on 14 March 2027 and repeats 1:00 to 2:00 on 1 November 2026.
        assertEquals(Instant.parse("2027-03-14T07:30:00Z"), brooklyn.at("2027-03-14T02:30"))
        assertEquals(Instant.parse("2026-11-01T05:30:00Z"), brooklyn.at("2026-11-01T01:30"))
    }

    @Test
    fun candlesAreTheSetMinutesBeforeSunsetHoweverShortTheDay() {
        // Plag hamincha is under 37 minutes before sunset on so short a day (ADR 0105).
        val day =
            HalachicClock(TimeRules(candleLightingMinutes = 40))
                .boundaries(LocalDate(2026, 12, 18), TestPlaces.helsinki)
        assertEquals(day.sunset - 40.minutes, day.candleLighting)
    }

    private fun Instant.toLocalDateTimeAt(place: Place) = toLocalDateTime(place.timeZone)
}
