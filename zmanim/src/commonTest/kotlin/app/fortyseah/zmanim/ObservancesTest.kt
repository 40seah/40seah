package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.at
import app.fortyseah.testing.degreesClock
import app.fortyseah.testing.everyShita
import app.fortyseah.testing.startingClock
import app.fortyseah.testing.thorough
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

/** Fasts, the Omer, Chanukah and Kiddush Levana: from when until when. */
class ObservancesTest {
    private val brooklyn = TestPlaces.brooklyn
    private val clock = degreesClock
    private val dawn = LuachZman.DAWN.shitos.first()
    private val byMinutes = LuachZman.DAWN.shitos.single { it.key == "90-minutes" }
    private val sevenDays = LuachZman.EARLIEST_KIDDUSH_LEVANA.shitos.first()
    private val threeDays = LuachZman.EARLIEST_KIDDUSH_LEVANA.shitos.last()
    private val betweenMoldos = LuachZman.LATEST_KIDDUSH_LEVANA.shitos.first()
    private val fifteenDays = LuachZman.LATEST_KIDDUSH_LEVANA.shitos.last()

    private fun day(
        date: LocalDate,
        place: Place = brooklyn,
    ) = clock.boundaries(date, place)

    @Test
    fun aFastGoesFromHisDawnToNightfall() {
        // The fast of Esther 5787 is Monday 22 March 2027.
        val esther = LocalDate(2027, 3, 22)
        val nightfall = day(esther).nightfall.roundedLater()
        assertEquals(ToldSpan(day(esther).dawn.roundedEarlier(), nightfall), clock.fastOn(esther, brooklyn, dawn))
        val ninety = (day(esther).sunrise - 90.minutes).roundedEarlier()
        assertEquals(ToldSpan(ninety, nightfall), clock.fastOn(esther, brooklyn, byMinutes))
        assertNull(clock.fastOn(esther.eveningBefore(), brooklyn, dawn))
    }

    @Test
    fun aFastThatFallsOnShabbosIsKeptOnSunday() {
        // 17 Tammuz 5782 was Shabbos 16 July 2022.
        assertNull(clock.fastOn(LocalDate(2022, 7, 16), brooklyn, dawn))
        assertNotNull(clock.fastOn(LocalDate(2022, 7, 17), brooklyn, dawn))
    }

    @Test
    fun tishaBavBeginsAtSunsetTheEveningBefore() {
        // On Thursday 23 July 2026, and put off from Shabbos to Sunday 7 August 2022.
        for (date in listOf(LocalDate(2026, 7, 23), LocalDate(2022, 8, 7))) {
            val sunset = day(date.eveningBefore()).sunset.roundedEarlier()
            assertEquals(ToldSpan(sunset, day(date).nightfall.roundedLater()), clock.fastOn(date, brooklyn, dawn))
        }
    }

    @Test
    fun yomKippurIsNotAmongTheFasts() {
        val yomKippur = LocalDate(2026, 9, 21)
        assertTrue(clock.calendarDay(yomKippur, brooklyn).isFast)
        assertNull(clock.fastOn(yomKippur, brooklyn, dawn))
    }

    @Test
    fun aFastBeginsByMinutesWhereTheSunStaysAboveHisDawn() {
        // On 17 Tammuz, 2 July 2026, London's sun does not go 16.1 degrees down.
        val tammuz = LocalDate(2026, 7, 2)
        val sunrise = day(tammuz, TestPlaces.london).sunrise
        assertEquals((sunrise - 72.minutes).roundedEarlier(), clock.fastOn(tammuz, TestPlaces.london, dawn)?.from)
    }

