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
            // In Teves, Adar I and Adar II, whose names have a space of their own.
            val dates = listOf(LocalDate(2026, 12, 31), LocalDate(2027, 2, 10), LocalDate(2027, 3, 22))
            composed { keep -> keep(dates.flatMap { listOf(dayMonthText(it), hebrewDateText(it.hebrewDate())) }) }
                .forEach { assertFalse(' ' in it, "$it in $language") }
        }
}
