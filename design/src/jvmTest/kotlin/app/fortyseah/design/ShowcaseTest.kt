package app.fortyseah.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.fortyseah.design.parts.BANNER
import app.fortyseah.design.parts.Banner
import app.fortyseah.design.parts.BannerPage
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.Explained
import app.fortyseah.design.parts.FoldingRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.PullDown
import app.fortyseah.design.parts.Showcase
import app.fortyseah.design.parts.ShowcaseState
import app.fortyseah.design.parts.StepPager
import app.fortyseah.design.parts.press
import app.fortyseah.design.parts.rememberShowcase
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Sizes
import app.fortyseah.screenkit.FRAME_NANOS
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.heard
import app.fortyseah.screenkit.playUntil
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.swipeToNextPage
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.touch
import app.fortyseah.screenkit.usePixels
import app.fortyseah.screenkit.whileComposed
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** A picture that plays the app's own pieces: its finger, its waits, and that nothing in it can be touched or read. */
class ShowcaseTest : ScreenshotTests() {
    private lateinit var state: ShowcaseState

    /** [content] in a showcase [play] acts in, with a margin round it. */
    @Composable
    private fun Picture(
        play: suspend ShowcaseState.() -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        state = rememberShowcase()
        LaunchedEffect(Unit) { state.play() }
        Box(Modifier.padding(MARGIN.dp)) { Showcase(state, content = content) }
    }

    /** Two pieces of one name, far apart, each telling [onTap] which it is. */
    @Composable
    private fun TwoOfAName(onTap: (Int) -> Unit) =
        Column(Modifier.fillMaxSize(), Arrangement.SpaceBetween) {
            repeat(2) { Text("Piece $it", Modifier.press({ onTap(it) }, label = "Open")) }
        }

    /** Where the [nth] piece called [name] is drawn in the frame. */
    private fun placeOf(
        name: String,
        nth: Int,
    ): Rect =
        state.run {
            val on = assertNotNull(screen)
            val place = assertNotNull(named(name).getOrNull(nth)?.placeIn(on), "$name, $nth")
            Rect(corner + place.topLeft * scale, place.size * scale)
        }

    @Test
    fun theFingerTapsTheSecondOfTwoPiecesOfOneName() =
        listOf(false, true).forEach { rtl ->
            val tapped = mutableListOf<Int>()
            var finger = Offset.Zero
            val picture =
                @Composable {
                    Picture({ tap("Open", nth = 1) }) {
                        TwoOfAName {
                            tapped += it
                            finger = state.finger
                        }
                    }
                }
            whileComposed(rtl = rtl, content = picture) { scene ->
                scene.playUntil { tapped.isNotEmpty() }
                assertEquals(listOf(1), tapped)
                val place = placeOf("Open", 1)
                assertTrue(finger in place, "$finger in $place, right to left $rtl")
            }
        }

    @Test
    fun theFingerTapsAnUnderlinedWordWhichOpensInPlace() {
        var opened = 0
        val picture =
            @Composable {
                Picture({ tap("dusk") }) { Explained(duskGlossary, { opened++ }) { Note("Wait for [dusk](dusk)") } }
            }
        whileComposed(content = picture) { scene ->
            val time = scene.playUntil { opened == 1 }
            assertEquals(1, scene.semanticsOwners.size, "no window opened over the app")
            scene.settle(time)
        }
    }

    @Test
    fun aSheetStaysInsideThePicture() {
        var open by mutableStateOf(false)
        val picture =
            @Composable { Picture { if (open) BottomSheet({}) { Text("Sheet", Modifier.press({}, label = "In it")) } } }
        whileComposed(content = picture) { scene ->
            val before = scene.render(0L).usePixels(::aroundThePicture)
            open = true
            val time = scene.settle(FRAME_NANOS)
            assertEquals(before, scene.render(time).usePixels(::aroundThePicture))
            val place = placeOf("In it", 0)
            assertTrue(place.bottom <= TestWindow.PHONE.height - 2 * MARGIN, "it rose to $place")
        }
    }

