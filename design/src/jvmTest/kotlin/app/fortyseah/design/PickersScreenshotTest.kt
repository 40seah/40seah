package app.fortyseah.design

import app.fortyseah.design.parts.DateDialog
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import kotlinx.datetime.LocalDate
import kotlin.test.Test

/** The date picker once it has faded in, in every language; drawing it also checks every text it uses exists. */
class PickersScreenshotTest : ScreenshotTests() {
    @Test
    fun theDatePickerDrawsInEveryLanguage() =
        inEveryLanguage { suffix, rtl ->
            lightAndDark("date-picker-$suffix", rtl, frames = SETTLING_FRAMES) {
                DateDialog(LocalDate(2026, 12, 11)) {}
            }
        }
}
