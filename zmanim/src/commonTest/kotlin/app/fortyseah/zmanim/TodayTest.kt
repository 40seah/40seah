package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.EARLY_TZEIS
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.at
import app.fortyseah.testing.thorough
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The zmanim app's Today: the day it is, which cards the banner has, which leads, and what each tile says. */
class TodayTest {
    private val brooklyn = TestPlaces.brooklyn
    private val gra = ZmanimPreset.GRA
    private val clock = HalachicClock(gra.rules)
    private val his =
        TodayChoices(
            gra.chosen,
            ChanukahLighting.NIGHTFALL,
            StartingToday.MAY_LEAD,
            StartingToday.TILES,
            seen = emptySet(),
            facing = FacingChoice(),
        )
    private val tanya = ZmanimPreset.BAAL_HATANYA

    private fun today(
        at: String,
        choices: TodayChoices = his,
        place: Place = brooklyn,
    ) = clock.today(place.at(at), place, choices)

    private fun Today.kinds(): List<KClass<out Matter>> = cards.map { it.matter::class }

    private val Today.leads: Matter get() = cards[leader].matter

    private inline fun <reified M : Matter> Today.card(): M = assertIs<M>(cards.first { it.matter is M }.matter)

    private inline fun <reified F : TileFact> Today.fact(): F = assertIs<F>(tiles.first { it.fact is F }.fact)

    private fun tile(tile: Tile) = his.copy(tiles = listOf(PlacedTile(tile, isPinned = true)))

    private fun withPinned(tile: Tile) =
        his.copy(tiles = StartingToday.TILES.map { it.copy(isPinned = it.tile == tile) })

    private fun byShita(
        key: String,
        vararg zmanim: LuachZman,
    ) = his.copy(shitos = his.shitos + shitosBy(key, *zmanim))

    private fun Today.tileOf(zman: DayZman) =
        tiles.map { it.fact }.filterIsInstance<ZmanFact>().firstOrNull {
            it.zman == zman
        }

    @Test
    fun theCompassTileSaysWhichWayHeFacesByHisChoice() {
        val byTheGlobe = FacingChoice(Line.SHORTEST, Mark.YERUSHALAYIM)
        val fact = today("2026-12-29T08:10", tile(Widget.COMPASS).copy(facing = byTheGlobe)).fact<Facing>()
        assertEquals(brooklyn.facing(byTheGlobe), fact)
    }

    // The spec's own moments.

    @Test
    fun onAnOrdinaryMorningTheNextZmanIsTheOnlyCard() {
        val today = today("2026-12-29T08:10")
        assertEquals(listOf<KClass<out Matter>>(NextZman::class), today.kinds())
        assertEquals(LuachZman.LATEST_SHEMA, assertIs<NextZman>(today.leads).zman.zman)
        assertEquals(LocalDate(2026, 12, 29), today.day.date)
        assertFalse(today.isNight)
    }

    @Test
    fun atNightTheOmerLeadsBetweenTheNextZmanAndKiddushLevana() {
        val today = today("2027-05-16T21:40")
        assertEquals(listOf(NextZman::class, OmerCount::class, KiddushLevana::class), today.kinds())
        assertEquals(OmerCount(Omer(25), isNight = true, tonight = null), today.leads)
        assertTrue(today.isNight)
        assertEquals(LocalDate(2027, 5, 17), today.day.date)
        assertEquals(LocalDate(2027, 5, 16), today.evening)
    }

    @Test
    fun aPolarWinterHasItsNightAndItsDawnByEveryAlos() {
        val tromso = TestPlaces.tromso
        for (alos in LuachZman.DAWN.library.all) {
            val choices = byShita(alos.key, LuachZman.DAWN)
            val night = today("2025-12-23T01:00", choices, tromso)
            assertTrue(night.isNight, alos.key)
            assertEquals(LocalDate(2025, 12, 22), night.evening, alos.key)
            assertEquals(Sky.NIGHT, night.sky, alos.key)
            val morning = today("2025-12-23T07:30", choices, tromso)
            assertFalse(morning.isNight, alos.key)
            assertEquals(Sky.DAWN, morning.sky, alos.key)
        }
    }

    @Test
    fun onErevShabbosHadlakasNeirosLeads() {
        val today = today("2027-01-01T13:09")
        // It is Shabbos Mevorchim of Shevat too, which never leads.
        assertEquals(listOf(NextZman::class, Candles::class, ShabbosMevorchim::class), today.kinds())
        val candles = assertIs<Candles>(today.leads)
        assertEquals(brooklyn.at("2027-01-01T16:21"), candles.zman.at)
        assertTrue(candles.isForShabbos)
        assertEquals(LocalDate(2027, 1, 2), candles.ends.day.date)
        assertEquals(brooklyn.at("2027-01-02T17:26"), candles.ends.at)
    }

