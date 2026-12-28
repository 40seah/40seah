package app.fortyseah.zmanim.ui

import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.startingClock
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlin.test.Test

/** The zmanim page as every app built on it shows it, by the starting rules and luach times. */
class ZmanimScreenshotTest : ScreenshotTests() {
    /** Where a pull-down's handle sits, near the top of the page, mid-width (360 dp and up). */
    private val handle = DpOffset(180.dp, 20.dp)

    private data class Shot(
        val name: String,
        val day: LocalDate,
        val full: Boolean,
        val dark: Boolean = false,
        val height: Int = TestWindow.PHONE.height,
        val fontScale: Float = 1f,
        val tap: DpOffset? = null,
        val clock: HalachicClock = startingClock,
    )

    /**
     * Today's page, Shabbos by Chabad's times, Erev Pesach with every time there is (and the Today chip), and the
     * pull-down open at the largest text with All times on and Another city off, in both themes and every language.
     */
    @Test
    fun thePageDrawsInEveryLanguageAndTheme() =
        inEveryLanguage { suffix, rtl ->
            listOf(
                Shot("zmanim", friday, full = false),
                Shot("zmanim-havdalah", friday.plusDays(1), full = false, clock = chabadClock),
                Shot("zmanim-full", LocalDate(2027, 4, 21), full = true, dark = true, height = WHOLE_PAGE),
                Shot("zmanim-strip-large-text", friday, full = true, fontScale = LARGEST_FONT, tap = handle),
                Shot(
                    "zmanim-strip-large-text-dark",
                    friday,
                    full = true,
                    dark = true,
                    fontScale = LARGEST_FONT,
                    tap = handle,
                ),
            ).forEach { shot ->
                themed(
                    "${shot.name}-$suffix",
                    rtl,
                    dark = shot.dark,
                    height = shot.height,
                    fontScale = shot.fontScale,
                    tap = shot.tap,
                ) {
                    Page(shot.day, shot.full, shot.clock)
                }
            }
        }

    /** Every shita on a Shabbos by Chabad's times, the longest page: whole, or a scroll away, in every window. */
    @Test
    fun thePageIsWholeOrAScrollAwayInEveryWindow() =
        wholeInEveryWindow("zmanim", mapOf("full" to { Page(friday.plusDays(1), full = true, chabadClock) }))

    private companion object {
        /** Tall enough, in dp, for the page with every shita to be drawn to its end. */
        const val WHOLE_PAGE = 2400
    }
}