    /** As the user can: a piece of the page under a sheet is out of reach until the sheet is gone. */
    @Test
    fun theFingerTapsWhatIsOnTheSheetThatIsUpAndThePageOnceItIsGone() =
        listOf(false, true).forEach { still ->
            val tapped = mutableListOf<String>()
            val picture =
                @Composable {
                    var open by remember { mutableStateOf(false) }
                    val play: suspend ShowcaseState.() -> Unit = {
                        tap("Rise")
                        tap("Open")
                        tap("Open")
                    }
                    CompositionLocalProvider(LocalReduceMotion provides still) {
                        Picture(play) {
                            Column {
                                Text("On the page", Modifier.press({ tapped += "the page" }, label = "Open"))
                                Text("Rise", Modifier.press({ open = true }, label = "Rise"))
                            }
                            val lower = {
                                tapped += "the sheet"
                                open = false
                            }
                            if (open) BottomSheet({}) { Text("On the sheet", Modifier.press(lower, label = "Open")) }
                        }
                    }
                }
            whileComposed(content = picture) { scene ->
                val _ = scene.playUntil { tapped.size == 2 }
                assertEquals(listOf("the sheet", "the page"), tapped, "still: $still")
            }
        }

    /** The pixels left and right of the picture and under it. */
    private fun aroundThePicture(bitmap: Bitmap): Set<Int> =
        buildSet {
            for (y in 0 until bitmap.height step 4) {
                add(bitmap.getColor(MARGIN / 2, y))
                add(bitmap.getColor(bitmap.width - MARGIN / 2, y))
            }
            for (x in 0 until bitmap.width step 4) add(bitmap.getColor(x, bitmap.height - MARGIN / 2))
        }

    /** How far the finger went, from where it was put down on [picture] to where it was lifted, until [done]. */
    private fun dragged(
        rtl: Boolean,
        done: (ImageComposeScene) -> Boolean,
        picture: @Composable () -> Unit,
    ): Offset =
        whileComposed(rtl = rtl, content = picture) { scene ->
            val places = mutableListOf<Offset>()
            val time = scene.playUntil(each = { if (state.fingerDown == 1f) places += state.finger }) { done(scene) }
            scene.settle(time)
            assertTrue(done(scene))
            places.last() - places.first()
        }

    @Test
    fun theFingerSwipesABannerToItsNextCardTheWayItMoves() =
        listOf(false, true).forEach { rtl ->
            var ended = false
            val pages = listOf("Dawn", "Dusk").map { BannerPage(it, it, isNew = false, onTap = null) }
            val shown = mutableListOf<String>()
            val way =
                dragged(rtl, { ended && shown.last() == "Dusk" }) {
                    Picture({
                        swipe(BANNER)
                        ended = true
                    }) {
                        val white = listOf(Color.White, Color.White)
                        val pager = rememberPagerState { pages.size }
                        Banner(pages, pager, 0, null, white, Color.Black, { shown += it }) { at, _ ->
                            Text(pages[at].name)
                        }
                    }
                }
            assertEquals(0f, way.y)
            assertTrue(if (rtl) way.x > 0f else way.x < 0f, "$way, right to left $rtl")
        }

    @Test
    fun theFingerPullsAPageDownByAsMuchAsItComes() {
        var ended = false
        var down = 0
        val way =
            dragged(rtl = false, { ended }) {
                Picture({
                    pull("Options")
                    ended = true
                }) {
                    PullDown("Options", {}) { handle, pulled ->
                        handle()
                        down = pulled()
                    }
                }
            }
        assertEquals(Sizes.QuickStrip.value, down.toFloat())
        assertEquals(0f, way.x)
        assertEquals(down * state.scale, way.y, absoluteTolerance = 1f)
    }

