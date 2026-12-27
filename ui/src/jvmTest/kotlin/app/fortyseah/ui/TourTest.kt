package app.fortyseah.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.fortyseah.calendar.ui.res.calendar_no_room
import app.fortyseah.data.RecordsFile
import app.fortyseah.design.parts.SHOWCASE
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.res.skip
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Sizes
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.screenkit.FONT_SCALES
import app.fortyseah.screenkit.FRAME_NANOS
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.doubleTapOn
import app.fortyseah.screenkit.heard
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.playUntil
import app.fortyseah.screenkit.pressBack
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tagged
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.testing.add
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleCycle
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.reason_onah_beinonis
import app.fortyseah.ui.res.setup_continue
import app.fortyseah.ui.res.setup_done
import app.fortyseah.ui.res.status_permitted
import app.fortyseah.ui.res.status_seven_days_begin
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.term_onah_beinonis
import app.fortyseah.ui.res.tour_again
import app.fortyseah.ui.res.tour_pause
import app.fortyseah.ui.res.tour_play
import app.fortyseah.ui.tour.Tour
import app.fortyseah.ui.tour.TourCalendar
import app.fortyseah.ui.tour.TourPage
import app.fortyseah.ui.tour.TourPicture
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.jetbrains.compose.resources.StringResource
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.design.res.Res as DesignRes

/** The tour's four pages: what each plays, that it ends, and what takes her through them. */
class TourTest : ScreenshotTests() {
    private val rules = Presets.of(PresetId.CHASSIDISH)
    private val model = ReminderPhone(memoryDriver = tourDriver).let { AppModel(freshStore(), it) }

    /** One page's picture on its own, over a calendar the test can read. */
    private inner class Played(
        private val page: TourPage,
        private val lessMotion: Boolean = false,
    ) {
        val calendar = TourCalendar(tourDriver(), rules, slides = false).also(page.start)
        val model get() = calendar.model

        @Composable
        private fun Content() =
            CompositionLocalProvider(LocalReduceMotion provides lessMotion) {
                TourPicture(page, calendar, resting = true) {}
            }

        /** Draws it for [then]. Its entry counts down by [playUntil] alone, as its own ticks would take real time. */
        fun <T> drawn(
            width: Int = TestWindow.PHONE.width,
            height: Int = TestWindow.PHONE.height,
            density: Density = Density(1f),
            rtl: Boolean = false,
            then: (ImageComposeScene) -> T,
        ): T =
            whileComposed(width, height, density, rtl, waits = UnconfinedTestDispatcher(), content = {
                Content()
            }, then = then)
    }

    /** Whether the button on the picture is [key]'s. */
    private fun ImageComposeScene.offers(key: StringResource) = string(key) in heard()

    /** Draws until [done], an entry of [played]'s that counts down moved on with it. */
    private fun ImageComposeScene.playUntil(
        played: Played,
        from: Long = 0L,
        done: () -> Boolean,
    ): Long =
        playUntil(from, {
            val saving =
                played.model.entry.draft
                    ?.autoSave
            if (saving?.running == true) played.model.entry.tick(FRAME_NANOS.nanoseconds)
        }, done)

    /** What the end of [page] shows: the made-up calendar's own facts, and the words on the picture. */
    private fun assertAtItsEnd(
        page: TourPage,
        played: Played,
        texts: List<String>,
        name: String,
    ) {
        val model = played.model
        val today = assertNotNull(model.calendar.today(played.calendar.now)).view
        assertNull(model.entry.draft, name)
        when (page) {
            TourPage.TODAY -> {
                assertEquals(Tone.PERMITTED, today.tone, name)
                assertTrue(string(Res.string.status_permitted) in texts, "$name: $texts")
                assertTrue(today.lines.any { it is StatusLine.NextOnah }, name)
            }

            TourPage.RECORD -> {
                assertTrue(StatusLine.SevenDaysBegin in today.lines, name)
            }

            TourPage.CALENDAR -> {
                assertEquals(played.calendar.onahDay, model.pages.calendarDay, name)
                val reason = plainTerms(string(Res.string.reason_onah_beinonis))
                assertTrue(texts.any { reason.lowercase() in it.lowercase() }, "$name: $reason in $texts")
            }

            TourPage.WORDS -> {
                assertTrue(plainTerms(string(Res.string.term_onah_beinonis)) in texts, "$name: $texts")
            }
        }
    }

