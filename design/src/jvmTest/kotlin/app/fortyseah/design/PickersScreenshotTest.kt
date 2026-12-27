package app.fortyseah.design

import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.DateDialog
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.middleOf
import app.fortyseah.screenkit.textsOf
import kotlinx.datetime.LocalDate
import kotlin.test.Test

/** The date picker once it has faded in, in every language; drawing it also checks every text it uses exists. */
class PickersScreenshotTest : ScreenshotTests() {
    private val picker = @Composable { DateDialog(LocalDate(2026, 12, 11)) {} }

    @Test
    fun theDatePickerDrawsInEveryLanguage() =
        inEveryLanguage { suffix, rtl ->
            lightAndDark("date-picker-$suffix", rtl, frames = SETTLING_FRAMES, content = picker)
            // Its list of years, from a month of an earlier one, so this year stands among them unchosen.
            val lastYear = @Composable { DateDialog(LocalDate(2025, 12, 11)) {} }
            // The month over the days: "December 2025".
            val month = middleOf(rtl, lastYear) { node -> textsOf(node).any { it.substringAfter(' ') == "2025" } }
            themed("date-picker-years-$suffix", rtl, dark = true, tap = month, content = lastYear)
        }

    @Test
    fun theDatePickerIsWholeInEveryWindow() = wholeInEveryWindow("date-picker", mapOf("days" to picker))

    @Test
    fun aDateCanBeTypedAtTheLargestText() {
        val pencil = middleOf(content = picker) { descriptionsOf(it) == listOf("Switch to text input mode") }
        themed("date-picker-typing", dark = true, tap = pencil, content = picker)
        themed("date-picker-typing-large-text", fontScale = LARGEST_FONT, tap = pencil, content = picker)
    }
}
