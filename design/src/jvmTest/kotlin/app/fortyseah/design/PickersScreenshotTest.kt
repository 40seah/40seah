package app.fortyseah.design

import app.fortyseah.design.parts.DateDialog
import app.fortyseah.screenkit.ScreenshotTests
import kotlinx.datetime.LocalDate
import kotlin.test.Test

/** The date picker, drawn in every language; drawing it also checks every text it uses exists. */
class PickersScreenshotTest : ScreenshotTests() {
    @Test
    fun theDatePickerDrawsInEveryLanguage() =
        inEveryLanguage { suffix, rtl -> themed("date-picker-$suffix", rtl) { DateDialog(LocalDate(2026, 12, 11)) {} } }
}