    @Test
    fun onErevPesachTheChametzTimesLeadUntilTheyAreOver() {
        val morning = today("2027-04-21T09:20")
        assertEquals(listOf(NextZman::class, Chametz::class, Candles::class), morning.kinds())
        val deadlines = assertIs<Chametz>(morning.leads).deadlines.map { (zman, _) -> zman }
        assertEquals(
            listOf(LuachZman.LATEST_EATING_CHAMETZ, LuachZman.LATEST_BURNING_CHAMETZ),
            deadlines.map { it.zman },
        )
        val burning = checkNotNull(deadlines.last().at)
        // It stops leading at its own minute, and keeps its place in the row until candles are lit.
        val after = clock.today(burning, brooklyn, his)
        assertEquals(morning.kinds(), after.kinds())
        assertIs<Candles>(after.leads)
        assertIs<Chametz>(clock.today(burning - 1.minutes, brooklyn, his).leads)
        val lit = checkNotNull(morning.card<Candles>().zman.at)
        assertEquals(listOf<KClass<out Matter>>(NextZman::class), clock.today(lit, brooklyn, his).kinds())
    }

    @Test
    fun aTimeOfChametzThatIsOverByHisShitaAloneLeadsUntilNoneIsOpen() {
        val both = arrayOf(LuachZman.LATEST_EATING_CHAMETZ, LuachZman.LATEST_BURNING_CHAMETZ)
        val his = byShita("mga-72-minutes", *both)
        val (eating, burning) = assertIs<Chametz>(today("2027-04-21T09:20", his).leads).deadlines.map { it.first }
        val (_, burningByGra) = assertIs<Chametz>(today("2027-04-21T09:20").leads).deadlines.map { it.first }
        val between = assertIs<Chametz>(clock.today(checkNotNull(burning.at), brooklyn, his).leads)
        val (_, over) = between.deadlines.map { it.first }
        assertEquals(ZmanState.CAUTION, over.state)
        assertTrue(checkNotNull(over.openUntil) > checkNotNull(burning.at))
        assertTrue(checkNotNull(eating.at) < checkNotNull(burning.at))
        val last = checkNotNull(burningByGra.at)
        assertEquals(
            "gra",
            clock
                .today(last - 1.minutes, brooklyn, his)
                .card<Chametz>()
                .deadlines
                .last()
                .first.openBy
                ?.shita
                ?.key,
        )
        assertIs<Chametz>(clock.today(last - 1.minutes, brooklyn, his).leads)
        assertIs<Candles>(clock.today(last, brooklyn, his).leads)
    }

    @Test
    fun shabbosIsNotOverAtAnEarlyTzeisButAtItsOwnEnd() {
        val early = HalachicClock(tanya.rules)

        fun at(
            time: String,
            clock: HalachicClock = early,
        ) = clock.today(brooklyn.at(time), brooklyn, his)
        val still = at(EARLY_TZEIS)
        assertTrue(still.isNight)
        assertEquals(
            LocalDate(2027, 1, 2) to brooklyn.at("2027-01-02T17:26"),
            still.stillOn?.run { day.date to this.at },
        )
        assertNull(at("2027-01-02T17:26").stillOn)
        assertNull(at("2027-01-02T16:45").stillOn, "it is still day")
        assertNull(at("2027-01-02T17:26", clock).stillOn, "tzeis is not before it")
        // Shabbos before Yom Tov ends too, and so does Yom Tov itself.
        assertEquals(LocalDate(2025, 4, 12), at("2025-04-12T20:05").stillOn?.day?.date)
        assertEquals(LocalDate(2025, 4, 14), at("2025-04-14T20:08").stillOn?.day?.date)
        assertNull(at("2025-04-13T20:08").stillOn, "one day of Yom Tov goes into the next")
    }

    @Test
    fun aFastWhoseBeginningHasNoTimeHasACardWithItsEnd() {
        // 17 Tammuz 5786, where the sun does not set.
        val fast = assertIs<Fast>(today("2026-07-02T13:00", place = TestPlaces.tromso).leads)
        assertNull(fast.span.from)
        assertNull(fast.stretch)
        assertEquals(TestPlaces.tromso.at("2026-07-03T00:49"), fast.at)
    }

    @Test
    fun aFastWhoseEndHasNoTimeKeepsItsCardOnceItBegan() {
        // 10 Teves 5787, where the sun does not rise. This tzeis is by minutes, and has no time there.
        val ateretTorah = HalachicClock(ZmanimPreset.of(Authority.ATERET_TORAH.key).rules)

        fun fastAt(now: Instant) = ateretTorah.today(now, TestPlaces.tromso, his).card<Fast>()
        val begins = assertNotNull(fastAt(TestPlaces.tromso.at("2026-12-20T01:00")).at)
        val begun = fastAt(begins)
        assertTrue(begun.hasBegun)
        assertEquals(begins, begun.span.from)
        assertNull(begun.at)
        assertNull(begun.left)
        assertNull(begun.stretch)
        assertTrue(fastAt(TestPlaces.tromso.at("2026-12-20T13:00")).hasBegun)
    }

    @Test
    fun theEveningBeforeAFastItsBeginningLeadsAlsoOverTheLastNightOfKiddushLevana() {
        val today = today("2027-03-21T21:15")
        assertEquals(listOf(NextZman::class, Fast::class, KiddushLevana::class), today.kinds())
        val fast = assertIs<Fast>(today.leads)
        assertFalse(fast.hasBegun)
        assertEquals(brooklyn.at("2027-03-22T05:34"), fast.at)
        assertEquals(brooklyn.at("2027-03-22T19:51"), fast.span.until)
        assertTrue(today.card<KiddushLevana>().isLast)
        // Not before nightfall.
        assertFalse(Fast::class in today("2027-03-21T19:00").kinds())
    }