    @Test
    fun aTouchOnThePictureDoesNothing() {
        var tapped = 0
        val picture =
            @Composable { Picture { Box(Modifier.fillMaxSize().press({ tapped++ }, label = "All")) } }
        whileComposed(content = picture) { scene ->
            scene.settle(scene.touch(TestWindow.PHONE.middle, Offset.Zero, 0, FRAME_NANOS))
        }
        assertEquals(0, tapped)
    }

    @Test
    fun aSwipeOverThePictureTurnsThePage() {
        var page = 0
        val steps =
            @Composable {
                val pager = rememberPagerState { 2 }
                page = pager.currentPage
                StepPager(pager, null, null, {}) { Picture { Text("Page $it") } }
            }
        whileComposed(content = steps) { scene ->
            scene.swipeToNextPage(FRAME_NANOS)
            assertEquals(1, page)
        }
    }

    @Test
    fun aScreenReaderHearsNothingOfThePicture() {
        val picture = @Composable { Picture { Text("Unheard", Modifier.press({}, label = "Open")) } }
        whileComposed(content = picture) { assertEquals(emptyList(), it.heard()) }
    }

    @Test
    fun theFingerTapsAFoldingRowOnItsLabel() {
        val picture =
            @Composable {
                Picture({ tap("Why") }) { FoldingRow("Night", "6 PM to 6 AM", "Why", "Dusk comes first") }
            }
        whileComposed(content = picture) { scene ->
            val time = scene.playUntil { "Dusk comes first" in scene.texts() }
            assertTrue(
                placeOf("Why", 0).left > TestWindow.PHONE.width / 2f,
                "at the end of the row",
            )
            scene.settle(time)
        }
    }

    @Test
    fun pausedWhileItMovesCloserItGoesNoFurther() {
        var further = false
        val picture =
            @Composable {
                Picture({
                    closeOn("Open")
                    further = true
                }) { TwoOfAName {} }
            }
        whileComposed(content = picture) { scene ->
            var time = scene.settle(0L, frames = 6)
            state.playing = false
            time = scene.settle(time)
            assertFalse(further)
            state.playing = true
            scene.settle(time)
            assertTrue(further)
        }
    }

    @Test
    fun pausedWhileThePieceStillComesNothingNewBegins() {
        val plays = listOf<suspend ShowcaseState.() -> Unit>({ closeOn("Open") }, { tap("Open") })
        plays.forEach { play ->
            var ended = false
            val picture =
                @Composable {
                    val down = remember { Animatable(0f) }
                    LaunchedEffect(
                        Unit,
                    ) { down.animateTo(TestWindow.SPLIT.height / 2f, tween(1000, easing = LinearEasing)) }
                    Picture({
                        rest(50.milliseconds)
                        play()
                        ended = true
                    }) { Text("Piece", Modifier.offset(y = down.value.dp).press({}, label = "Open")) }
                }
            whileComposed(height = TestWindow.SPLIT.height, content = picture) { scene ->
                var time = scene.settle(0L, frames = 10)
                state.playing = false
                val far = state.scale
                assertTrue(far < 1f, "the whole screen is in the picture")
                time = scene.settle(time)
                assertEquals(far, state.scale)
                assertFalse(state.fingerShows)
                state.playing = true
                scene.playUntil(time) { ended }
            }
        }
    }

    @Test
    fun pausedAtAnyFrameOnlyTheMovementUnderWayEnds() {
        val steps = 6
        var done = 0
        val picture =
            @Composable {
                Picture({
                    rest(100.milliseconds)
                    done++
                    tap("Open")
                    done++
                    closeOn("Open")
                    done++
                    rest(100.milliseconds)
                    done++
                    wide()
                    done++
                }) { TwoOfAName { done++ } }
            }
        generateSequence(1) { it + 1 }.takeWhile { done < steps }.forEach { frames ->
            done = 0
            whileComposed(height = TestWindow.SPLIT.height, content = picture) { scene ->
                fun seen() = state.run { listOf(fingerSeen, finger, fingerDown, scale) }
                val time = scene.settle(0L, frames)
                state.playing = false
                val (before, doneBefore) = seen() to done
                scene.settle(time)
                val changed = seen().zip(before).count { (now, then) -> now != then }
                assertTrue(changed <= 1, "paused at frame $frames, $before became ${seen()}")
                assertEquals(doneBefore, done, "paused at frame $frames, the next step began")
            }
        }
    }

