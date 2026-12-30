package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.EARLY_TZEIS
import app.fortyseah.testing.LEADING_MATTERS
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.at
import app.fortyseah.testing.thorough
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What the home screen widgets ask beside Today: the zmanim around its next one, his list, and the coming Shabbos. */
class AtAGlanceTest {
    private val brooklyn = TestPlaces.brooklyn
    private val clock = HalachicClock(ZmanimPreset.GRA.rules)
    private val his = startingChoices

    private fun glance(
        at: String,
        choices: TodayChoices = his,
        place: Place = brooklyn,
        clock: HalachicClock = this.clock,
    ) = clock.atAGlance(place.at(at), place, choices)

    private val ComingRest.dates: List<LocalDate> get() = days.map { it.date }

    private fun havingTiles(vararg tiles: Tile) = his.copy(tiles = tiles.map(::PlacedTile))

    // Its Today, and the zmanim around the one that leads.

    @Test
    fun itsTodayIsTheAppsOwn() {
        for (at in LEADING_MATTERS.keys) {
            assertEquals(clock.today(brooklyn.at(at), brooklyn, his), glance(at).today, at)
        }
    }

    @Test
    fun betweenShemaAndTefillah() {
        val glance = glance("2026-12-29T10:00")
        assertEquals(LuachZman.LATEST_SHEMA, glance.passed?.zman)
        assertEquals(LuachZman.LATEST_SHACHARIS, assertIs<NextZman>(glance.today.leads).zman.zman)
        assertEquals(LuachZman.MIDDAY, glance.after?.zman)
    }

    @Test
    fun aLastTimeThatALaterShitaHasStillOpenLeadsAndHasNotPassed() {
        val choices = his.copy(shitos = his.shitos + shitosBy("mga-72-minutes", LuachZman.LATEST_SHEMA))
        val glance = glance("2026-12-29T09:10", choices)
        val lead = assertIs<NextZman>(glance.today.leads).zman
        assertEquals(LuachZman.LATEST_SHEMA to ZmanState.CAUTION, lead.zman to lead.state)
        assertEquals(LuachZman.MIDNIGHT, glance.passed?.zman)
        assertEquals(LuachZman.LATEST_SHACHARIS, glance.after?.zman)
    }

    @Test
    fun theZmanimAroundItAreOfTheDaysBesideItToo() {
        val evening = glance("2026-12-29T21:00")
        assertEquals(Zman.NIGHTFALL to LocalDate(2026, 12, 29), evening.passed?.run { zman to date })
        assertEquals(LuachZman.LATEST_SHEMA to LocalDate(2026, 12, 30), evening.after?.run { zman to date })
        val sunsets = glance("2026-12-29T12:00", his.copy(mayLead = setOf(Zman.SUNSET)))
        assertEquals(Zman.SUNSET to LocalDate(2026, 12, 28), sunsets.passed?.run { zman to date })
        assertEquals(Zman.SUNSET to LocalDate(2026, 12, 30), sunsets.after?.run { zman to date })
    }

    @Test
    fun whenTheLeadIsNoZmanTheNextZmanComesAfterIt() {
        val glance = glance("2027-05-16T21:40")
        assertIs<OmerCount>(glance.today.leads)
        assertEquals(glance.today.card<NextZman>().zman, glance.after)
    }

    @Test
    fun whenCandlesLeadAndMayBeNextTooAnotherZmanComesAfterThem() {
        val glance = glance("2027-01-01T13:00", his.copy(mayLead = his.mayLead + Zman.CANDLE_LIGHTING))
        assertIs<Candles>(glance.today.leads)
        assertEquals(Zman.SUNSET, glance.after?.zman)
    }

    @Test
    fun whenATimeOfChametzLeadsAnotherZmanComesAfterIt() {
        val chametz = setOf(LuachZman.LATEST_EATING_CHAMETZ, LuachZman.LATEST_BURNING_CHAMETZ)
        val choices = his.copy(mayLead = his.mayLead + chametz)
        for ((time, next) in listOf("09:20" to LuachZman.LATEST_SHEMA, "11:00" to LuachZman.MIDDAY)) {
            val glance = glance("2027-04-21T$time", choices)
            assertIs<Chametz>(glance.today.leads)
            assertEquals(next, glance.after?.zman, time)
        }
    }