    @Test
    fun onTheDayVeseinTalUmatarBeginsItIsAnnouncedAndDoesNotLead() {
        val today = today("2027-12-05T14:10")
        assertEquals(listOf(NextZman::class, VeseinTalUmatar::class), today.kinds())
        assertEquals(Zman.SUNSET, assertIs<NextZman>(today.leads).zman.zman)
        assertEquals(CardLevel.ANNOUNCED, today.cards.last().level)
        // By day Kiddush Levana shows only on its last day, though its time is open.
        assertTrue(today("2027-12-05T18:00").kinds().contains(KiddushLevana::class))
    }

    // Each line of the rule.

    @Test
    fun onAFastItsEndLeadsWithHowMuchHasPassed() {
        val fast = assertIs<Fast>(today("2027-03-22T13:00").leads)
        assertTrue(fast.hasBegun)
        assertEquals(brooklyn.at("2027-03-22T19:51"), fast.at)
        assertEquals(6.hours + 51.minutes, fast.left)
        val (from, until, passed) = assertNotNull(fast.stretch)
        assertEquals(((13.hours - (5.hours + 34.minutes)) / (until - from)).toFloat(), passed, 0.001f)
        assertFalse(Fast::class in today("2027-03-22T19:51").kinds())
    }

    @Test
    fun aFastNamesNoDawnThatTheSunDoesNotReach() {
        // The night before 17 Tammuz 5786 the sun goes down 15.5 degrees in London, so 72 minutes stand in for 16.1.
        val fast = today("2026-07-01T23:30", place = TestPlaces.london).card<Fast>()
        assertNotNull(fast.at)
        assertFalse(fast.hasBegun)
        assertNull(fast.dawn)
        assertEquals(gra.shitos[LuachZman.DAWN], today("2027-03-21T21:00").card<Fast>().dawn)
    }

    @Test
    fun onAFridayFastCandlesLeadUntilTheyAreLitAndThenTheFastsEnd() {
        // 10 Teves 5784, Friday 22 December 2023.
        val afternoon = today("2023-12-22T13:00")
        assertTrue(afternoon.kinds().containsAll(listOf(Fast::class, Candles::class)))
        assertIs<Candles>(afternoon.leads)
        assertIs<Fast>(today("2023-12-22T16:20").leads)
    }

    @Test
    fun theDayBeforeTishaBavItsBeginningLeadsAndThenItsEnd() {
        val before = assertIs<Fast>(today("2027-08-11T16:00").leads)
        assertFalse(before.hasBegun)
        assertNull(before.dawn)
        assertEquals(brooklyn.at("2027-08-11T19:59"), before.at)
        for (night in listOf("2027-08-11T20:10", "2027-08-11T22:00")) {
            val begun = assertIs<Fast>(today(night).leads)
            assertTrue(begun.hasBegun)
            assertEquals(brooklyn.at("2027-08-12T20:43"), begun.at)
        }
    }

    @Test
    fun tishaBavPutOffToSundayComesInOnShabbosAndOtherFastsPutOffKeepToTheirDay() {
        val shabbos = today("2022-08-06T15:00")
        assertTrue(assertIs<Fast>(shabbos.leads).day.isTishaBavPutOff)
        // 17 Tammuz 5782 was kept on Sunday 17 July 2022.
        assertFalse(Fast::class in today("2022-07-15T22:00").kinds())
        assertIs<Fast>(today("2022-07-16T22:00").leads)
    }

    @Test
    fun chanukahLeadsFromAnHourBeforeLightingUntilAlos() {
        val lighting = brooklyn.at("2027-12-27T17:21")
        val before = clock.today(lighting - 61.minutes, brooklyn, his)
        assertIs<NextZman>(before.leads)
        assertEquals(4, before.card<Chanukah>().night)
        assertIs<Chanukah>(clock.today(lighting - 1.hours, brooklyn, his).leads)
        val lit = assertIs<Chanukah>(clock.today(lighting, brooklyn, his).leads)
        assertTrue(lit.isTimeToLight)
        assertEquals(4, assertIs<Chanukah>(today("2027-12-28T03:00").leads).night)
        val morning = today("2027-12-28T07:00")
        assertIs<NextZman>(morning.leads)
        assertEquals(5, morning.card<Chanukah>().night)
    }

    @Test
    fun onFridayOfChanukahCandlesLeadUntilTheyAreLit() {
        val friday = today("2027-12-24T13:09")
        assertEquals(listOf(NextZman::class, Candles::class, Chanukah::class, ShabbosMevorchim::class), friday.kinds())
        assertIs<Candles>(friday.leads)
        assertEquals(1, assertIs<Chanukah>(today("2027-12-24T16:20").leads).night)
        // From shkiah he cannot light any more, and on Motzei Shabbos the next night's lead again.
        for (night in listOf("2027-12-24T16:40", "2027-12-24T20:00")) {
            assertIs<NextZman>(today(night).leads)
            assertEquals(1, today(night).card<Chanukah>().night)
        }
        assertEquals(2, assertIs<Chanukah>(today("2027-12-25T20:00").leads).night)
        // The eighth day has no night to light after it.
        assertFalse(Chanukah::class in today("2028-01-01T13:00").kinds())
    }

