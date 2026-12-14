package app.fortyseah.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import app.fortyseah.data.LocalStore
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answer_ok_continue
import app.fortyseah.ui.res.bedikah_week
import app.fortyseah.ui.res.shailah_kind_bedikah
import app.fortyseah.ui.res.shailos_open
import app.fortyseah.ui.res.slot_morning
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.tab_calendar
import app.fortyseah.ui.res.tab_zmanim
import app.fortyseah.ui.text.shortDateText
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.PaintMode
import java.io.File
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The website's showcase clips: the real app driven by taps and swipes on the test clock, saved frame by frame to
 * build/clips/<clip>/. Only `./gradlew :ui:recordClips` runs them; the website's tools/clips.sh makes the videos.
 */
@OptIn(ExperimentalTestApi::class)
class ShowcaseClips : ScreenshotTests() {
    @Test
    fun entrySavesItself() =
        clip("entry", afterTheCycle, { add(sampleCycle()) }) { model ->
            model.setAutoSaveSeconds(5)
            hold(1.0)
            tap(recordButton(EntryType.SIGHTING))
            hold(7.5)
        }

    @Test
    fun hefsekStartsTheSevenDays() =
        clip("next-step", Instant.parse("2026-12-03T19:00:00Z"), { add(sampleSighting()) }) {
            hold(1.0)
            tap(recordButton(EntryType.HEFSEK))
            hold(1.2)
            tap(hasText(text(Res.string.submit), substring = true))
            hold(3.0)
        }

    @Test
    fun bedikosOneTapEach() =
        clip("bedikos", duringTheSevenDays, { add(sampleSeparation()) }) {
            hold(1.0)
            tap(hasText(text(Res.string.slot_morning)))
            hold(1.5)
            tap(hasText(text(Res.string.bedikah_week)))
            hold(2.5)
        }

    @Test
    fun calendar() =
        clip("calendar", afterTheCycle, { add(sampleCycle()) }) {
            hold(0.6)
            tap(hasText(text(Res.string.tab_calendar)))
            hold(1.2)
            tap(hasContentDescription(composed { it(shortDateText(LocalDate(2026, 12, 4))) }))
            hold(1.5)
            repeat(2) {
                swipe(Offset(0.8f, 0.8f), Offset(-0.5f, 0f))
                hold(1.0)
            }
            swipe(Offset(0.5f, 0.6f), Offset(0f, -0.35f))
            hold(2.0)
        }

    @Test
    fun shailosNeverLost() =
        clip("shailos", duringTheSevenDays, { addSampleShailos() }) { model ->
            model.setAutoSaveSeconds(3)
            hold(1.0)
            tap(hasText(composed { it(pluralStringResource(Res.plurals.shailos_open, 2, 2)) }))
            hold(1.0)
            tap(hasText(text(Res.string.shailah_kind_bedikah), substring = true))
            hold(1.0)
            tap(hasText(text(Res.string.answer_ok_continue)))
            hold(4.5)
        }

    @Test
    fun zmanim() =
        clip("zmanim", afterTheCycle, { add(sampleCycle()) }) {
            hold(0.6)
            tap(hasText(text(Res.string.tab_zmanim)))
            hold(1.5)
            repeat(2) {
                swipe(Offset(0.85f, 0.5f), Offset(-0.6f, 0f))
                hold(1.2)
            }
        }

    private fun clip(
        name: String,
        now: Instant,
        fill: LocalStore.() -> Unit,
        script: Recording.(AppModel) -> Unit,
    ) {
        val dir = File(System.getProperty(CLIPS) ?: error("Run ./gradlew :ui:recordClips"), name)
        dir.deleteRecursively()
        dir.mkdirs()
        val clock = TestClock(now)
        val model = modelInBrooklyn(freshStore(clock).apply(fill), clock)
        // A phone in use: the pull-down strips have shown their one-time hint already.
        listOf(Flag.CALENDAR_STRIP_HINTED, Flag.ZMANIM_STRIP_HINTED).forEach { model.setFlag(it, true) }
        runDesktopComposeUiTest(PIXELS_WIDE, PIXELS_HIGH, testTimeout = 10.minutes) {
            mainClock.autoAdvance = false
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(SCALE.toFloat())) { App(model, dark = false) }
            }
            Recording(this, dir).script(model)
        }
    }

    /**
     * Frames of one clip, with a dot where the finger touches. Taps and swipes are sent a frame at a time, since
     * ui-test's own click() and swipe() run the whole gesture between two frames.
     */
    private class Recording(
        val test: DesktopComposeUiTest,
        private val dir: File,
    ) {
        private var frame = 0
        private var finger: Offset? = null

        fun hold(seconds: Double) = repeat((seconds * FPS).roundToInt()) { next() }

        /** Presses the first match on screen and lets go; the pages beside a pager's current one match too. */
        fun tap(matcher: SemanticsMatcher) {
            val matches = test.onAllNodes(matcher)
            val node = (0 until matches.fetchSemanticsNodes().size).map { matches[it] }.first { it.isDisplayed() }
            val at = node.fetchSemanticsNode().boundsInWindow.center
            finger = at
            onTop { down(at) }
            hold(PRESS_SECONDS)
            onTop { up() }
            finger = null
        }

        /** Drags on the top layer from [from] by [by], both in fractions of the screen. */
        fun swipe(
            from: Offset,
            by: Offset,
        ) {
            val start = Offset(from.x * PIXELS_WIDE, from.y * PIXELS_HIGH)
            val distance = Offset(by.x * PIXELS_WIDE, by.y * PIXELS_HIGH)
            onTop { down(start) }
            val steps = (SWIPE_SECONDS * FPS).roundToInt()
            for (i in 1..steps) {
                val at = start + distance * (i / steps.toFloat())
                finger = at
                onTop { moveTo(at) }
                next()
            }
            onTop { up() }
            finger = null
        }

        /** The top layer is the day card when one is open over the tabs; it covers the whole screen. */
        private fun onTop(gesture: TouchInjectionScope.() -> Unit) {
            test.onAllNodes(isRoot()).onLast().performTouchInput(gesture)
        }

        private fun next() {
            // Whole milliseconds of FPS frames a second, without the clock's rounding up to its own 16 ms frames.
            val due = ((frame + 1) * 1000.0 / FPS).roundToLong()
            test.mainClock.advanceTimeBy(due - test.mainClock.currentTime, ignoreFrameDuration = true)
            val shot = test.captureToImage().asSkiaBitmap()
            finger?.let {
                val canvas = Canvas(shot)
                canvas.drawCircle(it.x, it.y, FINGER_RADIUS, fingerFill)
                canvas.drawCircle(it.x, it.y, FINGER_RADIUS, fingerEdge)
            }
            Image.makeFromBitmap(shot).savePng(File(dir, "%04d.png".format(frame++)))
        }
    }

    private companion object {
        const val CLIPS = "fortyseah.clips"

        /** tools/clips.sh in the website encodes at the same rate. */
        const val FPS = 30
        const val PIXELS_WIDE = PHONE_WIDTH * SCALE
        const val PIXELS_HIGH = PHONE_HEIGHT * SCALE
        const val PRESS_SECONDS = 0.25
        const val SWIPE_SECONDS = 0.35
        const val FINGER_RADIUS = 52f

        val fingerFill = Paint().apply { color = 0x40000000 }
        val fingerEdge =
            Paint().apply {
                color = 0xB3FFFFFF.toInt()
                mode = PaintMode.STROKE
                strokeWidth = 4f
            }

        fun text(res: StringResource): String = composed { it(stringResource(res)) }
    }
}
