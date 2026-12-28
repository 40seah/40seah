package app.fortyseah.zmanim.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.design.theme.Sizes
import app.fortyseah.screenkit.CLOCK_TIME
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SampleFrame
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.TestWindow.SMALL_SIDE
import app.fortyseah.screenkit.TestWindow.TINY_SIDE
import app.fortyseah.screenkit.layoutsOf
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whileInWindow
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.startingClock
import app.fortyseah.testing.startingShitos
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.model.zmanimDay
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The zmanim page as every app built on it shows it, by the starting rules and luach times. */
class ZmanimScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val today = LocalDate(2026, 12, 11)

    private data class Shot(
        val name: String,
        val day: Int,
        val full: Boolean,
        val dark: Boolean = false,
        val fontScale: Float = 1f,
        val pulledDown: Boolean = false,
        val window: TestWindow = TestWindow.PHONE,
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
     * Today's page, Shabbos by Chabad's times, one three days on (with the Today chip), and at the largest text the
     * pull-down open, with All times on and Another city off, and a small phone on its side; in every language.
     */
    @Test
    fun thePageDrawsInEveryLanguageAndTheme() =
        inEveryLanguage { suffix, rtl ->
            listOf(
                Shot("zmanim", 0, full = false),
                Shot("zmanim-havdalah", 1, full = false, clock = chabadClock),
                Shot("zmanim-full", 3, full = true, dark = true),
                Shot("zmanim-strip-large-text", 0, full = true, fontScale = LARGEST_FONT, pulledDown = true),
                Shot("zmanim-strip-large-text-dark", 0, true, dark = true, LARGEST_FONT, pulledDown = true),
                Shot("zmanim-side-large-text-dark", 1, true, dark = true, LARGEST_FONT, window = SMALL_SIDE),
                Shot("zmanim-side-strip-large-text", 1, true, dark = false, LARGEST_FONT, true, TINY_SIDE),
            ).forEach { shot ->
                val handle = DpOffset(shot.window.width.dp / 2, shot.window.insets.statusBar + Sizes.HandleArea / 2)
                themed(
                    "${shot.name}-$suffix",
                    rtl,
                    shot.dark,
                    shot.window,
                    fontScale = shot.fontScale,
                    tap = handle.takeIf { shot.pulledDown },
                ) {
                    SampleFrame { Page(today.plusDays(shot.day), shot.full, shot.clock, it) }
                }
            }
        }

    /**
     * All times on a Shabbos by Chabad's times, the longest page: whole, or a scroll away, in every window, with a time
     * on its first screen. In the whole window, by which the headings are sized, with an app's tabs.
     */
    @Test
    fun thePageIsWholeOrAScrollAwayInEveryWindowAndOpensOnATime() {
        val page = @Composable { SampleFrame { Page(today.plusDays(1), full = true, chabadClock, it) } }
        inEveryWindow("zmanim", mapOf("full" to page)) { name, window, fontScale, rtl, content ->
            drawnWhole(name, window, rtl, fontScale, check = { scene ->
                val times = scene.placedNodes().filter { node -> textsOf(node).any(CLOCK_TIME::containsMatchIn) }
                assertTrue(times.any { it.boundsInRoot.height >= it.size.height }, "no time on $name's first screen")
            }, content = content)
        }
    }

    /** The place and the date are as large as the phone asks for wherever a time has room under them. */
    @Test
    fun onlyAShortWindowKeepsTheHeadingsSmall() =
        TestWindow.entries.forEach { window ->
            whileInWindow(window, fontScale = LARGEST_FONT, content = { Page(today, full = true) }) { scene ->
                val most = if (window in listOf(SMALL_SIDE, TINY_SIDE)) 1.2f else LARGEST_FONT
                listOf("Brooklyn, NY", "Fri, Dec 11").forEach { heading ->
                    val layout = layoutsOf(scene.nodeShowing(heading)).single()
                    assertEquals(most, layout.layoutInput.density.fontScale, "$heading in ${window.name}")
                }
            }
        }
}