    @Test
    fun byDayTheOmerIsInTheRowWithTonightsNumberAndDoesNotLead() {
        val today = today("2027-05-16T09:00")
        assertIs<NextZman>(today.leads)
        assertEquals(OmerCount(Omer(24), isNight = false, tonight = Omer(25)), today.card<OmerCount>())
        // Shavuos is on 11 June 2027.
        assertNull(today("2027-06-10T12:00").card<OmerCount>().tonight)
    }

    @Test
    fun theLastNightOfKiddushLevanaLeadsUntilItsTimeEnds() {
        // The month of Shevat 5787, by the Gra's shitos: it ends on the night of 21 January 2027.
        val night = today("2027-01-21T18:40")
        val month = assertIs<KiddushLevana>(night.leads)
        assertTrue(month.isLast)
        assertEquals(1, month.nightsLeft)
        val until = checkNotNull(month.span.until)
        assertEquals(LocalDate(2027, 1, 21), month.nights.last().first)
        assertIs<KiddushLevana>(clock.today(until - 1.minutes, brooklyn, his).leads)
        assertFalse(KiddushLevana::class in clock.today(until, brooklyn, his).kinds())
        // By day it is in the row on its last day alone, and does not lead.
        val lastDay = today("2027-01-21T13:00")
        assertIs<NextZman>(lastDay.leads)
        assertTrue(lastDay.card<KiddushLevana>().isLast)
        assertFalse(KiddushLevana::class in today("2027-01-20T13:00").kinds())
        val earlier = today("2027-01-19T18:40")
        assertIs<NextZman>(earlier.leads)
        assertEquals(3, earlier.card<KiddushLevana>().nightsLeft)
    }

    @Test
    fun theMoonGrowsThroughTheNightsOfKiddushLevana() {
        val month = today("2027-01-19T18:40").card<KiddushLevana>()
        val moons = month.nights.map { (_, moon) -> moon }
        assertEquals(moons.sorted(), moons)
        // From 7 days after the molad to a half of the month.
        assertTrue(moons.first() > 0.2f && moons.last() in 0.45f..0.52f, "$moons")
    }

    @Test
    fun shabbosMevorchimTellsTheMoladAndRoshChodesh() {
        val month = today("2027-12-24T13:09").card<ShabbosMevorchim>()
        assertEquals(LocalDate(2027, 12, 25), month.shabbos)
        assertEquals(listOf(LocalDate(2027, 12, 30), LocalDate(2027, 12, 31)), month.roshChodesh)
        assertEquals(Molad(LocalDate(2027, 12, 28), isAtNight = false, LocalTime(8, 43), chalakim = 17), month.molad)
        assertEquals(LocalDate(2027, 12, 28), month.moons[checkNotNull(month.moladDay)].first)
        // A molad on Thursday night is of Friday.
        val shevat = today("2027-01-01T13:09").card<ShabbosMevorchim>()
        assertEquals(LocalDate(2027, 1, 8), shevat.moons[checkNotNull(shevat.moladDay)].first)
        assertEquals(Molad(LocalDate(2027, 1, 7), isAtNight = true, LocalTime(23, 55), chalakim = 5), shevat.molad)
        // One after 12 AM is of the night that began the evening before.
        val iyar = today("2027-05-07T13:09", tile(Widget.MOLAD)).fact<ComingMolad>().molad
        assertEquals(true to LocalDate(2027, 5, 5), iyar.isAtNight to iyar.date)
        assertTrue(ShabbosMevorchim::class in today("2027-01-02T12:00").kinds())
        assertFalse(ShabbosMevorchim::class in today("2027-01-01T19:00").kinds())
    }

    @Test
    fun veseinTalUmatarStaysThreeDaysUntilHeHasSeenIt() {
        val coming = today("2027-12-05T14:10").cards.last().coming
        val seen = his.copy(seen = setOf(coming))
        for (night in listOf("2027-12-05T14:10", "2027-12-05T23:00")) {
            assertTrue(VeseinTalUmatar::class in today(night, seen).kinds(), night)
        }
        for (later in listOf("2027-12-06T09:00", "2027-12-07T23:00")) {
            assertFalse(today(later).card<VeseinTalUmatar>().isTonight, later)
            assertFalse(VeseinTalUmatar::class in today(later, seen).kinds(), later)
        }
        assertFalse(VeseinTalUmatar::class in today("2027-12-08T09:00").kinds())
    }

    @Test
    fun inEretzYisraelVeseinTalUmatarBeginsInCheshvan() {
        val today = today("2027-11-06T20:00", place = TestPlaces.jerusalem)
        assertTrue(today.card<VeseinTalUmatar>().isTonight)
        assertFalse(VeseinTalUmatar::class in today("2027-12-05T14:10", place = TestPlaces.jerusalem).kinds())
    }

