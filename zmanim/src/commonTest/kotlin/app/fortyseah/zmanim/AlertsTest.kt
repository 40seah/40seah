package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.at
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** When an alert before a zman rings, and when it is silent. */
class AlertsTest {
    private val brooklyn = TestPlaces.brooklyn
    private val gra = ZmanimPreset.GRA
    private val clock = HalachicClock(gra.rules)

    /** The Gra's, with the two times his preset leaves off. */
    private val his =
        gra.chosen +
            listOf(LuachZman.MISHEYAKIR, LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS).associateWith { it.shitos.take(1) }

    private fun alert(
        zman: DayZman,
        minutes: Int = Alert.FIRST_MINUTES,
        shita: Shita? = null,
    ) = Alert("a", AlertOf.OfZman(zman, shita), minutes)

    private fun omer(minutes: Int) = Alert("o", AlertOf.OfOmer, minutes)

    private fun rings(
        alert: Alert,
        from: String,
        place: Place = brooklyn,
        shitos: Map<LuachZman, List<Shita>> = his,
        clock: HalachicClock = this.clock,
    ) = clock.rings(alert, place.at(from), place, shitos)

    /** The dates of the first [count] rings, by the zman they tell. */
    private fun Sequence<Ring>.dates(
        count: Int,
        place: Place = brooklyn,
    ): List<LocalDate> = take(count).map { place.dateOf(it.told) }.toList()

    @Test
    fun everyZmanIsOfferedOnce() {
        assertEquals((Zman.entries + LuachZman.entries).toSet(), AlertOf.ZMANIM.toSet())
        assertEquals(AlertOf.ZMANIM.distinctBy { it.key }, AlertOf.ZMANIM)
    }

    @Test
    fun itCountsBackFromTheMinuteShown() {
        val day = LocalDate(2026, 12, 29)
        val facts = clock.zmanFacts(brooklyn, brooklyn.at("2026-12-29T00:00"), his)
        val coming = AlertOf.ZMANIM.filter { facts(it, day).at != null }
        assertTrue(coming.size > TileGroup.DAY_ZMANIM.size / 2, "$coming")
        for (zman in coming) {
            val ring = rings(alert(zman), "2026-12-29T00:00").first()
            assertEquals(facts(zman, day).at, ring.told, zman.key)
            assertEquals(ring.told - 20.minutes, ring.at, zman.key)
            assertEquals(facts(zman, day).run { shita.takeIf { hasChoice } }, ring.shita, zman.key)
            assertNull(ring.omer)
        }
    }

    @Test
    fun fromCandleLightingToHavdalahItIsSilent() {
        fun first(alert: Alert) = rings(alert, "2027-01-08T00:00").dates(1)
        assertEquals(listOf(LocalDate(2027, 1, 8)), first(alert(Zman.SUNSET, 60)))
        assertEquals(listOf(LocalDate(2027, 1, 10)), first(alert(Zman.SUNSET, 15)))
        val candles = rings(alert(Zman.CANDLE_LIGHTING, 0), "2027-01-08T00:00").first()
        assertEquals(brooklyn.at("2027-01-08T16:27"), candles.at)
        val shema = rings(alert(LuachZman.LATEST_SHEMA), "2027-01-08T00:00")
        assertEquals(listOf(LocalDate(2027, 1, 8), LocalDate(2027, 1, 10)), shema.dates(2))
    }

    @Test
    fun byHeightAnAlertForShkiahOnErevShabbosCanComeAfterCandleLightingAndIsLeftOut() {
        val jerusalem = TestPlaces.jerusalem
        val rules = gra.rules.copy(candleLightingMinutes = 18)

        fun first(clock: HalachicClock) =
            rings(alert(Zman.SUNSET, 20), "2027-01-08T00:00", jerusalem, clock = clock).dates(1, jerusalem).single()
        assertEquals(LocalDate(2027, 1, 8), first(HalachicClock(rules)))
        assertEquals(LocalDate(2027, 1, 10), first(HalachicClock(rules, PlaceHeight(jerusalem, 786))))
    }