    @Test
    fun aFastWithoutASunriseGoesByDegreesOrHasNoTime() {
        // 10 Teves 5787, Sunday 20 December 2026, when Tromsø's sun does not rise.
        val teves = LocalDate(2026, 12, 20)
        val fast = clock.fastOn(teves, TestPlaces.tromso, dawn)!!
        assertEquals(TestPlaces.tromso.at("2026-12-20T06:51"), fast.from)
        assertEquals(TestPlaces.tromso.at("2026-12-20T14:43"), fast.until)
        assertEquals(ToldSpan(null, fast.until), clock.fastOn(teves, TestPlaces.tromso, byMinutes))
        assertEquals(ToldSpan(null, null), clock.fastOn(teves, TestPlaces.longyearbyen, dawn))
        // On 17 Tammuz its sun does not set, so there is no dawn, and the day ends at midnight.
        val tammuz = clock.fastOn(LocalDate(2026, 7, 2), TestPlaces.tromso, dawn)
        assertEquals(ToldSpan(null, TestPlaces.tromso.at("2026-07-03T00:49")), tammuz)
    }

    @Test
    fun theOmerIsCountedFromNightfallToDawn() {
        val evening = LocalDate(2027, 5, 16)
        val expected =
            ToldSpan(day(evening).nightfall.roundedLater(), day(evening.dayOfNightAfter()).dawn.roundedEarlier())
        assertEquals(expected, clock.omerCountedOn(evening, brooklyn, dawn))
        // From the second night of Pesach to the last before Shavuos.
        val nights =
            (LocalDate(2027, 4, 20)..LocalDate(2027, 6, 19)).filter { clock.omerCountedOn(it, brooklyn, dawn) != null }
        assertEquals(LocalDate(2027, 4, 22) to LocalDate(2027, 6, 9), nights.first() to nights.last())
        assertEquals(49, nights.size)
    }

    @Test
    fun theCountNeverEndsBeforeItBeginsInTheFarNorth() {
        // On 24 May 2027 Naryan-Mar's sun rises less than 72 minutes after midnight.
        val evening = LocalDate(2027, 5, 24)
        val short = clock.omerCountedOn(evening, TestPlaces.naryanMar, dawn)!!
        assertNotNull(short.from)
        val netz = clock.sunDay(evening.dayOfNightAfter(), TestPlaces.naryanMar).times.sunrise
        assertEquals(netz?.roundedLater(), short.until, "netz, where alos is before nightfall")
        for (place in listOf(TestPlaces.naryanMar, TestPlaces.fairbanks, TestPlaces.tromso)) {
            for (evening in LocalDate(2027, 4, 22)..LocalDate(2027, 6, 9)) {
                for (shita in listOf(dawn, byMinutes)) {
                    val (from, until) = clock.omerCountedOn(evening, place, shita)!!
                    assertTrue(from!! < (until ?: continue), "$place $evening ${shita.key}")
                }
            }
        }
    }

    @Test
    fun chanukahIsLitByTheChosenTimeOnAWeekday() {
        val sunday = LocalDate(2026, 12, 6)
        val expected =
            mapOf(
                ChanukahLighting.NIGHTFALL to day(sunday).nightfall,
                ChanukahLighting.TWENTY_MINUTES_AFTER_SUNSET to day(sunday).sunset + 20.minutes,
                ChanukahLighting.SUNSET to day(sunday).sunset,
            ).mapValues { it.value.roundedLater() }
        assertEquals(expected, ChanukahLighting.entries.associateWith { clock.chanukahLitOn(sunday, brooklyn, it)?.at })
    }

    @Test
    fun chanukahIsLitBeforeTheShabbosCandlesAndNotBeforeShabbosEnds() {
        // The first night is Friday 4 December 2026, and the last Friday the 11th.
        val friday = LocalDate(2026, 12, 4)
        for (lighting in ChanukahLighting.entries) {
            val before = ChanukahCandles(ChanukahEvening.BEFORE_SHABBOS, day(friday).candleLighting.roundedEarlier())
            assertEquals(before, clock.chanukahLitOn(friday, brooklyn, lighting))
            val shabbos = friday.plusDays(1)
            val after = ChanukahCandles(ChanukahEvening.AFTER_SHABBOS, day(shabbos).havdalah.roundedLater())
            assertEquals(after, clock.chanukahLitOn(shabbos, brooklyn, lighting))
        }
        assertNull(clock.chanukahLitOn(friday.eveningBefore(), brooklyn, ChanukahLighting.NIGHTFALL))
        assertNotNull(clock.chanukahLitOn(LocalDate(2026, 12, 11), brooklyn, ChanukahLighting.NIGHTFALL))
        assertNull(clock.chanukahLitOn(LocalDate(2026, 12, 12), brooklyn, ChanukahLighting.NIGHTFALL))
    }