    @Test
    fun aCardIsAnnouncedUntilItsComingWasSeen() {
        val new = today("2027-05-16T21:40")
        assertEquals(listOf(CardLevel.ANNOUNCED, CardLevel.LEADS, CardLevel.ANNOUNCED), new.cards.map { it.level })
        val seen = his.copy(seen = new.cards.map { it.coming }.toSet())
        assertEquals(
            listOf(CardLevel.QUIET, CardLevel.LEADS, CardLevel.QUIET),
            today("2027-05-16T21:40", seen).cards.map { it.level },
        )
        // The Omer was seen for all of this year, and Kiddush Levana for this month.
        val nextMonth = today("2027-06-14T22:00", seen).cards.associate { it.matter::class to it.level }
        assertEquals(CardLevel.ANNOUNCED, nextMonth[KiddushLevana::class])
        assertEquals(CardLevel.QUIET, today("2027-05-20T09:00", seen).cards.first { it.matter is OmerCount }.level)
    }

    @Test
    fun onErevPesachOfShabbosNoCandlesAreLitBeforeShkiah() {
        // 14 Nisan 5805 is Shabbos 1 April 2045.
        val shabbos = today("2045-04-01T09:00")
        assertIs<Chametz>(shabbos.leads)
        assertFalse(Candles::class in shabbos.kinds())
        val friday = today("2045-03-31T09:00")
        assertFalse(Chametz::class in friday.kinds())
        // Shabbos goes into Yom Tov, which ends after two days.
        assertEquals(LocalDate(2045, 4, 3), assertIs<Candles>(friday.leads).ends.day.date)
        assertFalse(assertIs<Candles>(today("2027-06-10T13:00").leads).isForShabbos)
    }

    // The next zman.

    @Test
    fun aZmanThatIsOverByHisShitaIsStillNextWhileALaterOneIsOpen() {
        val magenAvraham = byShita("mga-72-minutes", LuachZman.LATEST_SHEMA)
        val at = checkNotNull(today("2026-12-29T08:10", magenAvraham).card<NextZman>().zman.at)
        val over = clock.today(at + 5.minutes, brooklyn, magenAvraham).card<NextZman>().zman
        assertEquals(LuachZman.LATEST_SHEMA, over.zman)
        assertEquals(ZmanState.CAUTION, over.state)
        // The first that closes after his.
        assertEquals("mga-72-seasonal-minutes", over.openBy?.shita?.key)
        assertEquals(5.minutes, over.away)
        // The Gra's is the last of the common ones, and then the next is tefillah's.
        val gra = checkNotNull(today("2026-12-29T08:10").card<NextZman>().zman.at)
        assertEquals(
            LuachZman.LATEST_SHACHARIS,
            clock
                .today(gra, brooklyn, magenAvraham)
                .card<NextZman>()
                .zman.zman,
        )
    }

    @Test
    fun theSoonerOfTwoOpenLastTimesIsNext() {
        // By the Magen Avraham's 16.1 degrees tefillah is over while Krias Shema by the Gra is still open.
        val choices = byShita("mga-16.1-degrees", LuachZman.LATEST_SHEMA, LuachZman.LATEST_SHACHARIS)
        val day = LocalDate(2026, 12, 29)
        val shemaByGra =
            checkNotNull(
                clock
                    .today(brooklyn.at("2026-12-29T08:00"), brooklyn, his)
                    .card<NextZman>()
                    .zman.at,
            )
        val next = clock.today(shemaByGra - 1.minutes, brooklyn, choices).card<NextZman>().zman
        assertEquals(LuachZman.LATEST_SHEMA to day, next.zman to next.date)
    }

    @Test
    fun atNightTheNextIsChatzosHalaylahAndThenTheMorningsKriasShema() {
        val evening = today("2026-12-29T18:30").card<NextZman>().zman
        assertEquals(LuachZman.MIDNIGHT to LocalDate(2026, 12, 29), evening.zman to evening.date)
        assertFalse(evening.isOfAnotherDay)
        val chatzos = checkNotNull(evening.at)
        val after = clock.today(chatzos, brooklyn, his).card<NextZman>().zman
        assertEquals(LuachZman.LATEST_SHEMA to LocalDate(2026, 12, 30), after.zman to after.date)
    }

    @Test
    fun onlyTheZmanimHeAllowsTakeTheBannerAndAnyOneWhereNoneOfThemComes() {
        val netz = his.copy(mayLead = his.mayLead + Zman.SUNRISE)
        assertEquals(Zman.SUNRISE, today("2026-12-29T06:30", netz).card<NextZman>().zman.zman)
        assertEquals(
            LuachZman.DAWN,
            today("2026-12-29T05:00", his.copy(mayLead = emptySet())).card<NextZman>().zman.zman,
        )
    }

    // The tiles.

