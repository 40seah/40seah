package app.fortyseah.engine.rules

import app.fortyseah.testing.History
import app.fortyseah.testing.askedEachTime
import app.fortyseah.testing.kinds
import app.fortyseah.testing.uprootedByPasses
import app.fortyseah.zmanim.hebrewDate
import app.fortyseah.zmanim.monthLength
import app.fortyseah.zmanim.plusDays
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The next 30th after 30 Tishrei 5784, a year whose Cheshvan, Kislev and Teves all have 29 days, is 30 Shevat, four
 * months on; golden fixture 27 keeps it after one sighting. Histories are synthetic, in Brooklyn, by day.
 */
class NextThirtiethTest {
    private fun date(
        year: Int,
        month: HebrewMonth,
        day: Int,
    ): LocalDate = HebrewLocalDate(year, month, day).toLocalDateGregorian()

    private val sivan30 = date(5783, HebrewMonth.SIVAN, 30)
    private val av30 = date(5783, HebrewMonth.AV, 30)
    private val tishrei30 = date(5784, HebrewMonth.TISHREI, 30)
    private val shevat30 = date(5784, HebrewMonth.SHEVAT, 30)
    private val adarI30 = date(5784, HebrewMonth.ADAR, 30)

    @Test
    fun cheshvanKislevAndTeves5784AllHave29Days() {
        val months = generateSequence(tishrei30.plusDays(1)) { it.plusDays(it.hebrewDate().monthLength) }.take(3)
        assertEquals(
            listOf(HebrewMonth.CHESHVAN to 29, HebrewMonth.KISLEV to 29, HebrewMonth.TEVES to 29),
            months.map { it.hebrewDate().run { month to monthLength } }.toList(),
        )
    }

    @Test
    fun aKavuaOfThe30thSetThroughTishreiIsKeptOn30ShevatAndCanNowBeUprooted() {
        val h = History().apply { sightings("10:00", "$sivan30", "$av30", "$tishrei30") }
        assertTrue("kavua-hachodesh30" in h.timeline("$shevat30", "$shevat30").kinds("day of $shevat30"))
        // 30 Shevat, 30 Adar I and 30 Nissan pass with no period: set aside from the night after 30 Nissan.
        val passes = Presets.of(PresetId.CHASSIDISH).uprootedByPasses()
        val kavua =
            h.timeline(passes, LocalDate(2024, 1, 1), LocalDate(2024, 12, 31)).kavuahs.single {
                it.pattern.kind ==
                    KavuaKind.YOM_HACHODESH
            }
        assertEquals(
            date(5784, HebrewMonth.NISSAN, 30),
            assertNotNull(kavua.uprootedFrom).toLocalDateTime(h.place.timeZone).date,
        )
    }

    @Test
    fun aKavuaOfThe30thPastAShortMonthIsAsEachMinhagsSeferSays() {
        // Through Tammuz, which has no 30th.
        val h = History().apply { sightings("10:00", "$sivan30", "$av30", "$tishrei30") }

        fun kavuahs(preset: PresetId) =
            h.timeline(Presets.of(preset), shevat30, shevat30).kavuahs.filter {
                it.pattern.kind == KavuaKind.YOM_HACHODESH
            }
        // Like any other (NG Niddah 94:5, p. תתנג); its fourth 30th came with no period since.
        val full = kavuahs(PresetId.CHASSIDISH).single()
        assertNull(full.pattern.lechumraBy)
        assertTrue(full.cancelsOnahBeinonis)
        // Only lechumra (as BB 10:9 n. יא keeps one).
        val lechumra = kavuahs(PresetId.GENERAL_ASHKENAZI).single()
        assertEquals(RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH, lechumra.pattern.lechumraBy)
        assertFalse(lechumra.cancelsOnahBeinonis)
        // None, as only months in a row set one (TK 24:35 to 36, pp. תריד to תרטו).
        assertTrue(kavuahs(PresetId.CHABAD).isEmpty())
    }