    @Test
    fun chanukahHasNoTimeByASunsetThatDoesNotCome() {
        val sunday = LocalDate(2026, 12, 6)
        val candles = ChanukahLighting.entries.map { clock.chanukahLitOn(sunday, TestPlaces.tromso, it) }
        assertEquals(ChanukahEvening.WEEKDAY, candles.map { it?.evening }.distinct().single(), "the night is still one")
        val times = candles.map { it?.at }
        assertNotNull(times.first())
        assertEquals(listOf(null, null), times.drop(1))
        val friday = clock.chanukahLitOn(LocalDate(2026, 12, 4), TestPlaces.tromso, ChanukahLighting.NIGHTFALL)
        assertEquals(ChanukahCandles(ChanukahEvening.BEFORE_SHABBOS, null), friday)
        // Nor after Shabbos, though Shabbos has an end by degrees.
        val shabbos = clock.chanukahLitOn(LocalDate(2026, 12, 5), TestPlaces.tromso, ChanukahLighting.SUNSET)
        assertEquals(ChanukahCandles(ChanukahEvening.AFTER_SHABBOS, null), shabbos)
    }

    private fun HalachicClock.kiddushLevana(
        month: LocalDate,
        place: Place,
        earliest: Shita,
        latest: Shita,
    ) = kiddushLevanaIn(month, place, earliest, latest, dawn)

    @Test
    fun kiddushLevanaEndsAtHisOwnDawnWhenItsTimeIsByDay() {
        // Half of Shevat 5787 has passed on Friday 22 January 2027 at 10:56 AM.
        val friday = LocalDate(2027, 1, 22)
        for (his in LuachZman.DAWN.library.all) {
            val dawn = checkNotNull(clock.dawnOn(friday, brooklyn, his))
            val until = clock.kiddushLevanaIn(friday, brooklyn, sevenDays, betweenMoldos, his).until
            assertEquals(dawn, until, his.key)
            val chosen = mapOf(LuachZman.DAWN to listOf(his), LuachZman.LATEST_KIDDUSH_LEVANA to listOf(betweenMoldos))
            assertEquals(until, bySun(friday, brooklyn, chosen).last().third, his.key)
        }
    }

    @Test
    fun kiddushLevanaIsOneTimeForTheWholeMonth() {
        // Teves 5787.
        val month = hebrewMonthDays(LocalDate(2026, 12, 20))
        val usual = month.map { clock.kiddushLevana(it, brooklyn, sevenDays, betweenMoldos) }.distinct().single()
        val widest = clock.kiddushLevana(month.first(), brooklyn, threeDays, fifteenDays)
        assertTrue(widest.from!! < usual.from!!)
        assertTrue(usual.from!! < usual.until!!)
        assertTrue(usual.until!! < widest.until!!)
    }

    @Test
    fun kiddushLevanaCanBeginOnTheFirstNightFarToTheWest() {
        // The molad of Teves 5788 is 28 December 2027, 8:43 AM in Yerushalayim, 10:23 PM a day before in Los Angeles.
        val losAngeles = TestPlaces.losAngeles
        val (from) = clock.kiddushLevana(LocalDate(2028, 1, 5), losAngeles, threeDays, betweenMoldos)
        assertEquals(losAngeles.at("2027-12-30T22:24"), from)
        // In Pago Pago it is 7:23 PM, six minutes before nightfall.
        val pagoPago = TestPlaces.pagoPago
        val (nightfall) = clock.kiddushLevana(LocalDate(2028, 1, 5), pagoPago, threeDays, betweenMoldos)
        assertEquals(Zman.NIGHTFALL.on(clock.sunDay(LocalDate(2027, 12, 30), pagoPago).times), nightfall)
    }

    @Test
    fun kiddushLevanaByDayWaitsForTheNightOfTheFarNorth() {
        // Tammuz 5786: seven days after the molad is 6:26 AM on 22 June, when the sun does not set.
        val tromso = TestPlaces.tromso
        val (from) = clock.kiddushLevana(LocalDate(2026, 6, 22), tromso, sevenDays, betweenMoldos)
        assertEquals(tromso.at("2026-06-23T00:47"), from)
    }