    @Test
    fun theSoonestOfTheChametzTimesIsTheOneThatIsOverFirst() {
        fun chametzAt(at: Instant) = clock.today(at, brooklyn, his).card<Chametz>()
        val eating = assertNotNull(chametzAt(brooklyn.at("2027-04-21T09:20")).soonest)
        assertEquals(LuachZman.LATEST_EATING_CHAMETZ, eating.zman)
        val burning = assertNotNull(chametzAt(checkNotNull(eating.openUntil)).soonest)
        assertEquals(LuachZman.LATEST_BURNING_CHAMETZ, burning.zman)
        assertNull(chametzAt(checkNotNull(burning.openUntil)).soonest)
    }

    // His zmanim.

    @Test
    fun hisZmanimAreInTheOrderOfTheDay() {
        val glance = glance("2026-12-29T08:10", his.copy(tiles = StartingToday.TILES.reversed()))
        assertEquals(StartingToday.TILES.map { it.tile }, glance.zmanim.map { it.zman })
        val times = glance.zmanim.map { checkNotNull(it.at) }
        assertEquals(times.sorted(), times)
        assertTrue(assertIs<NextZman>(glance.today.leads).zman in glance.zmanim)
    }

    @Test
    fun aZmanWithNoTimeIsLast() {
        val zmanim = glance("2026-12-20T10:00", place = TestPlaces.longyearbyen).zmanim
        assertEquals(listOf(LuachZman.MIDDAY, LuachZman.MIDNIGHT), zmanim.take(2).map { it.zman })
        assertEquals(StartingToday.TILES.size, zmanim.size)
        assertTrue(zmanim.drop(2).all { it.at == null })
    }

    @Test
    fun fromNightfallTheyAreTheComingDays() {
        val (tonights, comings) = glance("2026-12-29T21:00").zmanim.partition { it.zman == LuachZman.MIDNIGHT }
        assertEquals(LocalDate(2026, 12, 29) to false, tonights.single().run { date to isOfAnotherDay })
        assertEquals(StartingToday.TILES.size - 1, comings.size)
        assertTrue(comings.all { it.date == LocalDate(2026, 12, 30) && it.isOfAnotherDay })
    }

    @Test
    fun withNoZmanAmongHisTilesTheListIsTheStartingOne() {
        val at = "2026-12-29T08:10"
        assertEquals(glance(at).zmanim, glance(at, havingTiles(Widget.MOLAD)).zmanim)
        // Misheyakir is off by the Gra's preset.
        assertEquals(glance(at).zmanim, glance(at, havingTiles(LuachZman.MISHEYAKIR)).zmanim)
        assertEquals(listOf(Zman.SUNSET), glance(at, havingTiles(Widget.MOLAD, Zman.SUNSET)).zmanim.map { it.zman })
    }

    @Test
    fun theNextOfHisZmanimCanBeOneThatTheBannerPassesBy() {
        val glance = glance("2026-12-29T13:00")
        assertEquals(LuachZman.PLAG_HAMINCHA, glance.next?.zman)
        assertEquals(Zman.SUNSET, assertIs<NextZman>(glance.today.leads).zman.zman)
    }

    @Test
    fun aZmanOverByHisShitaThatAnotherHasStillOpenIsTheNextOfHisZmanim() {
        val choices = his.copy(shitos = his.shitos + shitosBy("mga-72-minutes", LuachZman.LATEST_SHEMA))
        val next = assertNotNull(glance("2026-12-29T09:10", choices).next)
        assertEquals(LuachZman.LATEST_SHEMA to ZmanState.CAUTION, next.zman to next.state)
    }

    @Test
    fun onceAllOfHisZmanimAreOverNoneIsNext() {
        val sunrise = havingTiles(Zman.SUNRISE)
        assertEquals(Zman.SUNRISE, glance("2026-12-29T07:00", sunrise).next?.zman)
        assertNull(glance("2026-12-29T13:00", sunrise).next)
    }

    // The Shabbos or Yom Tov.

    @Test
    fun inTheMiddleOfTheWeekItIsTheComingShabbos() {
        val rest = glance("2026-12-29T12:00").rest
        assertEquals(LocalDate(2027, 1, 2), rest.days.single().date)
        assertEquals(brooklyn.at("2027-01-01T16:21"), rest.candles.at)
        assertEquals(LocalDate(2027, 1, 2) to brooklyn.at("2027-01-02T17:26"), rest.ends.run { day.date to at })
        assertEquals(JewishCalendar.Parsha.SHEMOS, rest.parsha)
    }