    @Test
    fun pausedAsTheFingerTapsThePictureStaysClose() {
        var wide = false
        val picture =
            @Composable {
                Picture({
                    closeOn("Open")
                    tap("Open")
                    wide()
                    wide = true
                }) { TwoOfAName { state.playing = false } }
            }
        whileComposed(height = TestWindow.SPLIT.height, content = picture) { scene ->
            val time = scene.settle(scene.playUntil { !state.playing })
            assertEquals(1f, state.scale)
            state.playing = true
            scene.playUntil(time) { wide }
            assertTrue(state.scale < 1f)
        }
    }

    @Test
    fun whilePausedNothingMovesAndPlayingAgainItGoesOn() {
        val tapped = mutableListOf<Int>()
        val picture =
            @Composable {
                Picture({
                    rest(1.seconds)
                    tap("Open")
                }) { TwoOfAName { tapped += it } }
            }
        whileComposed(content = picture) { scene ->
            var time = scene.settle(0L, HALF_A_SECOND)
            state.playing = false
            time = scene.settle(time)
            assertFalse(scene.hasInvalidations(), "a paused picture draws no frames")
            assertEquals(emptyList(), tapped)
            state.playing = true
            val again = scene.playUntil(time) { tapped.isNotEmpty() }
            assertEquals(listOf(0), tapped)
            assertTrue(again - time > HALF_A_SECOND * FRAME_NANOS, "what was left of its wait")
        }
    }

    @Test
    fun lookingForAPieceThatNeverComesDrawsNoFrames() {
        whileComposed(content = { Picture({ tap("Nowhere") }) { TwoOfAName {} } }) { scene ->
            scene.settle(0L)
            assertFalse(scene.hasInvalidations())
        }
    }

    @Test
    fun withLessMotionItIsAtItsEndAtOnce() {
        val tapped = mutableListOf<Int>()
        val picture =
            @Composable {
                CompositionLocalProvider(LocalReduceMotion provides true) {
                    Picture({
                        rest(Duration.INFINITE)
                        tap("Open", nth = 1)
                        closeOn("Open", nth = 1)
                    }) { TwoOfAName { tapped += it } }
                }
            }
        whileComposed(content = picture) { scene ->
            scene.settle(0L, frames = 10)
            assertEquals(listOf(1), tapped)
            assertEquals(1f, state.scale)
            assertFalse(state.fingerShows)
        }
    }

    @Test
    fun closeItIsAtItsOwnSizeWithThePieceInView() {
        val picture =
            @Composable {
                Picture({
                    rest(1.seconds)
                    closeOn("Open", nth = 1)
                }) { TwoOfAName {} }
            }
        val high = TestWindow.SPLIT.height
        whileComposed(height = high, content = picture) { scene ->
            val inside = 0f..(high - 2f * MARGIN)
            val shows = { placeOf("Open", 1).run { top in inside && bottom in inside } }
            val time = scene.settle(0L, HALF_A_SECOND)
            assertTrue(state.scale < 1f && shows(), "wide, the whole screen is in the picture")
            scene.settle(time)
            assertEquals(1f, state.scale)
            assertTrue(shows(), "close")
        }
    }

    @Test
    fun thePictureInBothThemesAndDirections() =
        listOf(false, true).forEach { rtl ->
            lightAndDark("showcase-${if (rtl) "rtl" else "ltr"}", rtl, frames = HALF_A_SECOND) {
                Picture({ tap("dusk") }) { Explained(duskGlossary, {}) { Note("Wait for [dusk](dusk)") } }
            }
        }

    private companion object {
        /** Round the picture, in dp, one pixel each as [whileComposed] draws. */
        const val MARGIN = 40

        const val HALF_A_SECOND = 30
    }
}
