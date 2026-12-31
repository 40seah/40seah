package app.fortyseah.design

import app.fortyseah.design.text.dayMonthText
import app.fortyseah.design.text.hebrewDateText
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.composed
import app.fortyseah.zmanim.hebrewDate
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse

/** Synthetic dates. */
class DatesTest : ScreenshotTests() {
    /** A line may break at an ordinary space, and would leave "Dec" on one line and "31" on the next. */
    @Test
    fun aDaysNumberStaysOnALineWithItsMonth() =
        inEveryLanguage { language, _ ->
            val date = LocalDate(2026, 12, 31)
            listOf(composed { it(dayMonthText(date)) }, composed { it(hebrewDateText(date.hebrewDate())) }).forEach {
                assertFalse(' ' in it, "$it in $language")
            }
        }
}