    @Test
    fun onThreeDaysInARowItIsSilent() {
        fun shema(place: Place) = rings(alert(LuachZman.LATEST_SHEMA), "2027-04-21T00:00", place).dates(3, place)
        // Erev Pesach is a Wednesday, and Shabbos follows the two days of Yom Tov.
        assertEquals(listOf(21, 25, 26).map { LocalDate(2027, 4, it) }, shema(brooklyn))
        assertEquals(listOf(21, 23, 25).map { LocalDate(2027, 4, it) }, shema(TestPlaces.jerusalem))
    }

    @Test
    fun afterHavdalahItRings() {
        val ring = rings(alert(LuachZman.MIDNIGHT, 120), "2027-01-09T12:00").first()
        assertEquals(LocalDate(2027, 1, 9), brooklyn.dateOf(ring.at))
        // At havdalah's own minute Shabbos is over, and before it an alert would always be on Shabbos.
        val havdalah = rings(alert(Zman.HAVDALAH, 0), "2027-01-09T12:00").first()
        assertEquals(LocalDate(2027, 1, 9), brooklyn.dateOf(havdalah.at))
        assertNull(rings(alert(Zman.HAVDALAH, 5), "2027-01-09T12:00").firstOrNull())
    }

    @Test
    fun aRingAfterShabbosOnItsCivilDateIsOnMotzeiShabbos() {
        val night = rings(alert(LuachZman.MIDNIGHT, 120), "2027-01-08T12:00").take(3).toList()
        assertEquals(listOf(9, 10, 11).map { LocalDate(2027, 1, it) }, night.map { brooklyn.dateOf(it.at) })
        assertEquals(listOf(true, false, false), night.map { it.isMotzeiShabbos })
        // Motzei Yom Tov on a Thursday is not one, nor is the Shabbos morning before a candle lighting past 12 AM.
        assertFalse(rings(omer(0), "2027-04-29T12:00").first().isMotzeiShabbos)
        val fairbanks = TestPlaces.fairbanks
        val lit = rings(alert(Zman.CANDLE_LIGHTING, 0), "2027-06-18T12:00", fairbanks).first()
        assertEquals(LocalDate(2027, 6, 19), fairbanks.dateOf(lit.at))
        assertFalse(lit.isMotzeiShabbos)
    }

    /** In Fairbanks in June the sun reaches his 72 minutes after shkiah, and not 8.5 degrees. */
    @Test
    fun aHavdalahAtHisTzeisRingsAlsoWhereTheSunDoesNotReachItsOwnDegrees() {
        val late = HalachicClock(gra.rules.copy(nightfall = decodeTwilight("shita:72-minutes")))
        val from = "2027-06-19T12:00"
        val ring = rings(alert(Zman.HAVDALAH, 0), from, TestPlaces.fairbanks, clock = late).first()
        assertEquals(LocalDate(2027, 6, 20), TestPlaces.fairbanks.dateOf(ring.at))
    }

    @Test
    fun aZmanOfSomeDaysRingsOnThoseAlone() {
        val burning = alert(LuachZman.LATEST_BURNING_CHAMETZ)
        val first = rings(burning, "2026-12-28T12:00").single()
        assertEquals(LocalDate(2027, 4, 21), brooklyn.dateOf(first.told))
        assertEquals(
            LocalDate(2028, 4, 10),
            brooklyn.dateOf(clock.rings(burning, first.at, brooklyn, his).first().told),
        )
    }

    @Test
    fun whereTheSunGivesNoSuchTimeItDoesNotRing() {
        val tromso = TestPlaces.tromso
        val summer = "2027-05-10T12:00"
        val facts = clock.zmanFacts(tromso, tromso.at(summer), his)
        val tzeis = facts(Zman.NIGHTFALL, LocalDate(2027, 5, 10))
        assertNotNull(tzeis.at, "the app shows midnight in its place")
        assertEquals(false, tzeis.isReached)
        for (alert in listOf(alert(Zman.NIGHTFALL), omer(0))) {
            val next = rings(alert, summer, tromso).firstOrNull()
            assertTrue(next == null || next.at > tromso.at("2027-07-31T12:00"), "${alert.of} $next")
        }
    }

