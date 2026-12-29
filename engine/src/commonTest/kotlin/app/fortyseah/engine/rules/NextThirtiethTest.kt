package app.fortyseah.engine.rules

import app.fortyseah.testing.History
import app.fortyseah.testing.askedEachTime
import app.fortyseah.testing.hebrewDay
import app.fortyseah.testing.kinds
import app.fortyseah.testing.uprootedByPasses
import app.fortyseah.zmanim.hebrewDate
import app.fortyseah.zmanim.monthLength
import app.fortyseah.zmanim.plusDays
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
    private val sivan30 = hebrewDay(5783, HebrewMonth.SIVAN, 30)
    private val av30 = hebrewDay(5783, HebrewMonth.AV, 30)
    private val tishrei30 = hebrewDay(5784, HebrewMonth.TISHREI, 30)
    private val shevat30 = hebrewDay(5784, HebrewMonth.SHEVAT, 30)
    private val adarI30 = hebrewDay(5784, HebrewMonth.ADAR, 30)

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
            hebrewDay(5784, HebrewMonth.NISSAN, 30),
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
        assertFalse(full.pattern.lechumra)
        // Only lechumra (as BB 10:9 n. יא keeps one).
        val lechumra = kavuahs(PresetId.GENERAL_ASHKENAZI).single()
        assertEquals(RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH, lechumra.pattern.lechumraBy)
        // None, as only months in a row set one (TK 24:35 to 36, pp. תריד to תרטו).
        assertTrue(kavuahs(PresetId.CHABAD).isEmpty())
    }

    @Test
    fun forChabadThree30thsInMonthsInARowSetAVestKavua() {
        // Synthetic: in 5785 Tishrei, Cheshvan and Kislev all have a 30th.
        val inARow =
            listOf(
                HebrewMonth.TISHREI,
                HebrewMonth.CHESHVAN,
                HebrewMonth.KISLEV,
            ).map { hebrewDay(5785, it, 30) }
        val h = History().apply { sightings("10:00", inARow) }
        val next = hebrewDay(5785, HebrewMonth.SHEVAT, 30)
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
        val found = sirug.timeline("$sivan30", "$adarI30").kavuahs.map { it.pattern.kind to it.pattern.value }
        assertTrue(KavuaKind.SIRUG to 30 in found, "$found")
    }

    @Test
    fun a30thOfEverySecondMonthPastAShortMonthIsAsEachMinhagKeepsA30th() {
        // 30 Sivan, 30 Tishrei and 30 Adar I: each two months on, by the months that have a 30th.
        val h = History().apply { sightings("10:00", "$sivan30", "$tishrei30", "$adarI30") }

        fun sirugim(settings: HalachicSettings) =
            h
                .timeline(settings, adarI30, adarI30)
                .kavuahs
                .map { it.pattern }
                .filter { it.kind == KavuaKind.SIRUG }
        assertFalse(sirugim(Presets.of(PresetId.CHASSIDISH)).single().lechumra)
        assertEquals(
            RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH,
            sirugim(Presets.of(PresetId.GENERAL_ASHKENAZI)).single().lechumraBy,
        )
        assertTrue(sirugim(Presets.of(PresetId.CHABAD)).isEmpty())
    }
}