    @Test
    fun theZmanInTheBannerIsNotAlsoATileUnlessHePinnedIt() {
        val at = "2026-12-29T08:10"
        assertNull(today(at).tileOf(LuachZman.LATEST_SHEMA))
        assertEquals(StartingToday.TILES.size - 1, today(at).tiles.size)
        assertNotNull(today(at, withPinned(LuachZman.LATEST_SHEMA)).tileOf(LuachZman.LATEST_SHEMA))
        // Where another card leads it is a tile, and the next one is marked.
        val friday = "2027-01-01T13:09"
        assertEquals(StartingToday.TILES.size, today(friday).tiles.size)
        for (choices in listOf(his, withPinned(LuachZman.PLAG_HAMINCHA))) {
            val soonest = today(friday, choices).tiles.single { it.isNext }
            assertEquals(LuachZman.PLAG_HAMINCHA, soonest.zman?.zman, "it is the first to come, pinned or not")
        }
        assertTrue(today(at).tiles.none { it.isNext })
    }

    @Test
    fun atNightfallTheTilesAreTheComingDaysButForTonightsChatzos() {
        val shkiah = checkNotNull(today("2026-12-29T08:10").tileOf(Zman.SUNSET)?.at)
        val nightfall = checkNotNull(today("2026-12-29T08:10").tileOf(Zman.NIGHTFALL)?.at)
        val dusk = clock.today(nightfall - 1.minutes, brooklyn, his)
        assertEquals(ZmanState.PASSED to shkiah, dusk.tileOf(Zman.SUNSET)?.run { state to at })
        val pinned = his.copy(tiles = StartingToday.TILES.map { it.copy(isPinned = true) })
        val night = clock.today(nightfall, brooklyn, pinned)
        val dates = night.tiles.map { it.fact as ZmanFact }.associate { it.zman to it.date }
        assertEquals(LocalDate(2026, 12, 29), dates[LuachZman.MIDNIGHT])
        assertEquals(setOf(LocalDate(2026, 12, 30)), (dates - LuachZman.MIDNIGHT).values.toSet())
        assertTrue(night.tiles.map { it.fact as ZmanFact }.all { it.isOfAnotherDay == (it.zman != LuachZman.MIDNIGHT) })
        // After 12 AM they are of the civil day the clock shows.
        assertTrue(today("2026-12-30T01:00", pinned).tiles.none { (it.fact as ZmanFact).isOfAnotherDay })
    }

    @Test
    fun aZmanTellsHowMuchLaterItIsThanTheDayBeforeAlsoWhereTheClocksChange() {
        assertEquals(1.minutes, today("2027-01-15T08:00").tileOf(Zman.SUNSET)?.change)
        // Clocks go forward on 14 March 2027, and shkiah with them.
        assertEquals(61.minutes, today("2027-03-14T12:00").tileOf(Zman.SUNSET)?.change)
        val pinned =
            today("2027-01-15T20:00", tile(LuachZman.MIDNIGHT))
        assertTrue(checkNotNull(pinned.tileOf(LuachZman.MIDNIGHT)?.change).absoluteValue <= 1.minutes)
    }

    @Test
    fun aZmanThatIsNotOfEveryDayIsTheNextOneThereIs() {
        val monday = today("2026-12-28T12:00", tile(Zman.CANDLE_LIGHTING)).fact<ZmanFact>()
        assertEquals(LocalDate(2027, 1, 1), monday.date)
        assertNull(monday.change)
        // An early tzeis turns the day before Shabbos is out, and its havdalah is still to come.
        val motzei = HalachicClock(tanya.rules).today(brooklyn.at(EARLY_TZEIS), brooklyn, tile(Zman.HAVDALAH))
        assertTrue(motzei.isNight)
        assertEquals(LocalDate(2027, 1, 2), motzei.fact<ZmanFact>().date)
        // After Motzei Shabbos the next one is nine days on, where a Yom Tov of two days follows Shabbos.
        assertEquals(LocalDate(2025, 4, 14), today("2025-04-06T12:00", tile(Zman.HAVDALAH)).fact<ZmanFact>().date)
    }

    @Test
    fun theNextZmanIsATileOfItsOwnWhereHeHasItAlsoWhileItLeads() {
        val follows = his.copy(tiles = listOf(PlacedTile(Widget.NEXT_ZMAN)))
        assertEquals(
            LuachZman.LATEST_SHEMA,
            today("2026-12-29T08:10", follows)
                .tiles
                .single()
                .zman
                ?.zman,
        )
    }

    @Test
    fun aZmanThatIsOffHasNoTile() {
        assertEquals(emptyList(), today("2026-12-29T08:10", tile(LuachZman.MISHEYAKIR)).tiles)
        assertEquals(emptyList(), today("2026-12-29T08:10", tile(LuachZman.MISHEYAKIR)).cards.drop(1))
    }

