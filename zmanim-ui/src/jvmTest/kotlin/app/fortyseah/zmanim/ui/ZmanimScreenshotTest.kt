package app.fortyseah.zmanim.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.design.parts.TabFrame
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SampleTab
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.textsOf
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.startingClock
import app.fortyseah.testing.startingShitos
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.model.zmanimDay
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertTrue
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

    /** The page on [day] by [clock], with all times when [full]; nothing happens on a tap. */
    @Composable
    private fun Page(
        day: LocalDate,
        full: Boolean,
        clock: HalachicClock = startingClock,
        modifier: Modifier = Modifier,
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
        modifier,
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

    /**
     * All times on a Shabbos by Chabad's times, the longest page: whole, or a scroll away, in every window, with a time
     * on its first screen. In the whole window, by which the headings are sized, with an app's tabs.
     */
    @Test
    fun thePageIsWholeOrAScrollAwayInEveryWindowAndOpensOnATime() {
        val page = @Composable {
            TabFrame(SampleTab.entries, SampleTab.First, {}) { Page(today.plusDays(1), full = true, chabadClock, it) }
        }
        inEveryWindow("zmanim", mapOf("full" to page)) { name, window, fontScale, rtl, content ->
            drawnWhole(name, window, rtl, fontScale, check = { scene ->
                val times = scene.placedNodes().filter { node -> textsOf(node).any(TIME::matches) }
                assertTrue(times.any { it.boundsInRoot.height >= it.size.height }, "no time on $name's first screen")
            }, content = content)
        }
    }

    private companion object {
        /** A time on either clock, such as "7:09 AM" or "16:32". */
        val TIME = Regex(""".*\d:\d\d.*""")
    }
}
