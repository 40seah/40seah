package app.fortyseah.engine.rules

import app.fortyseah.testing.byDay
import app.fortyseah.testing.customVestos
import app.fortyseah.testing.hebrewDay
import app.fortyseah.testing.kinds
import app.fortyseah.zmanim.plusDays
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A date that moves by a step each month, once it comes to the end of the month. Histories are synthetic, in Brooklyn,
 * by day, in 5787: Nissan, Sivan and Av have 30 days, Iyar, Tammuz and Elul 29.
 */
class StepPastTheMonthTest {
    private fun day(
        month: HebrewMonth,
        day: Int,
        year: Int = 5787,
    ): LocalDate = hebrewDay(year, month, day)

    /** The example of BB 29:5 (p. שסח): 26 Adar, 27 Nissan, 28 Iyar and 29 Sivan. */
    private val later =
        listOf(
            day(HebrewMonth.ADAR_II, 26),
            day(HebrewMonth.NISSAN, 27),
            day(HebrewMonth.IYAR, 28),
            day(HebrewMonth.SIVAN, 29),
        )

    /** The one of a step back (p. שסט): 4 Nissan, 3 Iyar, 2 Sivan and 1 Tammuz. */
    private val earlier =
        listOf(
            day(HebrewMonth.NISSAN, 4),
            day(HebrewMonth.IYAR, 3),
            day(HebrewMonth.SIVAN, 2),
            day(HebrewMonth.TAMMUZ, 1),
        )

    /** From the last of [dates] to the end of the year. */
    private fun after(
        dates: List<LocalDate>,
        settings: HalachicSettings,
    ): Timeline = byDay(dates).timeline(settings, dates.last().plusDays(1), day(HebrewMonth.TISHREI, 20, year = 5788))

    /** The days kept for the step, each with whether it is kept only lechumra. */
    private fun Timeline.stepDays(): List<Pair<LocalDate, Boolean>> =
        onahs.flatMap { onah ->
            onah.reasons
                .filterIsInstance<Reason.Kavua>()
                .filter { it.pattern.kind == KavuaKind.DILUG_YOM_HACHODESH }
                .map { onah.slot.dayDate to it.pattern.lechumra }
        }

    private fun lechumraOn(vararg days: LocalDate) = days.map { it to true }

    private val goesOn = (PresetId.bases - PresetId.CHABAD).map(Presets::of)

    @Test
    fun aStepPastTheEndOfTheMonthGoesOnInTheNextKeptOnlyLechumra() {
        // BB 29:5; SSH 189:7:3, p. שצד; DTH 7, תשובות ותוספות 15, p. 114 ("עליה לחוש לא' תשרי וכן הלאה").
        for (settings in goesOn) {
            val name = settings.preset.key
            assertEquals(
                lechumraOn(day(HebrewMonth.AV, 1), day(HebrewMonth.ELUL, 2), day(HebrewMonth.TISHREI, 3, year = 5788)),
                after(later, settings).stepDays(),
                name,
            )
            assertEquals(
                lechumraOn(day(HebrewMonth.TAMMUZ, 29), day(HebrewMonth.AV, 28), day(HebrewMonth.ELUL, 27)),
                after(earlier, settings).stepDays(),
                name,
            )
        }
    }

    @Test
    fun theVestosOfAnyPeriodAreKeptBesideAStepPastTheEndOfTheMonth() {
        // "חוץ ממה שיש לה לחוש לוסת החודש ולהפלגה ולעו"ב" (BB 29 n. יב): before it came there, the step alone was kept.
        for (settings in goesOn) {
            val name = settings.preset.key
            val t = after(earlier, settings)
            assertTrue("hachodesh" in t.kinds("day of ${day(HebrewMonth.AV, 1)}"), name)
            assertTrue("beinonis30" in t.kinds("day of ${day(HebrewMonth.TAMMUZ, 1).plusDays(29)}"), name)
            val inTheMonth = after(listOf(day(HebrewMonth.ADAR_II, 5)) + earlier.take(3), settings)
            assertEquals(
                listOf("kavua-dilug-hachodesh"),
                inTheMonth.kinds("day of ${day(HebrewMonth.TAMMUZ, 1)}"),
                name,
            )
            assertEquals(day(HebrewMonth.TAMMUZ, 1) to false, inTheMonth.stepDays().first(), name)
            assertTrue(inTheMonth.stepDays().drop(1).all { (_, lechumra) -> lechumra }, name)
        }
    }

    @Test
    fun afterThe30thTheStepGoesOnToTheFirstThoughTheNextMonthHasOnly29Days() {
        // 28 Nissan comes to 29 Iyar and 30 Sivan. After Tammuz, of 29 days, it is 1 Av. Three that pass set it aside.
        val dates = listOf(day(HebrewMonth.ADAR, 26), day(HebrewMonth.ADAR_II, 27), day(HebrewMonth.NISSAN, 28))
        val step = after(dates + day(HebrewMonth.IYAR, 29), Presets.of(PresetId.CHASSIDISH)).stepDays()
        assertEquals(
            listOf(
                day(HebrewMonth.SIVAN, 30) to false,
                day(HebrewMonth.AV, 1) to true,
                day(HebrewMonth.ELUL, 2) to true,
            ),
            step,
        )
    }

