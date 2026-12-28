package app.fortyseah.zmanim.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.startingClock
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.model.zmanimDay
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.time.Instant

/** The zmanim page as every app built on it shows it, by the starting rules and luach times. */
class ZmanimScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val today = LocalDate(2026, 12, 11)

    /** Where a pull-down's handle sits, near the top of the page, mid-width (360 dp and up). */
    private val handle = DpOffset(180.dp, 20.dp)

    private data class Shot(
        val name: String,
        val day: Int,
        val full: Boolean,
        val dark: Boolean = false,
        val fontScale: Float = 1f,
        val tap: DpOffset? = null,
        val clock: HalachicClock = startingClock,
    )

    private val everyShita = LuachZman.entries.associateWith { it.shitos }

    /** The page on [day] by [clock], with every time by every shita when [full]; nothing happens on a tap. */
    @Composable
    private fun Page(
        day: LocalDate,
        full: Boolean,
        clock: HalachicClock = startingClock,
    ) = ZmanimScreen(
        brooklyn,
        day,
        0,
        { zmanimDay(it, brooklyn, clock, if (full) everyShita else emptyMap()) },
        now,
        full,
        false,
        {},
        {},
        {},
        {},
    )

    /**
     * Today's page, Shabbos by Chabad's times, one three days on (with the Today chip), and the
     * pull-down open at the largest text with All times on and Another city off, in both themes and every language.
     */
    @Test
    fun thePageDrawsInEveryLanguageAndTheme() =
        inEveryLanguage { suffix, rtl ->
            listOf(
                Shot("zmanim", 0, full = false),
                Shot("zmanim-havdalah", 1, full = false, clock = chabadClock),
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
                    Page(today.plusDays(shot.day), shot.full, shot.clock)
                }
            }
        }

    /** Every shita on a Shabbos by Chabad's times, the longest page: whole, or a scroll away, in every window. */
    @Test
    fun thePageIsWholeOrAScrollAwayInEveryWindow() =
        wholeInEveryWindow("zmanim", mapOf("full" to { Page(today.plusDays(1), full = true, chabadClock) }))
}
