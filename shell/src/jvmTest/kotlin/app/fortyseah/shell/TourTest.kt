package app.fortyseah.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fortyseah.design.parts.Chip
import app.fortyseah.design.parts.ShowcaseState
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.res.skip
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.doubleTapOn
import app.fortyseah.screenkit.heard
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.offers
import app.fortyseah.screenkit.playUntil
import app.fortyseah.screenkit.pressBack
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.shell.res.Res
import app.fortyseah.shell.res.notif_keep
import app.fortyseah.shell.res.notif_never_sleeping
import app.fortyseah.shell.res.settings_search_none
import app.fortyseah.shell.res.settings_tour
import app.fortyseah.shell.res.setup_done
import app.fortyseah.shell.res.tour_again
import app.fortyseah.shell.res.tour_offer_title
import app.fortyseah.shell.res.tour_pause
import app.fortyseah.shell.res.tour_play
import app.fortyseah.shell.res.whats_new
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import app.fortyseah.design.res.Res as DesignRes

/** The frame of a tour, with pages made up here: what takes the user through them, and what its one button does. */
class TourTest : ScreenshotTests() {
    private enum class MadeUpPage(
        override val title: StringResource,
        override val line: StringResource,
    ) : TourText {
        FIRST(Res.string.whats_new, Res.string.notif_keep),
        SECOND(Res.string.settings_tour, Res.string.notif_never_sleeping),
        THIRD(Res.string.tour_offer_title, Res.string.settings_search_none),
    }

    /** How often what the pictures play on was opened and closed. */
    private var opened = 0
    private var closed = 0

    /** Each page's picture is a button, which the finger taps, and then the text [OVER]. */
    @Composable
    private fun Tour(onClose: () -> Unit = {}) =
        TourPages(MadeUpPage.entries, ownsBack = false, onClose) { _, resting ->
            PlayedAgain(open = {
                opened++
                AutoCloseable { closed++ }
            }) { _, onAgain ->
                var isOver by remember { mutableStateOf(false) }
                val play: suspend ShowcaseState.() -> Unit = {
                    rest(3.seconds)
                    tap(NEXT)
                    rest(1.seconds)
                }
                PlayedPicture(resting, onAgain, phoneTall = false, play = play) {
                    if (isOver) Text(OVER) else Chip(NEXT, onClick = { isOver = true })
                }
            }
        }

    /** The whole tour, telling whether it was left. */
    private fun <T> touring(act: ImageComposeScene.(left: () -> Boolean) -> T): T {
        var left = false
        return whileComposed(content = { Tour { left = true } }) { it.act { left } }
    }

    @Test
    fun aDoubleTapOnTheOneButtonPressesItOnce() =
        touring {
            var time = settle(playUntil { offers(Res.string.tour_again) })

            fun doubleTap(button: StringResource) {
                time = settle(doubleTapOn(nodeNamed(string(button)), time))
            }
            doubleTap(Res.string.tour_again)
            assertTrue(offers(Res.string.tour_pause), "it plays again")
            doubleTap(Res.string.tour_pause)
            assertTrue(offers(Res.string.tour_play), "it is paused")
        }

    @Test
    fun askingForLessMotionInTheMiddleShowsTheLastPicture() {
        var lessMotion by mutableStateOf(false)
        val changing = @Composable { CompositionLocalProvider(LocalReduceMotion provides lessMotion) { Tour() } }
        whileComposed(content = changing) { scene ->
            val time = scene.settle(0L, frames = 10)
            assertFalse(OVER in scene.texts())
            lessMotion = true
            scene.settle(time)
            assertTrue(OVER in scene.texts(), "${scene.texts()}")
            assertFalse(scene.offers(Res.string.tour_pause))
        }
    }

    @Test
    fun aPageComesBackAfreshAndEachTimeOpensOnce() =
        touring {
            var time = playUntil { offers(Res.string.tour_again) }
            assertEquals(1, opened)
            time = tapText(string(DesignRes.string.setup_continue), time)
            assertEquals(2, opened)
            pressBack(time)
            assertEquals(3, opened)
            assertEquals(2, closed)
            assertTrue(offers(Res.string.tour_pause), "it plays from its start again")
        }

    @Test
    fun turningThePhoneKeepsThePictureAsItWas() {
        var onItsSide by mutableStateOf(false)
        val turned =
            @Composable {
                val (long, short) = TestWindow.PHONE.run { height.dp to width.dp }
                Box(if (onItsSide) Modifier.size(long, short) else Modifier.size(short, long)) { Tour() }
            }
        val long = TestWindow.PHONE.height
        whileComposed(long, long, content = turned) { scene ->
            val begun = scene.settle(0L)
            val time = scene.settle(scene.tapOn(scene.nodeNamed(string(Res.string.tour_pause)), begun))
            assertTrue(scene.offers(Res.string.tour_play))
            onItsSide = true
            scene.settle(time)
            assertTrue(scene.offers(Res.string.tour_play), "still paused: ${scene.heard()}")
        }
    }

    @Test
    fun continueAndBackGoThroughThePagesAndOutOfThem() =
        touring { left ->
            var time = settle(0L)
            val titles = MadeUpPage.entries.map { string(it.title) }

            fun shown() = titles.single { it in heard() }

            fun press(key: StringResource) {
                time = tapText(string(key), time)
            }
            titles.dropLast(1).forEach {
                assertEquals(it, shown())
                assertTrue(offers(DesignRes.string.skip))
                press(DesignRes.string.setup_continue)
            }
            assertEquals(titles.last(), shown())
            assertFalse(offers(DesignRes.string.skip), "the last page has nothing left to skip")
            time = pressBack(time)
            assertEquals(titles[1], shown())
            press(DesignRes.string.setup_continue)
            assertFalse(left())
            press(Res.string.setup_done)
            assertTrue(left())
        }

    @Test
    fun skipAndBackLeaveFromTheFirstPage() {
        val ways: List<ImageComposeScene.() -> Unit> =
            listOf(
                { tapText(string(DesignRes.string.skip), settle(0L)) },
                { pressBack(settle(0L)) },
            )
        ways.forEach { way ->
            touring { left ->
                way()
                assertTrue(left())
            }
        }
    }

    @Test
    fun aScreenReaderReadsTheHeadingAndTheSentenceAndNothingOfThePicture() =
        touring {
            settle(0L, frames = 10)
            val said = heard()
            assertTrue(MadeUpPage.FIRST.run { listOf(title, line) }.all { string(it) in said }, "$said")
            assertTrue(NEXT in texts() && NEXT !in said, "$said")
        }

    private companion object {
        const val NEXT = "A made-up button"
        const val OVER = "A made-up end"
    }
}
