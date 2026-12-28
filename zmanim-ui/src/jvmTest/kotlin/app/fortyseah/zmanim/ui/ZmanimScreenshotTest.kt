package app.fortyseah.zmanim.ui

import androidx.compose.runtime.Composable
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
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.startingClock
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The zmanim page as every app built on it shows it, by the starting rules and luach times. */
class ZmanimScreenshotTest : ScreenshotTests() {
    private data class Shot(
        val name: String,
        val day: LocalDate,
        val full: Boolean,
        val dark: Boolean = false,
        val height: Int = TestWindow.PHONE.height,
        val fontScale: Float = 1f,
        val pulledDown: Boolean = false,
        val window: TestWindow = TestWindow.PHONE,
        val clock: HalachicClock = startingClock,
    )

    /**
     * Today's page, Shabbos by Chabad's times, Erev Pesach with every shita and the times of chametz, and at the largest
     * text the pull-down open, with All times on and Another city off, and a small phone on its side; in every language.
     */
    @Test
    fun thePageDrawsInEveryLanguageAndTheme() =
        inEveryLanguage { suffix, rtl ->
            listOf(
                Shot("zmanim", friday, full = false),
                Shot("zmanim-havdalah", friday.plusDays(1), full = false, clock = chabadClock),
                Shot("zmanim-full", LocalDate(2027, 4, 21), full = true, dark = true, height = WHOLE_PAGE),
                Shot("zmanim-strip-large-text", friday, full = true, fontScale = LARGEST_FONT, pulledDown = true),
                Shot(
                    "zmanim-strip-large-text-dark",
                    friday,
                    full = true,
                    dark = true,
                    fontScale = LARGEST_FONT,
                    pulledDown = true,
                ),
                Shot(
                    "zmanim-side-large-text-dark",
                    friday.plusDays(1),
                    full = true,
                    dark = true,
                    height = SMALL_SIDE.height,
                    fontScale = LARGEST_FONT,
                    window = SMALL_SIDE,
                ),
                Shot(
                    "zmanim-side-strip-large-text",
                    friday.plusDays(1),
                    full = true,
                    height = TINY_SIDE.height,
                    fontScale = LARGEST_FONT,
                    pulledDown = true,
                    window = TINY_SIDE,
                ),
            ).forEach { shot ->
                val handle = DpOffset(shot.window.width.dp / 2, shot.window.insets.statusBar + Sizes.HandleArea / 2)
                themed(
                    "${shot.name}-$suffix",
                    rtl,
                    shot.dark,
                    shot.window,
                    height = shot.height,
                    fontScale = shot.fontScale,
                    tap = handle.takeIf { shot.pulledDown },
                ) {
                    SampleFrame { Page(shot.day, shot.full, shot.clock, it) }
                }
            }
        }

    /**
     * Every shita, on a Shabbos whose Havdalah has a row of its own: whole, or a scroll away, in every window, with a
     * time on its first screen. In the whole window, by which the headings are sized, with an app's tabs.
     */
    @Test
    fun thePageIsWholeOrAScrollAwayInEveryWindowAndOpensOnATime() {
        // Its evening has the last time of Kiddush Levana too, one of the longest names.
        val shabbos = LocalDate(2027, 2, 20)
        val page = @Composable { SampleFrame { Page(shabbos, full = true, chabadClock, it) } }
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
            whileInWindow(window, fontScale = LARGEST_FONT, content = { Page(friday, full = true) }) { scene ->
                val most = if (window in listOf(SMALL_SIDE, TINY_SIDE)) 1.2f else LARGEST_FONT
                listOf("Brooklyn, NY", "Fri, Dec 11").forEach { heading ->
                    val layout = layoutsOf(scene.nodeShowing(heading)).single()
                    assertEquals(most, layout.layoutInput.density.fontScale, "$heading in ${window.name}")
                }
            }
        }

    private companion object {
        /** Tall enough, in dp, for the page with every shita to be drawn to its end. */
        const val WHOLE_PAGE = 2600
    }
}