    @Test
    fun kiddushLevanaWaitsForANightfallAfterTwelve() {
        // Seven days after the molad is 12:19 AM in Fairbanks on 4 July 2033, before the sun sets for the night.
        val fairbanks = TestPlaces.fairbanks
        val july = LocalDate(2033, 7, 4)
        val (from) = clock.kiddushLevana(july, fairbanks, sevenDays, betweenMoldos)
        assertEquals(Zman.NIGHTFALL.on(clock.sunDay(july.eveningBefore(), fairbanks).times), from)
        assertTrue(from!! > fairbanks.at("2033-07-04T00:30"))
        // Half the month ends in Oslo at 12:47 AM on 30 June 2026, before nightfall, so with the night before.
        val oslo = TestPlaces.oslo
        val until = clock.kiddushLevana(LocalDate(2026, 6, 30), oslo, sevenDays, betweenMoldos).until!!
        assertTrue(until < oslo.at("2026-06-29T04:00"), "$until")
    }

    @Test
    fun kiddushLevanaGoesToTheMomentOfNightfallWhereNoDawnComesAfterIt() {
        val tromso = TestPlaces.tromso
        // Fifteen days after the molad of Sivan 5786 the sun does not set.
        val sivan = clock.kiddushLevana(LocalDate(2026, 5, 20), tromso, sevenDays, fifteenDays)
        assertEquals(tromso.at("2026-05-31T00:41"), sivan.until)
        // On 17 May 2032 dawn by minutes comes before nightfall, and seven days after the molad between them.
        val short = clock.kiddushLevana(LocalDate(2032, 5, 17), tromso, sevenDays, fifteenDays)
        assertEquals(tromso.at("2032-05-17T00:41"), short.from)
        // An end by day on 18 July 2027 goes back to nightfall, as dawn by minutes was before it.
        val naryanMar = TestPlaces.naryanMar
        val tammuz5787 = clock.kiddushLevana(LocalDate(2027, 7, 18), naryanMar, sevenDays, betweenMoldos)
        assertEquals(naryanMar.at("2027-07-17T23:34"), tammuz5787.until)
        // Naryan-Mar's solar midnight is before 12 AM, so a time between them waits for the next.
        val tammuz5805 = clock.kiddushLevana(LocalDate(2045, 6, 20), naryanMar, sevenDays, fifteenDays)
        assertEquals(naryanMar.at("2045-06-22T23:31"), tammuz5805.from)
    }

    @Test
    fun kiddushLevanaByNightStaysWhereItIsInThePolarWinter() {
        // Three days after the molad of Teves 5787 is 12 December 2026 at 9:50 AM, when Longyearbyen is dark all day.
        val teves = LocalDate(2026, 12, 20)
        val longyearbyen = TestPlaces.longyearbyen
        val (dark) = clock.kiddushLevana(teves, longyearbyen, threeDays, betweenMoldos)
        assertEquals(longyearbyen.at("2026-12-12T09:51"), dark)
        // Nor does it move on the first such day, 23 November 2039, though the day before has a nightfall.
        val (first) = clock.kiddushLevana(LocalDate(2039, 11, 23), longyearbyen, sevenDays, betweenMoldos)
        assertEquals(longyearbyen.at("2039-11-23T07:20"), first)
        // By minutes Tromsø has no nightfall then, but 1:01 AM on 23 December 2025 is before dawn.
        val tromso = TestPlaces.tromso
        val (night) = startingClock.kiddushLevana(LocalDate(2025, 12, 25), tromso, threeDays, betweenMoldos)
        assertEquals(tromso.at("2025-12-23T01:02"), night)
        // Nor in the evening, once the sun is 16.1 degrees down.
        val (evening) = startingClock.kiddushLevana(LocalDate(2027, 1, 10), tromso, threeDays, betweenMoldos)
        assertEquals(tromso.at("2027-01-10T22:35"), evening)
        val until = startingClock.kiddushLevana(LocalDate(2026, 1, 3), tromso, threeDays, betweenMoldos).until
        assertEquals(tromso.at("2026-01-03T19:23"), until)
        // By an alos in minutes there is none without a sunrise, and it is still night until 16.1 degrees.
        for (his in LuachZman.DAWN.library.all) {
            val (from) = clock.kiddushLevanaIn(LocalDate(2025, 12, 25), tromso, threeDays, betweenMoldos, his)
            assertEquals(tromso.at("2025-12-23T01:02"), from, his.key)
            val (_, end) = clock.kiddushLevanaIn(LocalDate(2026, 1, 3), tromso, threeDays, betweenMoldos, his)
            assertEquals(tromso.at("2026-01-03T19:23"), end, his.key)
        }
    }