    @Test
    fun whereTheSunNeverSetsShabbosIsTheOneTheAppShows() {
        val tromso = TestPlaces.tromso
        val shabbos = LocalDate(2027, 6, 12)
        val facts = clock.zmanFacts(tromso, tromso.at("2027-06-11T00:00"), his)
        val lit = assertNotNull(facts(Zman.CANDLE_LIGHTING, shabbos.eveningBefore()).at)
        val over = assertNotNull(facts(Zman.HAVDALAH, shabbos).at)
        for (zman in Zman.entries + LuachZman.entries) {
            for (minutes in Alert.MINUTES) {
                val rings = rings(alert(zman, minutes), "2027-06-11T00:00", tromso).takeWhile { it.at < over }
                assertTrue(rings.all { it.at <= lit }, "${zman.key} $minutes")
            }
        }
    }

    @Test
    fun whereTheSunNeverRisesShabbosBeginsByNightfall() {
        val tromso = TestPlaces.tromso
        val friday = LocalDate(2027, 1, 1)
        val facts = clock.zmanFacts(tromso, tromso.at("2027-01-01T00:00"), his)
        val tzeis = facts(Zman.NIGHTFALL, friday)
        assertTrue(tzeis.isReached)
        assertNull(facts(Zman.CANDLE_LIGHTING, friday).at)
        val dark = assertNotNull(tzeis.at)
        val over = assertNotNull(facts(Zman.HAVDALAH, friday.dayOfNightAfter()).at)
        // By a deeper tzeis it is dark later, when it is Shabbos already.
        val later = alert(Zman.NIGHTFALL, 0, checkNotNull(TZEIS_SHITOS.of("16.1-degrees")))
        assertTrue(rings(later, "2027-01-01T12:00", tromso).first().at > over)
        // At tzeis itself it is Shabbos, with no candle lighting to be in time for.
        assertEquals(over, rings(alert(Zman.NIGHTFALL, 0), "2027-01-01T12:00", tromso).first().at)
        assertEquals(dark - 5.minutes, rings(alert(Zman.NIGHTFALL, 5), "2027-01-01T12:00", tromso).first().at)
    }

    @Test
    fun aTzeisOfItsOwnRingsWhereHisIsNotReached() {
        val helsinki = TestPlaces.helsinki
        val from = "2027-06-14T12:00"
        val day = LocalDate(2027, 6, 14)
        assertFalse(clock.zmanFacts(helsinki, helsinki.at(from), his)(Zman.NIGHTFALL, day).isReached)
        val shita = checkNotNull(TZEIS_SHITOS.of("72-minutes"))
        val ring = rings(alert(Zman.NIGHTFALL, shita = shita), from, helsinki).first()
        assertEquals(tzeisBySun(shita, day, helsinki), ring.told)
    }

    @Test
    fun aZmanTurnedOffRingsOnlyByAShitaOfItsOwn() {
        val from = "2026-12-29T00:00"
        val off = his - listOf(LuachZman.DAWN, LuachZman.EARLIEST_KIDDUSH_LEVANA)
        assertNull(rings(alert(LuachZman.DAWN), from, shitos = off).firstOrNull())
        val shita = checkNotNull(LuachZman.DAWN.library.of("72-minutes"))
        val told = rings(alert(LuachZman.DAWN, shita = shita), from, shitos = off).first()
        assertEquals(shita, told.shita)
        assertEquals(
            rings(alert(LuachZman.DAWN), from, shitos = off + shitosBy(shita.key, LuachZman.DAWN)).first().at,
            told.at,
        )

        val moon = LuachZman.EARLIEST_KIDDUSH_LEVANA
        assertNull(rings(alert(moon), from, shitos = off).firstOrNull())
        val threeDays = checkNotNull(moon.library.of("3-days"))
        val byIt = rings(alert(moon), from, shitos = off + shitosBy(threeDays.key, moon)).take(3).map { it.at }.toList()
        for (shitos in listOf(off, his - LuachZman.DAWN)) {
            val own = rings(alert(moon, shita = threeDays), from, shitos = shitos).take(3)
            assertEquals(byIt, own.map { it.at }.toList())
        }
    }