    @Test
    fun forChabadThree30thsInMonthsInARowSetAVestKavua() {
        // Synthetic: in 5785 Tishrei, Cheshvan and Kislev all have a 30th.
        val inARow = listOf(HebrewMonth.TISHREI, HebrewMonth.CHESHVAN, HebrewMonth.KISLEV).map { date(5785, it, 30) }
        val h = History().apply { sightings("10:00", inARow) }
        val next = date(5785, HebrewMonth.SHEVAT, 30)
        val t = h.timeline(Presets.of(PresetId.CHABAD), next, next)
        assertTrue("kavua-hachodesh30" in t.kinds("day of $next"), "${t.kavuahs}")
        assertNull(
            t.kavuahs
                .single { it.pattern.kind == KavuaKind.YOM_HACHODESH }
                .pattern.lechumraBy,
        )
    }

    @Test
    fun aSightingOnThe30thBeforeTwoShortMonthsIsKeptOnTheFirst30thThatComes() {
        // 30 Tishrei 5784, then Cheshvan, Kislev and Teves of 29 days: the next 30th is 30 Shevat (Shiurei Taharah
        // ch. 30, p. תרלד; Orchos Taharah p. סה), with nothing to ask.
        val h = History().apply { sightings("10:00", "$tishrei30") }
        val t = h.timeline("$tishrei30", "$shevat30")
        assertTrue("hachodesh" in t.kinds("day of $shevat30"))
        assertEquals(emptyList(), t.ravQuestions())
        // Where her rav is asked each time, only past more than one such month.
        val asked = askedEachTime(RavQuestion.NEXT_THIRTIETH)
        assertEquals(listOf(RavQuestion.NEXT_THIRTIETH), h.timeline("$tishrei30", "$shevat30", asked).ravQuestions())
        val av = History().apply { sightings("10:00", "$av30") }
        assertEquals(emptyList(), av.timeline("$av30", "$tishrei30", asked).ravQuestions())
    }

    @Test
    fun aDateOrASirugOfThe30thIsFoundThroughTishrei() {
        val chain = History().apply { sightings("10:00", "$av30", "$tishrei30", "$shevat30") }
        assertTrue(
            chain.timeline("$av30", "$shevat30").kavuahs.any {
                it.pattern.kind == KavuaKind.YOM_HACHODESH && it.pattern.value == 30
            },
        )
        val sirug = History().apply { sightings("10:00", "$sivan30", "$tishrei30", "$adarI30") }
        assertTrue(
            sirug
                .timeline(
                    "$sivan30",
                    "$adarI30",
                ).kavuaSuggestions
                .any { it.kind == KavuaKind.SIRUG && it.value == 30 },
        )
    }

    @Test
    fun aDilugOfTheDateStillLooksOnlyThreeMonthsAheadUntilItTakesTheVeryNextMonth() {
        // Pinned as before ADR 0076, to be changed on purpose when the dilug takes the very next month.
        val shevat29 = date(5784, HebrewMonth.SHEVAT, 29)
        val adarI28 = date(5784, HebrewMonth.ADAR, 28)
        // 30 Tishrei, 29 Shevat, 28 Adar I: Shevat is past the three months the dilug still searches, so no dilug.
        val far = History().apply { sightings("10:00", "$tishrei30", "$shevat29", "$adarI28") }
        val suggested = far.timeline("$tishrei30", "$adarI28").kavuaSuggestions
        assertTrue(suggested.none { it.kind == KavuaKind.DILUG_YOM_HACHODESH })
        // 27 Tammuz, 28 Av, 29 Elul: the next is due on 30 Tishrei, and nothing is due after it.
        val tammuz27 = date(5783, HebrewMonth.TAMMUZ, 27)
        val elul29 = date(5783, HebrewMonth.ELUL, 29)
        val dilug = History().apply { sightings("10:00", "$tammuz27", "${date(5783, HebrewMonth.AV, 28)}", "$elul29") }
        dilug.decide(dilug.timeline("$tammuz27", "$elul29").kavuaSuggestions.single(), KavuaChoice.ACCEPTED)
        val t = dilug.timeline("2023-10-01", "2024-06-30")
        assertEquals(
            listOf("day of $tishrei30"),
            t.onahs.filter { "kavua-dilug-hachodesh" in it.kinds() }.map { "${it.slot}" },
        )
        assertNull(t.kavuahs.single { it.pattern.kind == KavuaKind.DILUG_YOM_HACHODESH }.uprootedFrom)
    }
}
