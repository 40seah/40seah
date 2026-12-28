package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.degreesClock
import app.fortyseah.testing.thorough
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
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
        assertEquals(LocalDateTime(2026, 12, 20, 6, 51).instantIn(TestPlaces.tromso.timeZone), fast.from)
        assertEquals(LocalDateTime(2026, 12, 20, 14, 43).instantIn(TestPlaces.tromso.timeZone), fast.until)
        assertEquals(ToldSpan(null, fast.until), clock.fastOn(teves, TestPlaces.tromso, byMinutes))
    }

    @Test
    fun theOmerIsCountedFromNightfallToDawn() {
        val evening = LocalDate(2027, 5, 16)
        val expected =
            ToldSpan(day(evening).nightfall.roundedLater(), day(evening.dayOfNightAfter()).dawn.roundedEarlier())
        assertEquals(expected, clock.omerCountedOn(evening, brooklyn, dawn))
        // From the second night of Pesach to the last before Shavuos.
        val nights =
            (0..60).map { LocalDate(2027, 4, 20).plusDays(it) }.filter {
                clock.omerCountedOn(it, brooklyn, dawn) !=
                    null
            }
        assertEquals(LocalDate(2027, 4, 22) to LocalDate(2027, 6, 9), nights.first() to nights.last())
        assertEquals(49, nights.size)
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
    }

    @Test
    fun kiddushLevanaIsOneTimeForTheWholeMonth() {
        // Teves 5787.
        val (sevenDays, threeDays) = LuachZman.EARLIEST_KIDDUSH_LEVANA.shitos
        val (betweenMoldos, fifteenDays) = LuachZman.LATEST_KIDDUSH_LEVANA.shitos
        val month = hebrewMonthDays(LocalDate(2026, 12, 20)).let { listOf(it.start, it.endInclusive) }
        val usual = month.map { clock.kiddushLevanaIn(it, brooklyn, sevenDays, betweenMoldos) }.distinct().single()
        val widest = clock.kiddushLevanaIn(month.first(), brooklyn, threeDays, fifteenDays)
        assertTrue(widest.from!! < usual.from!!)
        assertTrue(usual.from!! < usual.until!!)
        assertTrue(usual.until!! < widest.until!!)
    }

    @Test
    fun everyMonthHasATimeForKiddushLevana() {
        val shitos = LuachZman.EARLIEST_KIDDUSH_LEVANA.shitos.zip(LuachZman.LATEST_KIDDUSH_LEVANA.shitos)
        val failures = mutableListOf<String>()
        for (place in listOf(brooklyn, TestPlaces.jerusalem, TestPlaces.melbourne, TestPlaces.london)) {
            var month = LocalDate(2026, 1, 1)
            repeat(if (thorough) 1200 else 120) {
                val days = hebrewMonthDays(month)
                for ((earliest, latest) in shitos) {
                    val span = clock.kiddushLevanaIn(month, place, earliest, latest)
                    if (span.until!! - span.from!! !in
                        5.days..13.days
                    ) {
                        failures += "$place $days ${earliest.key}: $span"
                    }
                }
                month = days.endInclusive.plusDays(1)
            }
        }
        assertEquals(emptyList(), failures)
    }
}
