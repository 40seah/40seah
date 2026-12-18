package app.fortyseah.ui.zmanim

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.startingShitos
import app.fortyseah.ui.LARGEST_FONT
import app.fortyseah.ui.ScreenshotTests
import app.fortyseah.ui.model.zmanimDay
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.time.Instant

/** The zmanim page as every app built on it shows it, by the starting rules and luach times. */
class ZmanimScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val today = LocalDate(2026, 12, 11)
    private val clock = HalachicClock()

    /** Where a pull-down's handle sits, near the top of the page, mid-width (360 dp and up). */
    private val handle = DpOffset(180.dp, 20.dp)

    private data class Shot(
        val name: String,
        val day: Int,
        val full: Boolean,
        val dark: Boolean = false,
        val fontScale: Float = 1f,
        val tap: DpOffset? = null,
    )

    /** The page on [day], with all times when [full]; nothing happens on a tap. */
    @Composable
    private fun Page(
        day: LocalDate,
        full: Boolean,
    ) = ZmanimScreen(
        brooklyn,
        day,
        0,
        { zmanimDay(it, brooklyn, clock, if (full) startingShitos else emptyMap()) },
        now,
        full,
        false,
        {},
        {},
        {},
        {},
        {},
    )

    /**
     * Today's page, one three days on (with the Today chip), and the pull-down open at the largest text with All times
     * on and Another city off, in both themes and every language.
     */
    @Test
    fun thePageDrawsInEveryLanguageAndTheme() =
        inEveryLanguage { suffix, rtl ->
            listOf(
                Shot("zmanim", 0, full = false),
                Shot("zmanim-full", 3, full = true, dark = true),
                Shot("zmanim-strip-large-text", 0, full = true, fontScale = LARGEST_FONT, tap = handle),
                Shot(
                    "zmanim-strip-large-text-dark",
                    0,
                    full = true,
                    dark = true,
                    fontScale = LARGEST_FONT,
                    tap = handle,
                ),
            ).forEach { shot ->
                themed("${shot.name}-$suffix", rtl, dark = shot.dark, fontScale = shot.fontScale, tap = shot.tap) {
                    Page(today.plusDays(shot.day), shot.full)
                }
            }
        }

    /** With all times, the longest the page gets: whole, or a scroll away, in every window. */
    @Test
    fun thePageIsWholeOrAScrollAwayInEveryWindow() =
        wholeInEveryWindow("zmanim", mapOf("full" to { Page(today, full = true) }))
}