    @Test
    fun eachPagePlaysForSixToTenSecondsAndComesToRest() =
        inEveryLanguage { suffix, rtl ->
            TourPage.entries.forEach { page ->
                val name = "$page $suffix"
                val played = Played(page)
                played.drawn(rtl = rtl) { scene ->
                    val end = scene.playUntil(played) { scene.offers(Res.string.tour_again) }
                    assertTrue(end.nanoseconds in 6.seconds..10.seconds, "$name plays for ${end.nanoseconds}")
                    val rest = scene.settle(end)
                    assertAtItsEnd(page, played, scene.texts(), name)
                    assertFalse(scene.hasInvalidations(), "$name is still moving at $rest")
                }
            }
        }

    @Test
    fun withLessMotionEachPageOpensOnItsLastPicture() =
        TourPage.entries.forEach { page ->
            val played = Played(page, lessMotion = true)
            played.drawn { scene ->
                scene.settle(0L)
                assertAtItsEnd(page, played, scene.texts(), "$page")
                assertEquals(emptyList(), scene.heard(), "$page has no button to play it")
            }
        }

    @Test
    fun atTheLargestTextTheReasonIsInThePictureAtTheEnd() =
        listOf(false, true).forEach { lessMotion ->
            val played = Played(TourPage.CALENDAR, lessMotion)
            // About what the title leaves of a phone at that size.
            played.drawn(height = 330, density = Density(1f, 2f)) { scene ->
                val end = scene.playUntil(played) { lessMotion || scene.offers(Res.string.tour_again) }
                scene.settle(end)
                val reason = plainTerms(string(Res.string.reason_onah_beinonis))
                val first = scene.placedNodes().first { node -> textsOf(node).any { it.startsWith(reason, true) } }
                assertTrue(first.positionInRoot.y in 0f..250f, "$lessMotion: at ${first.positionInRoot}")
            }
        }

    @Test
    fun inTheLowestPictureTheCalendarPlaysToItsEnd() {
        val floor = Sizes.ShowcaseFloor.value.toInt()
        FONT_SCALES.forEach { fontScale ->
            val played = Played(TourPage.CALENDAR)
            played.drawn(floor, floor, Density(1f, fontScale)) { scene ->
                scene.playUntil(played) { scene.offers(Res.string.tour_again) }
                assertAtItsEnd(TourPage.CALENDAR, played, scene.texts(), "at $fontScale")
            }
        }
    }

    @Test
    fun theFingerTapsAWordThatShowsInTheLowestPictureAtTheLargestText() {
        val played = Played(TourPage.WORDS)
        val floor = Sizes.ShowcaseFloor.value.toInt()
        played.drawn(height = floor, density = Density(1f, 2f)) { scene ->
            val reason = plainTerms(string(Res.string.reason_onah_beinonis))
            var at = Float.NaN
            scene.playUntil(played) {
                val shown = scene.placedNodes().filter { node -> textsOf(node).any { it.startsWith("$reason:", true) } }
                shown.firstOrNull()?.let { at = it.positionInRoot.y }
                plainTerms(string(Res.string.term_onah_beinonis)) in scene.texts()
            }
            assertTrue(at in 0f..floor * 0.8f, "the word is tapped at $at")
        }
    }

    @Test
    fun pausedWhileTheEntryCountsDownItWaitsAndPlayingAgainSavesIt() {
        val played = Played(TourPage.RECORD)
        played.drawn { scene ->
            var time = scene.playUntil(played) { played.model.entry.draft != null }
            scene.nodeNamed(string(Res.string.tour_pause)).let { time = scene.settle(scene.tapOn(it, time)) }
            assertEquals(
                false,
                played.model.entry.draft
                    ?.autoSave
                    ?.running,
            )
            time = scene.settle(scene.tapOn(scene.nodeNamed(string(Res.string.tour_play)), time))
            assertNull(played.model.entry.draft)
            scene.playUntil(played, time) { scene.offers(Res.string.tour_again) }
            assertEquals(1, played.model.entriesOf(EntryType.HEFSEK))
        }
    }