    @Test
    fun kiddushLevanaThatBeginsAfterHisOwnDawnWaitsForTheNight() {
        // Between 26 and 16.1 degrees before sunrise it is night by the one and day by the other.
        val byHis = checkNotNull(LuachZman.DAWN.library.of("26-degrees"))
        val begins =
            hebrewMonths(61).map { it.start }.toList().map { month ->
                listOf(dawn, byHis).map { clock.kiddushLevanaIn(month, brooklyn, sevenDays, betweenMoldos, it).from!! }
            }
        val moved = begins.filter { (night, day) -> night != day }
        assertTrue(moved.isNotEmpty())
        for ((night, waits) in moved) {
            val date = brooklyn.dateOf(night)
            assertTrue(night > clock.dawnOn(date, brooklyn, byHis)!! && night <= clock.dawnOn(date, brooklyn, dawn)!!)
            assertEquals(Zman.NIGHTFALL.on(clock.sunDay(date, brooklyn).times), waits)
        }
    }

    @Test
    fun kiddushLevanaByDayWithoutANightfallHasNoBeginningAndEndsAtDawn() {
        // On 12 December 2026 Tromsø has dawn by degrees, but no nightfall by minutes.
        val tromso = TestPlaces.tromso
        val (from) = startingClock.kiddushLevana(LocalDate(2026, 12, 20), tromso, threeDays, betweenMoldos)
        assertNull(from)
        // Nor on 19 December 2028 at 4:11 PM, as the sun is past 8.5 degrees down but not yet 16.1.
        val (dusk) = startingClock.kiddushLevana(LocalDate(2028, 12, 20), tromso, threeDays, betweenMoldos)
        assertNull(dusk)
        // Half of Kislev 5792 has passed on Shabbos 29 November 2031 at 1:00 PM.
        val day = LocalDate(2031, 11, 29)
        val until = startingClock.kiddushLevana(day, tromso, threeDays, betweenMoldos).until
        assertEquals(
            startingClock
                .sunDay(day, tromso)
                .times.dawn
                ?.roundedEarlier(),
            until,
        )
        // By an alos in minutes too, which has no time without a sunrise.
        val inMinutes =
            LuachZman.DAWN.library.all
                .filter { startingClock.dawnOn(day, tromso, it) == null }
        assertTrue(inMinutes.isNotEmpty())
        for (his in inMinutes) {
            val ends = startingClock.kiddushLevanaIn(day, tromso, threeDays, betweenMoldos, his).until
            assertEquals(until, ends, his.key)
            val teves = LocalDate(2026, 12, 20)
            assertNull(startingClock.kiddushLevanaIn(teves, tromso, threeDays, betweenMoldos, his).from, his.key)
        }
    }

    @Test
    fun everyMonthHasATimeForKiddushLevana() {
        val shitos = listOf(sevenDays to betweenMoldos, threeDays to fifteenDays)
        val failures = mutableListOf<String>()
        for (place in listOf(
            brooklyn,
            TestPlaces.losAngeles,
            TestPlaces.jerusalem,
            TestPlaces.melbourne,
            TestPlaces.london,
        )) {
            for (days in hebrewMonths(if (thorough) 1200 else 120)) {
                for ((earliest, latest) in shitos) {
                    val span = clock.kiddushLevana(days.start, place, earliest, latest)
                    val length = span.until!! - span.from!!
                    if (length !in 5.days..13.days) failures += "$place $days ${earliest.key}: $span"
                }
            }
        }
        assertEquals(emptyList(), failures)
    }

