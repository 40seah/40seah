package app.fortyseah.design

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.design.parts.GoToDate
import app.fortyseah.design.parts.PullDown
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.go_to_date
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Sizes
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.SemanticsAction
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.heard
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.nodesThatCan
import app.fortyseah.screenkit.perform
import app.fortyseah.screenkit.playUntil
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapAt
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.touch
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

/** A pull-down shows itself once unless she opens it first, says whether it is open, and closes only itself. */
@OptIn(ExperimentalCoroutinesApi::class)
class PullDownTest : ScreenshotTests() {
    private val day = LocalDate(2026, 12, 11)
    private val calendar by lazy { string(Res.string.go_to_date) }
    private var hints = 0

    /** A pull-down with the date picker in its strip; if [hinted], it shows itself until that is recorded, as in an app. */
    @Composable
    private fun Page(hinted: Boolean = false) {
        var due by remember { mutableStateOf(hinted) }
        val onHinted = {
            hints++
            due = false
        }
        PullDown(
            OPTIONS,
            strip = { GoToDate({ day }, { day..day }, { day..day }) {} },
            onHinted = onHinted.takeIf { due },
        ) { handle, _ -> handle() }
    }

    private fun ImageComposeScene.pickerShows() = string(Res.string.cancel) in texts()

    private fun ImageComposeScene.tapHandle(time: Long) = tapOn(nodeNamed(OPTIONS), time)

    private fun ImageComposeScene.heardToTap(node: String) = nodeNamed(node).perform(SemanticsActions.OnClick)

    /** A pull-down that shows itself: [then] gets it closed, with the clock of its waits and the scene's time. */
    private fun hinted(
        stillPhone: Boolean = false,
        then: ImageComposeScene.(waits: TestDispatcher, time: Long) -> Unit,
    ) {
        val waits = UnconfinedTestDispatcher()
        val page = @Composable {
            CompositionLocalProvider(LocalReduceMotion provides stillPhone) { Page(hinted = true) }
        }
        whileComposed(waits = waits, content = page) { scene ->
            assertFalse(calendar in scene.heard(), "closed to begin with")
            scene.then(waits, scene.settle(0))
        }
    }

    /** Plays the first showing: [during] runs, given the time, while the strip is open, which then [stays] or not. */
    private fun showingItself(
        stillPhone: Boolean = false,
        stays: Boolean = false,
        during: ImageComposeScene.(time: Long) -> Long = { it },
        then: ImageComposeScene.() -> Unit = {},
    ) = hinted(stillPhone) { waits, time ->
        waits.advance(1.seconds)
        val shown = settle(time)
        assertTrue(calendar in heard(), "it shows itself")
        assertEquals(0, hints)
        val after = settle(during(shown))
        waits.advance(2.seconds)
        settle(after)
        assertEquals(stays, calendar in heard(), "it stays open")
        assertEquals(1, hints)
        then()
    }

    @Test
    fun itShowsItselfOnce() = showingItself()

    @Test
    fun itShowsItselfOnAPhoneWithoutAnimationsToo() = showingItself(stillPhone = true)

    @Test
    fun touchedWhileItShowsItselfItStaysOpen() =
        showingItself(stays = true, during = { tapAt(DpOffset(180.dp, 400.dp), it) })

    @Test
    fun theDatePickerOpenedWhileItShowsItselfStaysOpen() =
        showingItself(stays = true, during = { tapOn(nodeNamed(calendar), it) }) { assertTrue(pickerShows()) }

    @Test
    fun theDatePickerAScreenReaderOpenedStaysOpenAsTheStripCloses() =
        showingItself(during = { time ->
            heardToTap(calendar)
            time
        }) { assertTrue(pickerShows()) }

