package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.at
import app.fortyseah.testing.degreesClock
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
        val short = clock.omerCountedOn(LocalDate(2027, 5, 24), TestPlaces.naryanMar, dawn)!!
        assertNotNull(short.from)
        assertNull(short.until)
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
        assertEquals(expected, ChanukahLighting.entries.associateWith { clock.chanukahLitOn(sunday, brooklyn, it) })
    }

    @Test
    fun chanukahIsLitBeforeTheShabbosCandlesAndNotBeforeShabbosEnds() {
        // The first night is Friday 4 December 2026, and the last Friday the 11th.
        val friday = LocalDate(2026, 12, 4)
        for (lighting in ChanukahLighting.entries) {
            assertEquals(day(friday).candleLighting.roundedEarlier(), clock.chanukahLitOn(friday, brooklyn, lighting))
            val shabbos = friday.plusDays(1)
            assertEquals(day(shabbos).havdalah.roundedLater(), clock.chanukahLitOn(shabbos, brooklyn, lighting))
        }
        assertNull(clock.chanukahLitOn(friday.eveningBefore(), brooklyn, ChanukahLighting.NIGHTFALL))
        assertNotNull(clock.chanukahLitOn(LocalDate(2026, 12, 11), brooklyn, ChanukahLighting.NIGHTFALL))
        assertNull(clock.chanukahLitOn(LocalDate(2026, 12, 12), brooklyn, ChanukahLighting.NIGHTFALL))
    }

    @Test
    fun chanukahHasNoTimeByASunsetThatDoesNotCome() {
        val sunday = LocalDate(2026, 12, 6)
        val times = ChanukahLighting.entries.map { clock.chanukahLitOn(sunday, TestPlaces.tromso, it) }
        assertNotNull(times.first())
        assertEquals(listOf(null, null), times.drop(1))
        assertNull(clock.chanukahLitOn(LocalDate(2026, 12, 4), TestPlaces.tromso, ChanukahLighting.NIGHTFALL))
        // Nor after Shabbos, though Shabbos has an end by degrees.
        assertNull(clock.chanukahLitOn(LocalDate(2026, 12, 5), TestPlaces.tromso, ChanukahLighting.SUNSET))
    }

    @Test
    fun kiddushLevanaIsOneTimeForTheWholeMonth() {
        // Teves 5787.
        val month = hebrewMonthDays(LocalDate(2026, 12, 20))
        val usual = month.map { clock.kiddushLevanaIn(it, brooklyn, sevenDays, betweenMoldos) }.distinct().single()
        val widest = clock.kiddushLevanaIn(month.first(), brooklyn, threeDays, fifteenDays)
        assertTrue(widest.from!! < usual.from!!)
        assertTrue(usual.from!! < usual.until!!)
        assertTrue(usual.until!! < widest.until!!)
    }

    @Test
    fun kiddushLevanaCanBeginOnTheFirstNightFarToTheWest() {
        // The molad of Teves 5788 is 28 December 2027 at 8:43 AM in Yerushalayim, 10:23 PM the day before in Los Angeles.
        val losAngeles = TestPlaces.losAngeles
        val (from) = clock.kiddushLevanaIn(LocalDate(2028, 1, 5), losAngeles, threeDays, betweenMoldos)
        assertEquals(losAngeles.at("2027-12-30T22:24"), from)
    }

    @Test
    fun kiddushLevanaByDayWaitsForTheNightOfTheFarNorth() {
        // Tammuz 5786: seven days after the molad is 6:26 AM on 22 June, when the sun does not set.
        val tromso = TestPlaces.tromso
        val (from) = clock.kiddushLevanaIn(LocalDate(2026, 6, 22), tromso, sevenDays, betweenMoldos)
        assertEquals(tromso.at("2026-06-23T00:47"), from)
    }

    @Test
    fun everyMonthHasATimeForKiddushLevana() {
        val shitos = listOf(sevenDays to betweenMoldos, threeDays to fifteenDays)
        val failures = mutableListOf<String>()
        for (place in listOf(brooklyn, TestPlaces.losAngeles, TestPlaces.jerusalem, TestPlaces.melbourne)) {
            var month = LocalDate(2026, 1, 1)
            repeat(if (thorough) 1200 else 120) {
                val days = hebrewMonthDays(month)
                for ((earliest, latest) in shitos) {
                    val span = clock.kiddushLevanaIn(month, place, earliest, latest)
                    val length = span.until!! - span.from!!
                    if (length !in 5.days..13.days) failures += "$place $days ${earliest.key}: $span"
                }
                month = days.endInclusive.plusDays(1)
            }
        }
        assertEquals(emptyList(), failures)
    }
}