    @Test
    fun forChabadAStepEndsWithTheLastDayOfAMonthOrGoingBackWithTheFirst() {
        // "[יום כט בחודש חסר, ויום ל' בחודש מלא] ... נפקע ממנה כליל חשש זה" (TK 24:91, p. תרמט).
        val chabad = Presets.of(PresetId.CHABAD)
        assertEquals(emptyList(), after(earlier, chabad).stepDays())
        // 29 Sivan is not its last day, but Tammuz has no 30th.
        assertEquals(emptyList(), after(later, chabad).stepDays())
        // 29 Iyar is, so 30 Sivan is not kept, nor when no period came on the 29th.
        val toTheEnd = listOf(day(HebrewMonth.ADAR, 26), day(HebrewMonth.ADAR_II, 27), day(HebrewMonth.NISSAN, 28))
        assertEquals(emptyList(), after(toTheEnd + day(HebrewMonth.IYAR, 29), chabad).stepDays())
        assertEquals(lechumraOn(day(HebrewMonth.IYAR, 29)), after(toTheEnd, chabad).stepDays())
        // "חוששת לעונה בינונית מראייתה האחרונה, למרות שבשעת הראייה עדיין היתה בעלת ווסת קבוע".
        val t = after(toTheEnd + day(HebrewMonth.IYAR, 29), chabad)
        assertTrue("beinonis30" in t.kinds("day of ${day(HebrewMonth.IYAR, 29).plusDays(29)}"))
        // By its own option, for any minhag.
        val ends = customVestos { it.copy(stepPastTheMonth = StepPastTheMonth.ENDS) }
        assertEquals(emptyList(), after(later, ends).stepDays())
    }

    @Test
    fun aStepWhoseOwnPeriodsWentPastTheEndOfTheMonthIsKeptLechumraUntilFourAfterIt() {
        // 2 Sivan, 1 Tammuz, 29 Tammuz: "קבעה רק לחומרא" (BB 29 n. יג).
        val dates =
            listOf(
                day(HebrewMonth.SIVAN, 2),
                day(HebrewMonth.TAMMUZ, 1),
                day(HebrewMonth.TAMMUZ, 29),
                day(HebrewMonth.AV, 28),
                day(HebrewMonth.ELUL, 27),
                day(HebrewMonth.TISHREI, 26, year = 5788),
            )
        val chassidish = Presets.of(PresetId.CHASSIDISH)
        assertEquals(
            lechumraOn(day(HebrewMonth.AV, 28), day(HebrewMonth.ELUL, 27)),
            after(dates.take(3), chassidish).stepDays(),
        )
        assertTrue(after(dates.take(5), chassidish).kavuahs.all { it.pattern.lechumra || it.uprootedFrom != null })
        val next = day(HebrewMonth.CHESHVAN, 25, year = 5788)
        val t = byDay(dates).timeline(chassidish, next, next)
        assertEquals(listOf(next to false), t.stepDays())
        // For Chabad 2 Sivan and 1 Tammuz ended there, so those after it are the first three.
        val chabad = Presets.of(PresetId.CHABAD)
        assertEquals(emptyList(), after(dates.take(4), chabad).stepDays())
        assertEquals(
            lechumraOn(day(HebrewMonth.TISHREI, 26, year = 5788)),
            byDay(dates.take(5)).timeline(chabad, dates[4].plusDays(1), next.plusDays(-5)).stepDays(),
        )
    }

    @Test
    fun aStepPastTheEndOfTheMonthThatBeganOnAVestKavuaIsKeptFromItsOwnThree() {
        // 27 Adar I, Adar II and Nissan set a date, so of 27 Nissan, 28 Iyar, 29 Sivan and 1 Av the last three are its own.
        val dates =
            listOf(
                day(HebrewMonth.ADAR, 27),
                day(HebrewMonth.ADAR_II, 27),
                day(HebrewMonth.NISSAN, 27),
                day(HebrewMonth.IYAR, 28),
                day(HebrewMonth.SIVAN, 29),
                day(HebrewMonth.AV, 1),
            )
        for (settings in goesOn) {
            assertEquals(
                lechumraOn(day(HebrewMonth.ELUL, 2), day(HebrewMonth.TISHREI, 3, year = 5788)),
                after(dates, settings).stepDays(),
                settings.preset.key,
            )
        }
    }

    @Test
    fun aStepIsOfMonthsInARowAlone() {
        // 30 Tishrei 5784 and 29 Shevat are four months apart, and Cheshvan, Kislev and Teves have no 30th.
        val apart =
            listOf(
                day(HebrewMonth.TISHREI, 30, year = 5784),
                day(HebrewMonth.SHEVAT, 29, year = 5784),
                day(HebrewMonth.ADAR, 28, year = 5784),
            )
        val t = byDay(apart).timeline("${apart[0]}", "${apart[2]}")
        assertFalse(t.kavuahs.any { it.pattern.kind == KavuaKind.DILUG_YOM_HACHODESH })
    }
}
