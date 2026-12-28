package app.fortyseah.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.dp
import app.fortyseah.design.parts.GoToDate
import app.fortyseah.design.parts.PullDown
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.go_to_date
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Sizes
import app.fortyseah.screenkit.FRAME_NANOS
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.SemanticsAction
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.nodesThatCan
import app.fortyseah.screenkit.perform
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.whileComposed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** A pull-down shows itself once, says whether it is open, and closes without closing what was opened from it. */
@OptIn(ExperimentalCoroutinesApi::class)
class PullDownTest : ScreenshotTests() {
    private val day = LocalDate(2026, 12, 11)
    private val calendar by lazy { string(Res.string.go_to_date) }
    private var hints = 0

    /** A pull-down with the date picker in its strip, which shows itself first if [hinted]. */
    @Composable
    private fun Page(hinted: Boolean = false) =
        PullDown(
            OPTIONS,
            strip = { GoToDate({ day }, { day..day }, { day..day }) {} },
            onHinted = if (hinted) ({ hints++ }) else null,
        ) { handle, _ -> handle() }

    private fun ImageComposeScene.stripShows() = placedNodes().any { calendar in descriptionsOf(it) }

    private fun ImageComposeScene.pickerShows() = string(Res.string.cancel) in texts()

    /** The handle, when a screen reader can do [action] to it. */
    private fun ImageComposeScene.handleThatCan(action: SemanticsAction) =
        nodesThatCan(action).single { OPTIONS in descriptionsOf(it) }

    /** Plays the first showing: [open] runs, given the time, while the strip shows itself, then it closes again. */
    private fun showingItself(
        stillPhone: Boolean = false,
        open: ImageComposeScene.(time: Long) -> Long = { it },
        then: (ImageComposeScene) -> Unit = {},
    ) {
        val waits: TestDispatcher = UnconfinedTestDispatcher()
        val page = @Composable {
            CompositionLocalProvider(LocalReduceMotion provides stillPhone) { Page(hinted = true) }
        }
        whileComposed(waits = waits, frames = SETTLING_FRAMES, content = page) { scene ->
            assertFalse(scene.stripShows(), "closed to begin with")
            waits.advance(1.seconds)
            val shown = scene.settle(SETTLING_FRAMES * FRAME_NANOS)
            assertTrue(scene.stripShows(), "it shows itself")
            assertEquals(0, hints)
            val after = scene.open(shown)
            waits.advance(2.seconds)
            scene.settle(after)
            assertFalse(scene.stripShows(), "it closes by itself")
            assertEquals(1, hints)
            then(scene)
        }
    }

    @Test
    fun itShowsItselfOnce() = showingItself()

    @Test
    fun itShowsItselfOnAPhoneWithoutAnimationsToo() = showingItself(stillPhone = true)

    @Test
    fun theDatePickerOpenedWhileItShowsItselfStaysOpen() =
        showingItself(open = { tapOn(nodeNamed(calendar), it) }) { assertTrue(it.pickerShows()) }

    @Test
    fun theDatePickerAScreenReaderOpenedStaysOpenToo() =
        showingItself(open = { time ->
            nodeNamed(calendar).perform(SemanticsActions.OnClick)
            time
        }) { assertTrue(it.pickerShows()) }

    @Test
    fun aScreenReaderHearsWhetherItIsOpenAndOpensAndClosesIt() =
        whileComposed(content = { Page() }) { scene ->
            scene.handleThatCan(SemanticsActions.Expand).perform(SemanticsActions.Expand)
            val opened = scene.settle(0)
            assertTrue(scene.stripShows())
            scene.handleThatCan(SemanticsActions.Collapse).perform(SemanticsActions.Collapse)
            scene.settle(opened)
            assertFalse(scene.stripShows())
            assertEquals(1, scene.nodesThatCan(SemanticsActions.Expand).size)
        }

    /** In the muted ink, which `ContrastTest` holds to 4.5:1 on the page and on a card. */
    @Test
    fun theHandleStandsOut() =
        lightAndDark("pull-down-handle", height = 100, read = { palette, picture ->
            assertEquals(
                palette.textMuted,
                picture.at(TestWindow.PHONE.width.dp / 2, Sizes.HandleArea / 2) and 0xFFFFFF,
            )
        }) { Page() }

    private companion object {
        const val OPTIONS = "Options"
    }
}