    @Test
    fun anotherShitaMovesOnlyAnAlertByHisOwn() {
        val from = "2026-12-29T00:00"
        val early = HalachicClock(ZmanimPreset.BAAL_HATANYA.rules)
        val stricter = his + shitosBy("mga-72-minutes", LuachZman.LATEST_SHEMA)
        val shema = LuachZman.LATEST_SHEMA

        fun at(
            alert: Alert,
            shitos: Map<LuachZman, List<Shita>> = his,
            clock: HalachicClock = this.clock,
        ) = rings(alert, from, shitos = shitos, clock = clock).first().at
        assertTrue(at(alert(shema), stricter) < at(alert(shema)))
        val picked = alert(shema, shita = gra.shitos.getValue(shema))
        assertEquals(at(picked), at(picked, stricter))
        assertTrue(at(alert(Zman.NIGHTFALL), clock = early) < at(alert(Zman.NIGHTFALL)))
        val tzeis = alert(Zman.NIGHTFALL, shita = gra.tzeis)
        assertEquals(at(alert(Zman.NIGHTFALL)), at(tzeis, clock = early))
        assertEquals(gra.tzeis, rings(tzeis, from, clock = early).first().shita)
    }

    @Test
    fun theOmerRingsOnEveryNightButShabbosAndYomTov() {
        for ((place, nights) in listOf(brooklyn to 39, TestPlaces.jerusalem to 41)) {
            val rings =
                rings(omer(20), "2027-04-20T00:00", place).takeWhile { it.at < place.at("2027-06-20T00:00") }.toList()
            assertEquals(nights, rings.size, place.label)
            for (ring in rings) {
                val evening = place.dateOf(ring.told)
                assertEquals(clock.calendarDay(evening.dayOfNightAfter(), place).omer, ring.omer)
                assertEquals(false, clock.lightsCandlesBeforeSunsetOn(evening, place), "$evening")
                assertNull(ring.shita)
            }
            assertEquals(nights, rings.distinctBy { it.omer }.size)
        }
    }

    @Test
    fun onMotzeiYomTovTheOmerWaitsForHavdalah() {
        // Tzeis at 6 degrees comes before the end of Yom Tov.
        val early = HalachicClock(ZmanimPreset.BAAL_HATANYA.rules)
        val facts = early.zmanFacts(brooklyn, brooklyn.at("2027-04-29T12:00"), his)

        fun at(zman: Zman) = checkNotNull(facts(zman, LocalDate(2027, 4, 29)).at)

        fun ring(minutes: Int) = rings(omer(minutes), "2027-04-29T12:00", clock = early).first()
        assertTrue(at(Zman.NIGHTFALL) < at(Zman.HAVDALAH))
        assertEquals(at(Zman.HAVDALAH), ring(0).at)
        assertEquals(at(Zman.NIGHTFALL), ring(0).told)
        assertEquals(at(Zman.NIGHTFALL) + 120.minutes, ring(120).at)
        assertEquals(Omer(8), ring(0).omer)
    }

    @Test
    fun whenTheClocksChangeItStaysWithTheZman() {
        for (change in listOf("2027-03-14T00:00", "2027-11-07T00:00")) {
            val day = brooklyn.dateOf(brooklyn.at(change))
            val facts = clock.zmanFacts(brooklyn, brooklyn.at(change), his)
            for (zman in listOf(LuachZman.DAWN, LuachZman.LATEST_SHEMA)) {
                val ring = rings(alert(zman, 120), change).first()
                assertEquals(facts(zman, day).at, ring.told, "$change ${zman.key}")
                assertEquals(120.minutes, ring.told - ring.at, "$change ${zman.key}")
            }
        }
    }

    @Test
    fun aRingThatPassedTodayIsNotGiven() {
        val shema = alert(LuachZman.LATEST_SHEMA)
        val today = rings(shema, "2026-12-29T00:00").first()

        fun after(from: Instant) = brooklyn.dateOf(clock.rings(shema, from, brooklyn, his).first().at)
        assertEquals(LocalDate(2026, 12, 29), after(today.at - 1.seconds))
        assertEquals(LocalDate(2026, 12, 30), after(today.at + 1.seconds))
    }

    @Test
    fun itMayShowUntilTheZmanOrFiveMinutesAfterForAtTheTime() {
        val from = "2027-01-08T00:00"
        val shema = rings(alert(LuachZman.LATEST_SHEMA), from).first()
        assertEquals(shema.told, shema.until)
        val atTheTime = rings(alert(LuachZman.LATEST_SHEMA, 0), from).first()
        assertEquals(atTheTime.told + 5.minutes, atTheTime.until)
        // Never past the minute of candle lighting, 4:27 PM.
        val lit = brooklyn.at("2027-01-08T16:28")
        assertEquals(lit, rings(alert(Zman.SUNSET, 60), from).first().until)
        assertEquals(lit, rings(alert(Zman.CANDLE_LIGHTING, 0), from).first().until)

        val night = "2027-05-17T12:00"
        val dawn = clock.zmanFacts(brooklyn, brooklyn.at(night), his)(LuachZman.DAWN, LocalDate(2027, 5, 18)).at
        assertEquals(dawn, rings(omer(20), night).first().until)
    }