    @Test
    fun theWidgetsTellTheDaysOwnFacts() {
        val at = "2026-12-29T08:10"
        assertEquals("Shemos", parshaName(today(at, tile(Widget.PARSHA)).fact<ComingParsha>().parsha, inHebrew = false))
        // On Shabbos, from its night on, it is that Shabbos's own.
        for (shabbos in listOf("2027-01-01T20:00", "2027-01-02T12:00")) {
            assertEquals("Shemos", parshaName(today(shabbos, tile(Widget.PARSHA)).fact<ComingParsha>().parsha, false))
        }
        assertEquals(
            "Vaera",
            parshaName(today("2027-01-02T20:00", tile(Widget.PARSHA)).fact<ComingParsha>().parsha, false),
        )
        // Also after an early tzeis, until Shabbos is out.
        val still = HalachicClock(tanya.rules).today(brooklyn.at(EARLY_TZEIS), brooklyn, tile(Widget.PARSHA))
        assertEquals("Shemos", parshaName(still.fact<ComingParsha>().parsha, inHebrew = false))
        assertEquals(LocalDate(2027, 1, 7), today(at, tile(Widget.MOLAD)).fact<ComingMolad>().molad.date)
        assertEquals(LuachZman.LATEST_SHEMA, today(at, tile(Widget.NEXT_ZMAN)).fact<NextZman>().zman.zman)
        // 19 Teves: this month's Kiddush Levana is over, and the coming month's shows.
        val month = today(at, tile(Widget.KIDDUSH_LEVANA)).fact<KiddushLevana>()
        assertEquals(LocalDate(2027, 1, 14), month.nights.first().first)
        assertNull(month.tonight)
        // The second night of Pesach 5787 is 22 April 2027.
        assertEquals(LocalDate(2027, 4, 22), today(at, tile(Widget.OMER)).fact<OmerToCome>().evening)
        assertEquals(24, today("2027-05-16T09:00", tile(Widget.OMER)).fact<OmerCount>().count.day)
        assertEquals(LocalDate(2028, 4, 11), today("2027-06-14T09:00", tile(Widget.OMER)).fact<OmerToCome>().evening)
    }

    @Test
    fun atNightTheLearningIsTomorrowsAndMarkedSoUntilThen() {
        for (limud in Limud.entries) {
            for ((at, day, isMarked) in listOf(
                Triple("2026-12-29T08:10", 29, false),
                Triple("2026-12-29T21:00", 30, true),
                Triple("2026-12-30T01:00", 30, false),
            )) {
                val reading = today(at, tile(limud)).fact<DailyReading>()
                assertEquals(
                    Triple(limud, LocalDate(2026, 12, day), isMarked),
                    Triple(reading.limud, reading.day.date, reading.isOfAnotherDay),
                    at,
                )
            }
        }
    }

    @Test
    fun netzToTheSecondIsNotRoundedAndGoesOnToTheNextOne() {
        val exact = { date: LocalDate -> checkNotNull(clock.sunDay(date, brooklyn).times.sunrise) }
        val before = today("2026-12-29T06:30", tile(Widget.SUNRISE_TO_THE_SECOND)).fact<SunriseToTheSecond>()
        assertEquals(SunriseToTheSecond(exact(LocalDate(2026, 12, 29)), isOfAnotherDay = false), before)
        val after = today("2026-12-29T08:10", tile(Widget.SUNRISE_TO_THE_SECOND)).fact<SunriseToTheSecond>()
        assertEquals(SunriseToTheSecond(exact(LocalDate(2026, 12, 30)), isOfAnotherDay = true), after)
    }

    @Test
    fun byHeightNetzToTheSecondAndTheDaysBarAreOfTheNetzAndShkiahSeen() {
        val jerusalem = TestPlaces.jerusalem
        val high = HalachicClock(gra.rules, PlaceHeight(jerusalem, 786))
        val times = high.sunDay(LocalDate(2026, 12, 29), jerusalem).times
        assertNotEquals(times.sunrise, times.seenSunrise)
        val tiles = listOf(Widget.SUNRISE_TO_THE_SECOND, Widget.DAY_BAR).map { PlacedTile(it, isPinned = true) }
        val page = high.today(jerusalem.at("2026-12-29T06:00"), jerusalem, his.copy(tiles = tiles))
        assertEquals(times.seenSunrise, page.fact<SunriseToTheSecond>().at)
        val windows = page.fact<DayBar>().windows.associateBy { it.tefillah }
        assertEquals(Zman.SUNRISE.on(times), windows.getValue(DayTefillah.SHACHARIS).start)
        assertEquals(Zman.SUNSET.on(times), windows.getValue(DayTefillah.MINCHA).end)
    }

    @Test
    fun theDaysBarHasTheWindowsOfTheThreeTefillos() {
        val bar = today("2026-12-29T08:10", tile(Widget.DAY_BAR)).fact<DayBar>()
        assertEquals(DayTefillah.entries, bar.windows.map { it.tefillah })
        assertEquals(0f, bar.windows.first().from)
        assertEquals(1f, bar.windows.last().until)
        assertTrue(bar.stretch.passed in 0f..0.2f)
        // Once shkiah has passed it is the next day's.
        val evening = today("2026-12-29T17:00", tile(Widget.DAY_BAR)).fact<DayBar>()
        assertTrue(evening.isOfAnotherDay)
        assertEquals(0f, evening.stretch.passed)
        // Krias Shema is from misheyakir where that is on.
        val on = byShita("11-degrees", LuachZman.MISHEYAKIR).copy(tiles = tile(Widget.DAY_BAR).tiles)
        val withMisheyakir = today("2026-12-29T08:10", on).fact<DayBar>()
        assertTrue(withMisheyakir.windows.first().start < bar.windows.first().start)
    }

    // The arc and the sky.

