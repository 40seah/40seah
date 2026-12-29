package app.fortyseah.zmanim.ui.model

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.fairbanks
import app.fortyseah.testing.TestPlaces.helsinki
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.TestPlaces.longyearbyen
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.testing.at
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.everyShita
import app.fortyseah.testing.startingShitos
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.KosherZmanim
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.PlaceHeight
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.SunKind
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.roundedEarlier
import app.fortyseah.zmanim.roundedLater
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class ZmanimListTest {
    private val rules = TimeRules(TwilightRule.DegreesBelowHorizon(8.5), 40)
    private val zmanim = KosherZmanim(rules)

    private val clock = HalachicClock(rules)

    private fun list(
        date: LocalDate,
        luach: Map<LuachZman, List<Shita>> = emptyMap(),
    ): List<ZmanRow> = zmanimDay(date, brooklyn, clock, luach).rows

    private fun titles(
        date: LocalDate,
        luach: Map<LuachZman, List<Shita>> = emptyMap(),
    ): List<StringResource> = list(date, luach).map { it.title }

    private fun titles(vararg zmanim: Zman) = zmanim.map { it.title }

    @Test
    fun weekdayFridayShabbos() {
        assertEquals(titles(Zman.SUNRISE, Zman.SUNSET, Zman.NIGHTFALL), titles(LocalDate(2026, 12, 9)))
        assertEquals(
            titles(Zman.SUNRISE, Zman.CANDLE_LIGHTING, Zman.SUNSET, Zman.NIGHTFALL),
            titles(LocalDate(2026, 12, 11)),
        )
        assertEquals(titles(Zman.SUNRISE, Zman.SUNSET, Zman.HAVDALAH), titles(LocalDate(2026, 12, 12)))
    }

    @Test
    fun luachTimesTakeTheirPlaceByTheClock() {
        val rows = list(LocalDate(2026, 12, 9), everyShita)
        assertEquals(rows.sortedBy { it.at }, rows)
        val dawn = rows.filter { it.title == LuachZman.DAWN.title }
        assertEquals(
            LuachZman.DAWN.shitos
                .map(How::ByShita)
                .toSet(),
            dawn.map { it.how }.toSet(),
        )
        // With one shita alone there is none to name.
        assertNull(rows.single { it.title == LuachZman.MIDDAY.title }.how)
        assertEquals(LuachZman.DAWN.title, rows.first().title)
    }

    @Test
    fun aHavdalahLaterThanNightfallHasARowOfItsOwn() {
        fun rows(
            date: LocalDate,
            clock: HalachicClock,
        ) = zmanimDay(date, brooklyn, clock, emptyMap()).rows
        val shabbos = LocalDate(2026, 12, 12)
        val rows = rows(shabbos, chabadClock)
        assertEquals(titles(Zman.SUNRISE, Zman.SUNSET, Zman.NIGHTFALL, Zman.HAVDALAH), rows.map { it.title })
        assertEquals(How.AfterSunset(TwilightRule.DegreesBelowHorizon(8.5)), rows.last().how)
        val ends = checkNotNull(KosherZmanim(chabadClock.rules).day(shabbos, brooklyn).havdalah)
        assertTrue(ends < ends.roundedLater(), "$ends has seconds to round")
        assertEquals(ends.roundedLater(), rows.last().at)
        assertFalse(Zman.HAVDALAH.title in rows(LocalDate(2026, 12, 9), chabadClock).map { it.title })
        // In Fairbanks in June the sun reaches neither, and neither takes the other's measure.
        val neither = zmanimDay(LocalDate(2026, 6, 20), fairbanks, chabadClock, emptyMap()).rows.takeLast(2)
        assertEquals(listOf(null, null), neither.map { it.at })
        assertEquals(
            listOf(6.0, 8.5).map { How.AfterSunset(TwilightRule.DegreesBelowHorizon(it)) },
            neither.map { it.how },
        )
        // Sooner than a nightfall she set, it waits for that, so there is one row again.
        val late = HalachicClock(chabadClock.rules.copy(nightfall = TimeRules().nightfall))
        assertEquals(titles(Zman.SUNRISE, Zman.SUNSET, Zman.HAVDALAH), rows(shabbos, late).map { it.title })
    }

    @Test
    fun aTimeTheSunDoesNotReachComesLast() {
        // London at midsummer: the sun sets, but never gets 16.1° below the horizon, so there is no dawn.
        val june = LocalDate(2026, 6, 21)
        val rows = zmanimDay(june, london, clock, startingShitos).rows
        assertEquals(LuachZman.DAWN.title, rows.last().title)
        assertNull(rows.last().at)
        assertTrue(rows.dropLast(1).all { it.at != null })
    }

    @Test
    fun eachCalendarRowSaysHowItIsFound() {
        val rows = list(LocalDate(2026, 12, 11)).associate { it.title to it.how }
        assertEquals(How.SeaLevel, rows[Zman.SUNRISE.title])
        assertEquals(How.BeforeSunset(40), rows[Zman.CANDLE_LIGHTING.title])
        assertEquals(How.AfterSunset(TwilightRule.DegreesBelowHorizon(8.5)), rows[Zman.NIGHTFALL.title])
    }

    @Test
    fun netzAndShkiahSaySoWhenTheyAreSeenFromAHeight() {
        val by72 = TwilightRule.MinutesAfterSunset(72)
        val high = HalachicClock(TimeRules(nightfall = by72), PlaceHeight(jerusalem, 786))
        val date = LocalDate(2026, 12, 11)
        val sun = high.sunDay(date, jerusalem)
        val rows = zmanimDay(date, jerusalem, high, emptyMap(), sun).rows.associateBy { it.title }
        for (zman in listOf(Zman.SUNRISE, Zman.SUNSET)) {
            assertEquals(zman.on(sun.times) to How.FromHeight(786), rows.getValue(zman.title).let { it.at to it.how })
        }
        // These are counted from another shkiah than the one listed.
        assertEquals(How.BeforeSunset(40, bySeaLevel = true), rows.getValue(Zman.CANDLE_LIGHTING.title).how)
        assertEquals(How.AfterSunset(by72, bySeaLevel = true), rows.getValue(Zman.NIGHTFALL.title).how)
    }

    @Test
    fun yomTovNextToShabbos() {
        // Pesach 2027 begins Thursday April 22 in the diaspora: Thu and Fri are Yom Tov, then Shabbos.
        assertTrue(Zman.CANDLE_LIGHTING.title in titles(LocalDate(2027, 4, 21)))
        val thursday = titles(LocalDate(2027, 4, 22))
        assertTrue(Zman.CANDLE_LIGHTING.title !in thursday && Zman.HAVDALAH.title !in thursday)
        // On Friday candles for Shabbos are lit before sunset, though it is Yom Tov.
        val friday = titles(LocalDate(2027, 4, 23))
        assertTrue(Zman.CANDLE_LIGHTING.title in friday && Zman.HAVDALAH.title !in friday)
        // On Shabbos 19 May 2029, the eve of Shavuos, candles are lit after nightfall.
        assertTrue(Zman.CANDLE_LIGHTING.title !in titles(LocalDate(2029, 5, 19)))
        assertTrue(Zman.HAVDALAH.title in titles(LocalDate(2027, 4, 24)))
    }

    @Test
    fun theTimesOfSomeDaysOnlyAreListedOnThoseAlone() {
        fun listed(zman: LuachZman) =
            List(30) { LocalDate(2027, 4, 9).plusDays(it) }.filter { date ->
                val sun = clock.sunDay(date, brooklyn)
                val rows = zmanimDay(date, brooklyn, clock, mapOf(zman to zman.shitos.take(1)), sun).rows
                rows.any { it.title == zman.title }
            }
        // Erev Pesach 5787, then seven days after the molad of Nissan and halfway from it to the next.
        val dates =
            mapOf(
                LuachZman.LATEST_EATING_CHAMETZ to LocalDate(2027, 4, 21),
                LuachZman.LATEST_BURNING_CHAMETZ to LocalDate(2027, 4, 21),
                LuachZman.EARLIEST_KIDDUSH_LEVANA to LocalDate(2027, 4, 13),
                LuachZman.LATEST_KIDDUSH_LEVANA to LocalDate(2027, 4, 21),
            )
        assertEquals(dates.mapValues { listOf(it.value) }, dates.mapValues { listed(it.key) })
    }

    @Test
    fun everyRowIsToTheMinuteOnItsStrictSide() {
        val date = LocalDate(2026, 12, 9)
        val times = zmanim.day(date, brooklyn)
        val exact = listOf(times.sunrise, times.sunset, times.nightfall).map { checkNotNull(it) }
        val shown = listOf(exact[0].roundedLater(), exact[1].roundedEarlier(), exact[2].roundedLater())
        assertEquals(shown, list(date).map { it.at })
        assertEquals(shown, clock.boundaries(date, brooklyn).keyRows().map { it.at })
    }

    @Test
    fun nextIsTheFirstStillToCome() {
        val date = LocalDate(2026, 12, 9)
        val times = zmanim.day(date, brooklyn)
        val rows = list(date)
        assertEquals(Zman.SUNSET.title, nextZman(rows, times.sunrise!! + 1.hours)?.title)
        assertNull(nextZman(rows, times.nightfall!! + 1.hours))
    }

    private val withChatzosHalaylah = startingShitos + (LuachZman.MIDNIGHT to LuachZman.MIDNIGHT.shitos)

    /** [date]'s rows in [place] by what the sun does there. */
    private fun bySun(
        date: LocalDate,
        place: Place,
    ) = zmanimDay(date, place, clock, withChatzosHalaylah, clock.sunDay(date, place))

    private fun ZmanimDay.titlesWithTimes() = rows.filter { it.at != null }.map { it.title }

    @Test
    fun whereItIsNeverDarkNightfallIsAtMidnightAndNotByItsMeasure() {
        val day = bySun(LocalDate(2026, 6, 23), helsinki)
        assertEquals(SunKind.NEVER_DARK, day.sun)
        val nightfall = day.rows.single { it.title == Zman.NIGHTFALL.title }
        val midnight = day.rows.single { it.title == LuachZman.MIDNIGHT.title }
        assertTrue(checkNotNull(nightfall.at) - checkNotNull(midnight.at) in Duration.ZERO..1.minutes)
        assertNull(nightfall.how)
    }

    @Test
    fun whereTheSunDoesNotSetOnlyTheChatzosAndShabbossTimesAreGiven() {
        val chatzos = listOf(LuachZman.MIDDAY.title, LuachZman.MIDNIGHT.title)
        val weekday = bySun(LocalDate(2026, 6, 23), tromso)
        assertEquals(SunKind.NEVER_SETS, weekday.sun)
        assertEquals(chatzos, weekday.titlesWithTimes())
        assertTrue(Zman.SUNSET.title in weekday.rows.map { it.title }, "a row without a time stays")
        val friday = bySun(LocalDate(2026, 6, 19), tromso).titlesWithTimes()
        assertEquals((chatzos + Zman.CANDLE_LIGHTING.title).toSet(), friday.toSet())
        val shabbos = bySun(LocalDate(2026, 6, 20), tromso).titlesWithTimes()
        assertEquals((chatzos + Zman.HAVDALAH.title).toSet(), shabbos.toSet())
    }

    @Test
    fun whereTheSunDoesNotRiseTheTimesByDegreesAreGivenAndInTheDarkOnlyTheChatzos() {
        val polar = bySun(LocalDate(2026, 12, 21), tromso)
        assertEquals(SunKind.NEVER_RISES, polar.sun)
        val chatzos = listOf(LuachZman.MIDDAY.title, LuachZman.MIDNIGHT.title)
        val light = chatzos + listOf(LuachZman.DAWN.title, Zman.NIGHTFALL.title)
        assertEquals(light.toSet(), polar.titlesWithTimes().toSet())
        val nightfall = polar.rows.single { it.title == Zman.NIGHTFALL.title }
        assertEquals(How.AfterSunset(TwilightRule.DegreesBelowHorizon(8.5)), nightfall.how)
        val dark = bySun(LocalDate(2026, 12, 21), longyearbyen)
        assertEquals(SunKind.ALWAYS_DARK, dark.sun)
        assertEquals(chatzos, dark.titlesWithTimes())
    }

    @Test
    fun candlesAreNotSaidToBeBeforeASunsetThatDoesNotCome() {
        fun how(day: ZmanimDay) = day.rows.single { it.title == Zman.CANDLE_LIGHTING.title }.how
        assertNull(how(bySun(LocalDate(2026, 6, 19), tromso)))
        assertEquals(How.BeforeSunset(40), how(bySun(LocalDate(2026, 6, 19), helsinki)))
    }

    /** What today's page has at [now] in Brooklyn. */
    private fun rowsAt(now: String): List<ZmanRow> {
        val at = brooklyn.at(now)
        val today = brooklyn.dateOf(at)
        return rowsNow(
            at,
            bySun(today.plusDays(-1), brooklyn),
            bySun(today, brooklyn),
            bySun(today.plusDays(1), brooklyn),
        )
    }

    @Test
    fun afterTwelveTheNightsLastTimeIsStillNext() {
        // On 22 April 2027 chatzos halaylah of the night before is 12:54 AM.
        val chatzos = nextZman(rowsAt("2027-04-22T00:10"), brooklyn.at("2027-04-22T00:10"))
        assertEquals(LuachZman.MIDNIGHT.title, chatzos?.title)
        assertEquals(brooklyn.at("2027-04-22T00:54"), chatzos?.at)
        assertEquals(2, rowsAt("2027-04-22T00:10").count { it.title == LuachZman.MIDNIGHT.title })
        val later = rowsAt("2027-04-22T00:54")
        assertEquals(bySun(LocalDate(2027, 4, 22), brooklyn).rows, later)
        assertEquals(LuachZman.DAWN.title, nextZman(later, brooklyn.at("2027-04-22T00:54"))?.title)
    }

    @Test
    fun onceTodaysTimesAreOverTomorrowsFirstIsNext() {
        // On 28 December 2026 chatzos halaylah is 11:57 PM.
        val rows = rowsAt("2026-12-28T23:58")
        assertEquals(LuachZman.DAWN.title, rows.last().title)
        assertEquals(LocalDate(2026, 12, 29), rows.last().at?.let(brooklyn::dateOf))
        assertEquals(rows.last(), nextZman(rows, brooklyn.at("2026-12-28T23:58")))
        assertEquals(bySun(LocalDate(2026, 12, 28), brooklyn).rows, rowsAt("2026-12-28T23:50"))
    }

    @Test
    fun anOrdinaryDayIsTheSameByTheSun() {
        val date = LocalDate(2026, 12, 11)
        assertEquals(
            zmanimDay(date, brooklyn, clock, withChatzosHalaylah).copy(sun = SunKind.ORDINARY),
            bySun(date, brooklyn),
        )
    }

    @Test
    fun theTimeLeftIsByTheMinutesOfTheClockUntilTheTimeComes() {
        val sunset = list(LocalDate(2026, 12, 9)).single { it.title == Zman.SUNSET.title }
        val at = checkNotNull(sunset.at)
        // At 4:27:59 a 4:29 is two minutes off, as the phone's clock says 4:27.
        assertEquals(2.minutes, sunset.timeLeft(at - 61.seconds))
        assertEquals(1.minutes, sunset.timeLeft(at - 1.seconds))
        assertNull(sunset.timeLeft(at))
        val none = sunset.copy(at = null)
        assertNull(none.timeLeft(at))
    }
}