    /** Each by its shita, but for the seconds of its time. */
    private fun List<LuachTime>.told() = map { Triple(it.zman, it.shita, it.at) }

    /** The luach's times on [date] by what the sun does. */
    private fun bySun(
        date: LocalDate,
        place: Place,
        shitos: Map<LuachZman, List<Shita>> = everyShita,
    ) = clock.luachBySun(clock.sunDay(date, place), place, shitos).told()

    @Test
    fun theLuachIsTheSameByTheSunWhereItRisesSetsAndGoesDownFarEnough() {
        for (place in listOf(brooklyn, TestPlaces.jerusalem, TestPlaces.melbourne)) {
            // With the Erev Pesach of 5785, which was Shabbos.
            for (date in LocalDate(2025, 3, 1)..LocalDate(2025, 3, 1).plusDays(if (thorough) 800 else 60)) {
                val shitos = everyShita.filterValues { shitos -> shitos.none { it.isOfTheMoon } }
                assertEquals(clock.luach(date, place, shitos).told(), bySun(date, place, shitos), "$place $date")
            }
        }
    }

    @Test
    fun theLuachOfTheFarNorthHasKiddushLevanaOnTheNightItIsSaid() {
        val tromso = TestPlaces.tromso
        val begins = mapOf(LuachZman.EARLIEST_KIDDUSH_LEVANA to listOf(sevenDays))
        // Seven days after the molad is by day on 22 June 2026, and the night comes after 12 AM.
        assertEquals(emptyList(), bySun(LocalDate(2026, 6, 22), tromso, begins))
        assertEquals(tromso.at("2026-06-23T00:47"), bySun(LocalDate(2026, 6, 23), tromso, begins).single().third)
        for (month in listOf(LocalDate(2026, 6, 20), LocalDate(2026, 12, 20))) {
            val listed = hebrewMonthDays(month).flatMap { bySun(it, tromso, begins) }.map { it.third }
            val from = clock.kiddushLevana(month, tromso, sevenDays, betweenMoldos).from
            assertEquals(listOfNotNull(from), listed)
        }
        // Three days after the molad can be on the evening before the month's first day.
        val threeAfter = mapOf(LuachZman.EARLIEST_KIDDUSH_LEVANA to listOf(threeDays))
        val evening = bySun(LocalDate(2027, 12, 30), TestPlaces.losAngeles, threeAfter)
        assertEquals(TestPlaces.losAngeles.at("2027-12-30T22:24"), evening.single().third)
    }

    @Test
    fun erevPesachListsItsTimesAlsoWhereTheSunDoesNotSet() {
        val chametz = setOf(LuachZman.LATEST_EATING_CHAMETZ, LuachZman.LATEST_BURNING_CHAMETZ)
        val erevPesach = bySun(LocalDate(2027, 4, 21), TestPlaces.longyearbyen).filter { it.first in chametz }
        assertEquals(SunKind.NEVER_SETS, clock.sunDay(LocalDate(2027, 4, 21), TestPlaces.longyearbyen).kind)
        assertEquals(chametz, erevPesach.map { it.first }.toSet())
        assertTrue(erevPesach.all { it.third == null })
        assertTrue(bySun(LocalDate(2027, 4, 20), TestPlaces.longyearbyen).none { it.first in chametz })
    }

    @Test
    fun aTzeisTheSunDoesNotReachHasNoTimeToChooseItBy() {
        val june = LocalDate(2027, 6, 21)

        fun tzeis(
            key: String,
            place: Place,
        ) = tzeisBySun(checkNotNull(TZEIS_SHITOS.of(key)), june, place)
        assertNull(tzeis("26-degrees", TestPlaces.london))
        assertNull(tzeis("8.5-degrees", TestPlaces.helsinki))
        assertNotNull(tzeis("8.5-degrees", TestPlaces.london))
        val sunset = checkNotNull(clock.sunDay(june, TestPlaces.helsinki).times.sunset)
        assertEquals((sunset + 72.minutes).roundedLater(), tzeis("72-minutes", TestPlaces.helsinki))
    }
}