    @Test
    fun theArcIsTheDayFromNetzToShkiahAndThenTheNight() {
        val noon = assertNotNull(today("2026-12-29T12:00").arc)
        assertFalse(noon.isNight)
        assertEquals(brooklyn.at("2026-12-29T07:20"), noon.stretch.from)
        assertEquals(0.5f, noon.stretch.passed, 0.03f)
        // Shema, tefillah and chatzos are behind him by day, plag ahead; netz and shkiah are its ends.
        assertEquals(listOf(true, true, true, false), noon.dots.sortedBy { it.place }.map { it.hasPassed })
        val shkiah = noon.stretch.until
        val dusk = assertNotNull(clock.today(shkiah, brooklyn, his).arc)
        assertTrue(dusk.isNight)
        assertEquals(0f, dusk.stretch.passed)
        assertEquals(2, dusk.dots.size)
        assertTrue(assertNotNull(today("2026-12-30T07:00").arc).isNight)
    }

    @Test
    fun theSkyGoesByTheSun() {
        val skies =
            listOf(
                "04:00",
                "06:30",
                "07:40",
                "12:00",
                "16:00",
                "17:00",
                "17:30",
                "23:00",
            ).map { today("2026-12-29T$it").sky }
        assertEquals(
            listOf(Sky.NIGHT, Sky.DAWN, Sky.SUNRISE, Sky.DAY, Sky.SUNSET, Sky.DUSK, Sky.NIGHT, Sky.NIGHT),
            skies,
        )
    }

    @Test
    fun theMoonIsDarkAtTheMoladAndFullHalfAMonthLater() {
        val molad = today("2027-01-01T13:09").card<ShabbosMevorchim>()
        assertEquals(0f, molad.moons[checkNotNull(molad.moladDay)].second, 0.02f)
        // 15 Shevat 5787.
        assertEquals(0.5f, moonAt(brooklyn.at("2027-01-22T20:00")), 0.02f)
        val month = (0..60).map { moonAt(brooklyn.at("2027-01-01T00:00") + it.days) }
        assertTrue(month.all { it in 0f..<1f })
    }

    // The far north.

    @Test
    fun whereNoNightfallComesTheDayTurnsAtChatzosHalaylah() {
        val june = LocalDate(2026, 6, 21)
        val times = clock.luachBySun(clock.sunDay(june, TestPlaces.tromso), TestPlaces.tromso, his.shitos)
        val chatzos = checkNotNull(times.last { it.zman == LuachZman.MIDNIGHT }.at)
        val before = clock.today(chatzos - 1.minutes, TestPlaces.tromso, his)
        assertEquals(june, before.day.date)
        assertEquals(SunKind.NEVER_SETS, before.sun)
        assertNull(before.arc)
        assertEquals(Sky.DAY, before.sky)
        val after = clock.today(chatzos + 1.minutes, TestPlaces.tromso, his)
        assertEquals(june.plusDays(1), after.day.date)
        assertFalse(after.isNight)
        assertEquals(LuachZman.MIDDAY, after.card<NextZman>().zman.zman)
        assertNull(after.tileOf(Zman.SUNSET)?.at)
    }

    @Test
    fun whereItIsDarkAllDayOnlyChatzosIsWaitedFor() {
        val noon = today("2026-12-20T10:00", place = TestPlaces.longyearbyen)
        assertEquals(SunKind.ALWAYS_DARK, noon.sun)
        assertEquals(Sky.NIGHT, noon.sky)
        assertEquals(LuachZman.MIDDAY, noon.card<NextZman>().zman.zman)
        // 10 Teves has no beginning and no end there, so it has no card.
        assertFalse(Fast::class in noon.kinds())
        assertIs<NoTime>(today("2026-12-20T10:00", tile(Widget.DAY_BAR), TestPlaces.longyearbyen).tiles.single().fact)
    }

    @Test
    fun everyMomentOfAYearHasATodayWithOneCardThatLeads() {
        val places =
            TestPlaces.run {
                listOf(
                    brooklyn,
                    jerusalem,
                    melbourne,
                    helsinki,
                    tromso,
                    longyearbyen,
                    fairbanks,
                    nearThePole,
                    naryanMar,
                )
            }
        val all = his.copy(tiles = TileGroup.entries.flatMap { it.tiles }.map(::PlacedTile))
        val start = Instant.parse("2027-01-01T00:00:00Z")
        val step = if (thorough) 7.hours + 13.minutes else 97.hours
        for (place in places) {
            var last = LocalDate(2026, 12, 1)
            for (now in generateSequence(start) { it + step }.takeWhile { it < start + 366.days }) {
                val today = clock.today(now, place, all)
                val at = "$now at ${place.label}"
                assertEquals(1, today.cards.count { it.level == CardLevel.LEADS }, at)
                assertIs<NextZman>(today.cards.first().matter)
                assertTrue(today.day.date >= last, at)
                last = today.day.date
                val next = today.card<NextZman>().zman
                assertTrue(next.state == ZmanState.CAUTION || checkNotNull(next.at) > now, at)
                today.arc?.let {
                    val places = it.dots.map { dot -> dot.place } + it.stretch.passed
                    assertTrue(places.all { place -> place in 0f..1f }, at)
                }
            }
        }
    }
}
