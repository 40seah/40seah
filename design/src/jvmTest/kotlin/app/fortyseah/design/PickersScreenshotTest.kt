package app.fortyseah.design

import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.design.parts.DateDialog
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import kotlinx.datetime.LocalDate
import kotlin.test.Test

/** The date picker once it has faded in, in every language; drawing it also checks every text it uses exists. */
class PickersScreenshotTest : ScreenshotTests() {
    /** Where the picker's month is, which opens the years. */
    private val month = DpOffset(100.dp, 286.dp)
    private val monthInRtl = DpOffset(300.dp, 286.dp)

    @Test
    fun theDatePickerDrawsInEveryLanguage() =
        inEveryLanguage { suffix, rtl ->
            lightAndDark("date-picker-$suffix", rtl, frames = SETTLING_FRAMES) {
                DateDialog(LocalDate(2026, 12, 11)) {}
            }
            // Its list of years, from a month of an earlier one, so this year stands among them unchosen.
            themed("date-picker-years-$suffix", rtl, dark = true, tap = if (rtl) monthInRtl else month) {
                DateDialog(LocalDate(2025, 12, 11)) {}
            }
            themed(
                "date-picker-large-text-$suffix",
                rtl,
                window = TestWindow.TINY,
                fontScale = LARGEST_FONT,
                frames = SETTLING_FRAMES,
            ) { DateDialog(LocalDate(2026, 12, 11)) {} }
        }
}