    @Test
    fun openedBeforeItShowsItselfItStaysOpenAndCountsAsShown() {
        val ways =
            listOf<ImageComposeScene.(Long) -> Long>(
                { tapHandle(it) },
                { time ->
                    heardToTap(OPTIONS)
                    time
                },
                { touch(Offset(180f, 100f), Offset(0f, 10f), frames = 10, it) },
            )
        ways.forEachIndexed { way, open ->
            hints = 0
            hinted { waits, time ->
                val opened = settle(open(time))
                waits.advance(3.seconds)
                settle(opened)
                val strip = nodeNamed(calendar).boundsInRoot
                assertTrue(strip.top > 0f && strip.bottom < Sizes.QuickStrip.value, "it stays wide open, way $way")
                assertEquals(1, hints, "way $way")
            }
        }
    }

    @Test
    fun closedByAScreenReaderWhileItShowsItselfItClosesAndCountsAsShown() =
        showingItself(during = { time ->
            heardToTap(OPTIONS)
            settle(time).also { assertFalse(calendar in heard(), "it closes at once") }
        })

    @Test
    fun touchedBeforeItShowsItselfItWaitsUntilSheOpensIt() =
        hinted { waits, time ->
            val touched = settle(tapAt(DpOffset(180.dp, 400.dp), time))
            waits.advance(3.seconds)
            val waited = settle(touched)
            assertFalse(calendar in heard())
            assertEquals(0, hints)
            settle(tapHandle(waited))
            assertEquals(1, hints)
        }

    /** The handle says, and turns, the side the strip is nearer to; a finger catches it there. */
    @Test
    fun itsHandlePressedAsItMovesTurnsTheSideItIsNearerTo() =
        whileComposed(content = { Page() }) { scene ->
            val hears = { action: SemanticsAction -> scene.nodesThatCan(action).isNotEmpty() }
            scene.heardToTap(OPTIONS)
            var time = scene.settle(0, frames = 1)
            assertTrue(hears(SemanticsActions.Expand), "setting out")
            scene.heardToTap(OPTIONS)
            time = scene.settle(time)
            assertTrue(calendar in scene.heard(), "it opens on")
            scene.heardToTap(OPTIONS)
            time = scene.playUntil(time) { hears(SemanticsActions.Expand) }
            scene.heardToTap(OPTIONS)
            time = scene.playUntil(time) { hears(SemanticsActions.Collapse) }
            scene.settle(scene.tapHandle(time))
            assertTrue(calendar in scene.heard(), "caught past halfway, it opens")
        }

    @Test
    fun aScreenReaderHearsWhetherItIsOpenAndOpensAndClosesIt() =
        whileComposed(content = { Page() }) { scene ->
            scene.nodeNamed(OPTIONS).perform(SemanticsActions.Expand)
            val opened = scene.settle(0)
            assertTrue(calendar in scene.heard())
            scene.nodeNamed(OPTIONS).perform(SemanticsActions.Collapse)
            scene.settle(opened)
            assertFalse(calendar in scene.heard())
            assertEquals(1, scene.nodesThatCan(SemanticsActions.Expand).size)
        }

    /** With a keyboard on an icon of the strip, which then closes. */
    @OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
    @Test
    fun aKeyDoesNotPressAnIconOfTheClosedStrip() =
        whileComposed(content = { Page() }) { scene ->
            val opened = scene.settle(scene.tapHandle(0))
            scene.nodeNamed(calendar).perform(SemanticsActions.RequestFocus)
            val focused = scene.settle(opened)
            assertTrue(scene.nodeNamed(calendar).config[SemanticsProperties.Focused])
            scene.nodeNamed(OPTIONS).perform(SemanticsActions.Collapse)
            val closed = scene.settle(focused)
            listOf(KeyEventType.KeyDown, KeyEventType.KeyUp).forEach { scene.sendKeyEvent(KeyEvent(Key.Enter, it)) }
            scene.settle(closed)
            assertFalse(scene.pickerShows())
        }

    /** In the muted ink, which `ContrastTest` holds to 4.5:1 on the page and on a card. */
    @Test
    fun theHandleStandsOut() =
        lightAndDark("pull-down-handle", height = 100, read = { palette, picture ->
            assertEquals(
                palette.textMuted,
                picture.at(TestWindow.PHONE.width.dp / 2, Sizes.HandleArea / 2) and 0xFFFFFF,
            )
        }) { Surface { Page() } }

    private companion object {
        const val OPTIONS = "Options"
    }
}