    @Test
    fun anEntrySavedWhileItsPageStillSlidesInDoesNotStopThePicture() {
        val played = Played(TourPage.RECORD)
        played.drawn { scene ->
            val time = scene.playUntil(played) { played.model.entry.draft != null }
            played.model.entry.submit()
            scene.playUntil(played, time) { scene.offers(Res.string.tour_again) }
        }
    }

    @Test
    fun aDoubleTapOnTheOneButtonPressesItOnce() {
        whileComposed(content = { Tour(model, {}) }) { scene ->
            var time = scene.settle(scene.playUntil { scene.offers(Res.string.tour_again) })

            fun doubleTap(button: StringResource) {
                time = scene.settle(scene.doubleTapOn(scene.nodeNamed(string(button)), time))
            }
            doubleTap(Res.string.tour_again)
            assertTrue(scene.offers(Res.string.tour_pause), "it plays again")
            doubleTap(Res.string.tour_pause)
            assertTrue(scene.offers(Res.string.tour_play), "it is paused")
        }
    }

    @Test
    fun askingForLessMotionInTheMiddleShowsTheLastPicture() {
        var lessMotion by mutableStateOf(false)
        val changing =
            @Composable {
                CompositionLocalProvider(LocalReduceMotion provides lessMotion) { Tour(model, {}, TourPage.RECORD) }
            }
        whileComposed(content = changing) { scene ->
            val time = scene.settle(0L, frames = 10)
            val begins = plainTerms(string(Res.string.status_seven_days_begin))
            assertFalse(begins in scene.texts())
            lessMotion = true
            scene.settle(time)
            assertTrue(begins in scene.texts(), "${scene.texts()}")
            assertFalse(scene.offers(Res.string.tour_pause))
        }
    }

    private fun AppModel.entriesOf(type: EntryType) =
        calendar.day(calendar.today(now())!!.date, now())!!.entries.count { it.type == type }

    @Test
    fun aPageComesBackAfreshAndEachTimeOpensOneCalendar() {
        var opened = 0
        val counting =
            AppModel(
                freshStore(),
                ReminderPhone(
                    memoryDriver = {
                        opened++
                        tourDriver()
                    },
                ),
            )
        whileComposed(content = { Tour(counting, {}) }) { scene ->
            var time = scene.playUntil(0L) { scene.offers(Res.string.tour_again) }
            assertEquals(1, opened)
            time = scene.tapText(string(Res.string.setup_continue), time)
            assertEquals(2, opened)
            scene.pressBack(time)
            assertEquals(3, opened)
            assertTrue(scene.offers(Res.string.tour_pause), "it plays from its start again")
        }
    }

    @Test
    fun turningThePhoneKeepsThePictureAsItWas() {
        var onItsSide by mutableStateOf(false)
        val turned =
            @Composable {
                val (long, short) = TestWindow.PHONE.run { height.dp to width.dp }
                Box(if (onItsSide) Modifier.size(long, short) else Modifier.size(short, long)) { Tour(model, {}) }
            }
        val long = TestWindow.PHONE.height
        whileComposed(long, long, content = turned) { scene ->
            val time = scene.tapOn(scene.nodeNamed(string(Res.string.tour_pause)), scene.settle(0L)).let(scene::settle)
            assertTrue(scene.offers(Res.string.tour_play))
            onItsSide = true
            scene.settle(time)
            assertTrue(scene.offers(Res.string.tour_play), "still paused: ${scene.heard()}")
        }
    }

    /** The whole tour, telling whether it was left. */
    private fun <T> touring(act: ImageComposeScene.(left: () -> Boolean) -> T): T {
        var left = false
        return whileComposed(content = {
            Tour(model, onClose = { left = true })
        }) { it.act { left } }
    }