    @Test
    fun aYomTovBeforeThatShabbosComesFirst() {
        // The last days of Pesach 5787 are Wednesday and Thursday.
        val rest = glance("2027-04-26T12:00").rest
        assertEquals(listOf(LocalDate(2027, 4, 28), LocalDate(2027, 4, 29)), rest.dates)
        assertEquals(LocalDate(2027, 4, 27), rest.candles.date)
        assertNull(rest.parsha)
        assertEquals(listOf(LocalDate(2027, 5, 1)), glance("2027-04-30T12:00").rest.dates)
    }

    @Test
    fun threeDaysInARowAreOne() {
        // Pesach 5787 is Thursday and Friday.
        val eve = glance("2027-04-21T09:20")
        val days = listOf(LocalDate(2027, 4, 22), LocalDate(2027, 4, 23), LocalDate(2027, 4, 24))
        assertEquals(days, eve.rest.dates)
        assertEquals(LocalDate(2027, 4, 21), eve.rest.candles.date)
        assertEquals(days.last(), eve.rest.ends.day.date)
        val candles = eve.today.card<Candles>()
        assertEquals(candles.zman to candles.ends, eve.rest.run { this.candles to ends })
        assertEquals(days, glance("2027-04-23T12:00").rest.dates)
        // Rosh Hashana 5785 was on the same days of the week, and its Shabbos has a parsha.
        assertEquals(JewishCalendar.Parsha.HAAZINU, glance("2024-10-02T12:00").rest.parsha)
    }

    /** At each time the day of the candles that it has, and whether they are lit already. */
    private fun assertCandles(
        place: Place,
        vararg expected: Pair<String, Pair<LocalDate, ZmanState>>,
    ) {
        for ((at, candles) in expected) {
            val shown = glance(at, place = place).rest.candles
            assertEquals(candles, shown.date to shown.state, "$at at ${place.label}")
        }
    }

    @Test
    fun onYomTovBeforeShabbosTheNextCandlesAreThoseOfFriday() {
        // Pesach 5787 is Thursday and Friday; in Eretz Yisroel Friday is Chol HaMoed.
        val (wednesday, friday) = LocalDate(2027, 4, 21) to LocalDate(2027, 4, 23)
        assertCandles(
            brooklyn,
            "2027-04-21T12:00" to (wednesday to ZmanState.AHEAD),
            "2027-04-21T19:22" to (wednesday to ZmanState.AHEAD),
            // Until shkiah, as on an ordinary Friday.
            "2027-04-21T19:26" to (wednesday to ZmanState.PASSED),
            "2027-04-21T19:40" to (wednesday to ZmanState.PASSED),
            "2027-04-21T19:42" to (friday to ZmanState.AHEAD),
            "2027-04-22T12:00" to (friday to ZmanState.AHEAD),
            // Those of the second night are lit after nightfall.
            "2027-04-22T19:30" to (friday to ZmanState.AHEAD),
            "2027-04-22T23:00" to (friday to ZmanState.AHEAD),
            "2027-04-23T19:20" to (friday to ZmanState.AHEAD),
            "2027-04-23T19:30" to (friday to ZmanState.PASSED),
            "2027-04-24T12:00" to (friday to ZmanState.PASSED),
        )
        assertEquals(brooklyn.at("2027-04-23T19:25"), glance("2027-04-22T12:00").rest.candles.at)
        assertEquals(LocalDate(2027, 4, 27), glance("2027-04-24T23:00").rest.candles.date)
        assertCandles(
            TestPlaces.jerusalem,
            "2027-04-21T12:00" to (wednesday to ZmanState.AHEAD),
            "2027-04-22T12:00" to (wednesday to ZmanState.PASSED),
            "2027-04-22T23:00" to (friday to ZmanState.AHEAD),
            "2027-04-24T12:00" to (friday to ZmanState.PASSED),
        )
    }

    @Test
    fun withNoOtherCandlesBeforeSunsetTheFirstStay() {
        val evenings =
            mapOf(
                "an ordinary Shabbos" to LocalDate(2027, 1, 1),
                "the last days of Pesach, Wednesday and Thursday" to LocalDate(2027, 4, 27),
                "Shabbos, then Pesach on Sunday and Monday" to LocalDate(2025, 4, 11),
            )
        for ((name, eve) in evenings) {
            val days = glance("${eve}T12:00").rest.dates
            assertEquals(eve, days.first().eveningBefore(), name)
            for (at in days.flatMap { listOf("${it.eveningBefore()}T23:00", "${it}T12:00") }) {
                assertCandles(brooklyn, at to (eve to ZmanState.PASSED))
            }
        }
    }

