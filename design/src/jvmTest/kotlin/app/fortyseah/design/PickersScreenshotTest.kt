package app.fortyseah.design

import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.DateDialog
import app.fortyseah.design.parts.TimeDialog
import app.fortyseah.design.theme.Sizes
import app.fortyseah.screenkit.FRAME_NANOS
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.middleOf
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.type
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertTrue

/** The date and time pickers once they have faded in, in every language; drawing it also checks every text it uses exists. */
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
    fun theDatePickerIsWholeInEveryWindow() =
        wholeInEveryWindow("date-picker", mapOf("days" to picker, "no-date" to { DateDialog(null) {} }))

    @Test
    fun aDateCanBeTypedAtTheLargestTextOnTheSmallestPhone() =
        drawnWhole(
            "date-picker-typing",
            TestWindow.TINY,
            fontScale = LARGEST_FONT,
            open = { it.settle(it.tapOn(it.nodeNamed("Switch to text input mode"), it.settle(0))) },
            check = { scene ->
                scene.type(0, "12112026")
                scene.settle(TYPED)
                assertTrue("Dec 11, 2026" in scene.texts(), "the date typed is the one chosen")
            },
        ) { DateDialog(null) {} }

    /** In the whole window, not a page's room: a dialog covers the tabs too. */
    @Test
    fun theTimePickerIsWholeInEveryWindow() {
        val picker = @Composable { TimeDialog("Tue, Dec 8", LocalTime(16, 10)) {} }
        inEveryWindow("time-picker", mapOf("day" to picker)) { name, window, fontScale, rtl, page ->
            drawnWhole(name, window, rtl, fontScale, open = { it.settle(0) }, check = { scene ->
                val named = scene.placedNodes().filter { (textsOf(it) + descriptionsOf(it)).any() }
                val rows = named.map { it.boundsInRoot }.sortedBy { it.top }
                val blank = rows.zipWithNext { above, below -> below.top - above.bottom }.max()
                assertTrue(blank < 2 * Sizes.Touch.value, "$name has $blank px with nothing in them")
            }, content = page)
        }
    }

    private companion object {
        /** After the picker has opened and changed to typing. */
        const val TYPED = 3 * SETTLING_FRAMES * FRAME_NANOS
    }
}