    @Test
    fun continueAndBackGoThroughThePagesAndOutOfThem() =
        touring { left ->
            var time = settle(0L)
            val titles = TourPage.entries.map { string(it.title) }

            fun shown() = titles.single { it in heard() }

            fun press(key: StringResource) {
                time = tapText(string(key), time)
            }
            titles.dropLast(1).forEach {
                assertEquals(it, shown())
                assertTrue(offers(DesignRes.string.skip))
                press(Res.string.setup_continue)
            }
            assertEquals(titles.last(), shown())
            assertFalse(offers(DesignRes.string.skip), "the last page has nothing left to skip")
            time = pressBack(time)
            assertEquals(titles[2], shown())
            press(Res.string.setup_continue)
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
    fun theTourTouchesNothingOfHers() {
        val store = freshStore().also { it.add(sampleCycle()) }
        val hers = AppModel(store, ReminderPhone(memoryDriver = tourDriver)).pastFirstRun()

        fun kept() = RecordsFile.write(store) to store.settings.all()
        val before = kept()
        val revision = hers.revision
        val folder = createTempDirectory()
        DebugLog.start(folder.toString())
        DebugLog.turn(true)
        try {
            whileComposed(waits = UnconfinedTestDispatcher(), content = { Tour(hers, {}) }) { scene ->
                var time = 0L
                TourPage.entries.forEach { page ->
                    if (page == TourPage.RECORD) {
                        // Paused and played on, the entry is saved at once: no time passes for its countdown.
                        val submit = string(Res.string.submit)
                        time = scene.playUntil(time) { scene.texts().any { it.startsWith(submit) } }
                        listOf(Res.string.tour_pause, Res.string.tour_play).forEach {
                            time = scene.settle(scene.tapOn(scene.nodeNamed(string(it)), time))
                        }
                    }
                    time = scene.playUntil(time) { scene.offers(Res.string.tour_again) }
                    if (page != TourPage.entries.last()) time = scene.tapText(string(Res.string.setup_continue), time)
                }
            }
            assertEquals(before, kept())
            assertEquals(revision, hers.revision)
            assertTrue(DebugLog.on)
            assertEquals(emptyList(), DebugLog.lines(), "in debug mode's log")
        } finally {
            DebugLog.start(null)
            val _ = folder.toFile().deleteRecursively()
        }
    }

    @Test
    fun thePicturesPagesMoveAsHerPhonesPagesDo() {
        val submit = string(Res.string.submit)
        listOf(true, false).forEach { slides ->
            val phone =
                object : Platform {
                    override val memoryDriver = tourDriver
                    override val pagesSlide = slides
                }
            val hers = AppModel(freshStore(), phone)
            whileComposed(content = { Tour(hers, {}, TourPage.RECORD) }) { scene ->
                fun button() = scene.placedNodes().firstOrNull { node -> textsOf(node).any { it.startsWith(submit) } }
                scene.playUntil { button() != null }
                // Navigation 3's own motion on the desktop, where this runs, is none.
                val atOnce = button()!!.positionInRoot.x < TestWindow.PHONE.width / 2
                assertEquals(slides, atOnce)
            }
        }
    }

    /** The frame the picture on screen is in. */
    private fun ImageComposeScene.frame(): SemanticsNode = placedNodes().first { it.tagged(SHOWCASE) }

    @Test
    fun aScreenReaderReadsTheHeadingAndTheSentenceAndNothingOfThePicture() =
        TourPage.entries.forEach { page ->
            val tour = @Composable { Tour(model, {}, page) }
            whileComposed(content = tour) { scene ->
                val said = scene.heard()
                assertTrue(string(page.title) in said && string(page.line) in said, "$said")
                val picture = scene.frame()
                val shown =
                    scene.placedNodes().filter { node ->
                        generateSequence(node) { it.parent }.any { it.id == picture.id }
                    }
                assertTrue(shown.flatMap(::textsOf).size > 1, "the picture has texts to keep silent")
                assertEquals(emptySet(), shown.flatMap(::textsOf).toSet() intersect said.toSet())
            }
        }

    @Test
    fun everyPageIsWholeInEveryWindow() =
        wholeInEveryWindow(
            "tour",
            TourPage.entries.associate { page ->
                page.name.lowercase() to { Tour(model, {}, page) }
            },
        ) { name, _, _, scene ->
            val frame = scene.frame().size
            assertTrue(frame.height >= Sizes.ShowcaseFloor.value, "$name has a picture $frame")
            assertTrue(scene.offers(Res.string.setup_continue) || scene.offers(Res.string.setup_done), name)
            assertTrue(scene.offers(Res.string.tour_pause), "$name has its button")
            assertFalse(string(CalendarRes.string.calendar_no_room) in scene.texts(), "$name has a whole month")
        }
}