    @Test
    fun noneMayShowBeforeShabbosIsOverOrTheOmersNightBegins() {
        val shabbos = "2027-01-09T12:00"
        val havdalah = rings(alert(Zman.HAVDALAH, 0), shabbos).first().told
        assertEquals(havdalah, rings(alert(LuachZman.MIDNIGHT, 120), shabbos).first().notBefore)
        assertNull(rings(alert(LuachZman.LATEST_SHEMA), "2027-01-12T00:00").first().notBefore)
        val omer = rings(omer(20), "2027-05-17T12:00").first()
        assertEquals(omer.told, omer.notBefore)
        // On Motzei Yom Tov its night is not begun until havdalah, which for the Baal HaTanya is after tzeis.
        val early = HalachicClock(ZmanimPreset.BAAL_HATANYA.rules)
        val waits = rings(omer(120), "2027-04-29T12:00", clock = early).first()
        assertEquals(rings(omer(0), "2027-04-29T12:00", clock = early).first().at, waits.notBefore)
    }

    @Test
    fun theListHasOneThatIsDueUntilItIsOver() {
        val shema = alert(LuachZman.LATEST_SHEMA)
        val ring = rings(shema, "2026-12-29T00:00").first()

        fun listed(from: Instant) = clock.rings(listOf(shema), from, from + 5.minutes, brooklyn, his)
        assertEquals(listOf(ring), listed(ring.at + 1.minutes))
        assertEquals(listOf(ring), listed(ring.until - 1.seconds))
        assertEquals(emptyList(), listed(ring.until))
        // The Omer's of last night, after 12 AM.
        val omer = rings(omer(0), "2027-05-17T12:00").first()
        assertEquals(
            listOf(omer),
            clock.rings(listOf(omer(0)), omer.told + 5.hours, omer.told + 6.hours, brooklyn, his),
        )
    }

    @Test
    fun theOmersLastMinuteIsNetzWhereAlosIsBeforeTzeis() {
        val kemi = TestPlaces.kemi
        val late = decodeTwilight("shita:120-minutes")
        val clock = HalachicClock(TimeRules(nightfall = late))
        val shitos = his + shitosBy("120-minutes", LuachZman.DAWN)
        val from = kemi.at("2027-05-24T12:00")
        val evening = kemi.dateOf(from)
        val span = assertNotNull(clock.omerCountedOn(evening, kemi, shitos.getValue(LuachZman.DAWN).first()))
        assertEquals(clock.zmanFacts(kemi, from, shitos)(Zman.SUNRISE, evening.dayOfNightAfter()).at, span.until)
        val ring = clock.rings(omer(0), from, kemi, shitos).first()
        assertEquals(span, ToldSpan(ring.told, ring.until))
        // Two hours more are past netz, so it does not ring that night at all.
        assertNotEquals(ring.told, clock.rings(omer(120), from, kemi, shitos).firstOrNull()?.told)
    }

    @Test
    fun theListHasWhatEachAlertHasAloneInOrder() {
        // When none is due: the Omer's of the night before is over.
        val from = brooklyn.at("2027-04-25T12:00")
        val until = brooklyn.at("2027-05-09T00:00")
        val alerts =
            listOf(
                alert(LuachZman.LATEST_SHEMA).copy(id = "shema"),
                omer(20),
                alert(Zman.SUNSET, 60).copy(id = "shkiah"),
                alert(LuachZman.MIDDAY).copy(id = "off", isOn = false),
            )
        val all = clock.rings(alerts, from, until, brooklyn, his)
        assertEquals(all.sortedBy { it.at }, all)
        assertEquals(setOf("shema", "o", "shkiah"), all.map { it.alert.id }.toSet())
        for (alert in alerts.filter { it.isOn }) {
            val alone = clock.rings(alert, from, brooklyn, his).takeWhile { it.at < until }.toList()
            assertEquals(alone, all.filter { it.alert == alert })
        }
    }
}
