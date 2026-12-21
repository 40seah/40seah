package app.fortyseah.engine.rules

import app.fortyseah.engine.time.hebrewDate
import app.fortyseah.engine.time.monthLength
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.History
import app.fortyseah.testing.customVestos
import app.fortyseah.testing.kinds
import app.fortyseah.testing.ravQuestions
import app.fortyseah.testing.uprootedByPasses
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
        // 30 Shevat, 30 Adar I and 30 Nisan pass with no period: set aside from the night after 30 Nisan.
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
    fun aKavuaOfThe30thPastAShortMonthIsKeptOnlyLechumraByTheStricterDefault() {
        // Through Tammuz, which has no 30th (BB 10:9 n. יא; rav question 12).
        val h = History().apply { sightings("10:00", "$sivan30", "$av30", "$tishrei30") }

        fun kavua(settings: HalachicSettings) =
            h.timeline(settings, shevat30, shevat30).kavuahs.single { it.pattern.kind == KavuaKind.YOM_HACHODESH }
        val lechumra = kavua(Presets.of(PresetId.CHASSIDISH))
        assertEquals(RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH, lechumra.pattern.lechumraBy)
        assertFalse(lechumra.cancelsOnahBeinonis)
        val full = kavua(customVestos { it.copy(kavuaPastShortMonth = KavuaPastShortMonth.FULL) })
        assertNull(full.pattern.lechumraBy)
        assertTrue(full.cancelsOnahBeinonis)
    }

    @Test
    fun aSightingOnThe30thBeforeTwoShortMonthsAsksAboutTheNext30th() {
        // 30 Tishrei 5784, then Cheshvan, Kislev and Teves of 29 days: the next 30th is 30 Shevat (rav question 12).
        val h = History().apply { sightings("10:00", "$tishrei30") }
        assertTrue(RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH in h.timeline("$tishrei30", "$shevat30").ravQuestions())
        val av = History().apply { sightings("10:00", "$av30") }
        assertTrue(RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH !in av.timeline("$av30", "$tishrei30").ravQuestions())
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