    @Test
    fun itStaysUntilHisHavdalah() {
        val shabbos = LocalDate(2027, 1, 2)
        val ends = checkNotNull(glance("2027-01-01T20:00").rest.ends.at)
        val early = HalachicClock(ZmanimPreset.BAAL_HATANYA.rules)
        for (clock in listOf(clock, early)) {
            assertEquals(listOf(shabbos), clock.atAGlance(ends - 1.minutes, brooklyn, his).rest.dates)
            assertEquals(listOf(shabbos.plusDays(7)), clock.atAGlance(ends, brooklyn, his).rest.dates)
        }
        // An early tzeis turns the day before Shabbos is out.
        val still = glance(EARLY_TZEIS, clock = early)
        assertTrue(still.today.isNight)
        assertEquals(listOf(shabbos), still.rest.dates)
    }

    @Test
    fun inTheFarNorthItHasItsDaysThoughNoTimes() {
        val longyearbyen = TestPlaces.longyearbyen
        val shabbos = LocalDate(2026, 12, 26)
        val rest = glance("2026-12-20T10:00", place = longyearbyen).rest
        assertEquals(listOf(shabbos), rest.dates)
        assertEquals(LocalDate(2026, 12, 25) to null, rest.candles.run { date to at })
        assertEquals(shabbos to null, rest.ends.run { day.date to at })
        // Then it is over by the window's own end.
        val end = clock.restWindows(shabbos, shabbos, longyearbyen).single().end
        assertEquals(listOf(shabbos), clock.atAGlance(end - 1.minutes, longyearbyen, his).rest.dates)
        assertEquals(listOf(shabbos.plusDays(7)), clock.atAGlance(end, longyearbyen, his).rest.dates)
    }

    @Test
    fun whereTheSunNeverSetsItsTimesAreThoseThatStandInTheirPlace() {
        val rest = glance("2026-06-21T12:00", place = TestPlaces.tromso).rest
        assertEquals(listOf(LocalDate(2026, 6, 27)), rest.dates)
        assertNotNull(rest.candles.at)
        assertFalse(rest.candles.isReached)
        assertNotNull(rest.ends.at)
    }

    @Test
    fun whereTheSunNeverSetsTheNextCandlesComeAtTheSunsetThatStandsInItsPlace() {
        // Shavuos 5787 is Friday and Shabbos.
        val (thursday, friday) = LocalDate(2027, 6, 10) to LocalDate(2027, 6, 11)
        val tromso = TestPlaces.tromso
        val day = clock.sunDay(thursday, tromso)
        assertEquals(SunKind.NEVER_SETS, day.kind)
        val (lighting, sunset) = listOf(Zman.CANDLE_LIGHTING, Zman.SUNSET).map { checkNotNull(it.on(day.times)) }
        val expected =
            mapOf(
                lighting - 1.minutes to (thursday to ZmanState.AHEAD),
                lighting to (thursday to ZmanState.PASSED),
                sunset - 1.minutes to (thursday to ZmanState.PASSED),
                sunset to (friday to ZmanState.AHEAD),
                tromso.at("2027-06-11T12:00") to (friday to ZmanState.AHEAD),
                tromso.at("2027-06-12T12:00") to (friday to ZmanState.PASSED),
            )
        val shown =
            expected.mapValues { (at) ->
                clock
                    .atAGlance(at, tromso, his)
                    .rest.candles
                    .run { date to state }
            }
        assertEquals(expected, shown)
    }

    @Test
    fun whereTheSunNeverRisesTheFirstCandlesStayWithNoTime() {
        val south = TestPlaces.tromso.run { copy(latitude = -latitude) }
        for (at in listOf("2027-06-10T12:00", "2027-06-11T12:00")) {
            val candles = glance(at, place = south).rest.candles
            assertEquals(SunKind.NEVER_RISES, candles.sun, at)
            assertEquals(LocalDate(2027, 6, 10) to null, candles.run { date to this.at }, at)
        }
    }

    @Test
    fun everyNightOfAYearHasOneToComeWithinTheWeek() {
        val nights = 0..365 step if (thorough) 1 else 13
        for (place in TestPlaces.run { listOf(brooklyn, helsinki, tromso, longyearbyen) }) {
            for (night in nights) {
                val now = place.at("2027-01-01T23:30") + night.days
                val rest = clock.atAGlance(now, place, his).rest
                val at = "$now at ${place.label}"
                assertTrue(rest.ends.at?.let { it > now } != false, at)
                assertTrue(rest.dates.first() <= place.dateOf(now).plusDays(7), at)
                assertTrue(rest.dates.last() >= place.dateOf(now).eveningBefore(), at)
            }
        }
    }
}
