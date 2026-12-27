package app.fortyseah.design

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.ENGLISH
import app.fortyseah.design.text.civilSpan
import app.fortyseah.design.text.hebrewMonthName
import app.fortyseah.design.text.hebrewSpan
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.composed
import app.fortyseah.zmanim.hebrewDate
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** The month headings: one month, two in a year, or two across a new year, in either calendar. Synthetic dates. */
class MonthSpanTest : ScreenshotTests() {
    private fun text(make: @Composable () -> String) = composed<String> { it(make()) }

    private fun hebrew(
        first: LocalDate,
        last: LocalDate,
    ) = text { hebrewSpan(first.hebrewDate(), last.hebrewDate()) }

    @Test
    fun civilMonths() {
        assertEquals("December 2026", text { civilSpan(LocalDate(2026, 12, 1), LocalDate(2026, 12, 31)) })
        assertEquals("November – December 2026", text { civilSpan(LocalDate(2026, 11, 29), LocalDate(2026, 12, 5)) })
        assertEquals(
            "December 2026 – January 2027",
            text { civilSpan(LocalDate(2026, 12, 27), LocalDate(2027, 1, 2)) },
        )
    }

    @Test
    fun hebrewMonths() {
        // 1 Teves 5787 is 11 December 2026; 1 Tishrei 5787 is 12 September 2026.
        assertEquals("Teves 5787", hebrew(LocalDate(2026, 12, 11), LocalDate(2026, 12, 20)))
        assertEquals("Kislev – Teves 5787", hebrew(LocalDate(2026, 12, 1), LocalDate(2026, 12, 31)))
        assertEquals("Elul 5786 – Tishrei 5787", hebrew(LocalDate(2026, 9, 1), LocalDate(2026, 9, 30)))
    }

    @Test
    fun aLeapYearsAdarsAreToldApartInEveryLanguage() =
        inEveryLanguage { language, _ ->
            // 1 Adar I 5784 is 10 February 2024, 1 Adar II is 11 March 2024 and 1 Adar 5785 is 1 March 2025.
            val adars = listOf(LocalDate(2024, 2, 10), LocalDate(2024, 3, 11), LocalDate(2025, 3, 1))
            val names = adars.map { text { hebrewMonthName(it.hebrewDate()) } }
            val hebrew = listOf("אדר א׳", "אדר ב׳", "אדר")
            assertEquals(if (language == ENGLISH) listOf("Adar I", "Adar II", "Adar") else hebrew, names, language)
        }
}
