package app.fortyseah.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import app.fortyseah.calendar.ui.res.calendar_no_room
import app.fortyseah.data.RecordsFile
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.res.setup_continue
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
import app.fortyseah.screenkit.assertPlaysAndRests
import app.fortyseah.screenkit.assertStandsStill
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.offers
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.playUntil
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.showcase
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.shell.TourPages
import app.fortyseah.shell.res.setup_done
import app.fortyseah.shell.res.tour_again
import app.fortyseah.shell.res.tour_pause
import app.fortyseah.shell.res.tour_play
import app.fortyseah.testing.add
import app.fortyseah.testing.freshDriver
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleCycle
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.reason_onah_beinonis
import app.fortyseah.ui.res.status_permitted
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.term_onah_beinonis
import app.fortyseah.ui.tour.PictureOf
import app.fortyseah.ui.tour.Tour
import app.fortyseah.ui.tour.TourCalendar
import app.fortyseah.ui.tour.TourPage
import app.fortyseah.ui.tour.TourPicture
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
import app.fortyseah.shell.res.Res as ShellRes

/** The tour's four pages: what each plays, that it ends, and what takes her through them. */
class TourTest : ScreenshotTests() {
    private val rules = Presets.of(PresetId.CHASSIDISH)
    private val model = ReminderPhone(memoryDriver = ::freshDriver).let { AppModel(freshStore(), it) }

    /** One page's picture on its own, over a calendar the test can read. */
    private inner class Played(
        private val page: TourPage,
        private val lessMotion: Boolean = false,
    ) {
        val calendar = TourCalendar(freshDriver(), rules, slides = false).also(page.start)
        val model get() = calendar.model

        @Composable
        private fun Content() =
            CompositionLocalProvider(LocalReduceMotion provides lessMotion) {
                TourPicture(page, calendar, resting = true) {}
            }

        /** Moves an entry that counts down on by a frame. */
        fun countDown() {
            if (model.entry.draft
                    ?.autoSave
                    ?.running == true
            ) {
                model.entry.tick(FRAME_NANOS.nanoseconds)
            }
        }

        /** Draws it for [then]. Its entry counts down by [playUntil] alone, as its own ticks would take real time. */
        fun <T> drawn(
            width: Int = TestWindow.PHONE.width,
            height: Int = TestWindow.PHONE.height,
            density: Density = Density(1f),
            rtl: Boolean = false,
            then: (ImageComposeScene) -> T,
        ): T =
            whileComposed(width, height, density, rtl, content = {
                Content()
            }, then = then)
    }

    /** Draws until [done], an entry of [played]'s that counts down moved on with it. */
    private fun ImageComposeScene.playUntil(
        played: Played,
        from: Long = 0L,
        done: () -> Boolean,
    ): Long = playUntil(from, played::countDown, done)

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
                    scene.assertPlaysAndRests(
                        name,
                        6.seconds..10.seconds,
                        ShellRes.string.tour_again,
                        played::countDown,
                    )
                    assertAtItsEnd(page, played, scene.texts(), name)
                }
            }
        }

    @Test
    fun withLessMotionEachPageOpensOnItsLastPicture() =
        TourPage.entries.forEach { page ->
            val played = Played(page, lessMotion = true)
            played.drawn { scene ->
                scene.assertStandsStill("$page")
                assertAtItsEnd(page, played, scene.texts(), "$page")
            }
        }

    @Test
    fun atTheLargestTextTheReasonIsInThePictureAtTheEnd() =
        listOf(false, true).forEach { lessMotion ->
            val played = Played(TourPage.CALENDAR, lessMotion)
            // About what the title leaves of a phone at that size.
            played.drawn(height = 330, density = Density(1f, 2f)) { scene ->
                val end = scene.playUntil(played) { lessMotion || scene.offers(ShellRes.string.tour_again) }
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
                scene.playUntil(played) { scene.offers(ShellRes.string.tour_again) }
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
            scene.nodeNamed(string(ShellRes.string.tour_pause)).let { time = scene.settle(scene.tapOn(it, time)) }
            assertEquals(
                false,
                played.model.entry.draft
                    ?.autoSave
                    ?.running,
            )
            time = scene.settle(scene.tapOn(scene.nodeNamed(string(ShellRes.string.tour_play)), time))
            assertNull(played.model.entry.draft)
            scene.playUntil(played, time) { scene.offers(ShellRes.string.tour_again) }
            assertEquals(1, played.model.entriesOf(EntryType.HEFSEK))
        }
    }

    @Test
    fun anEntrySavedWhileItsPageStillSlidesInDoesNotStopThePicture() {
        val played = Played(TourPage.RECORD)
        played.drawn { scene ->
            val time = scene.playUntil(played) { played.model.entry.draft != null }
            played.model.entry.submit()
            scene.playUntil(played, time) { scene.offers(ShellRes.string.tour_again) }
        }
    }

    private fun AppModel.entriesOf(type: EntryType) =
        calendar.day(calendar.today(now())!!.date, now())!!.entries.count { it.type == type }

    @Test
    fun theTourTouchesNothingOfHers() {
        val store = freshStore().also { it.add(sampleCycle()) }
        val hers = AppModel(store, ReminderPhone(memoryDriver = ::freshDriver)).pastFirstRun()

        fun kept() = RecordsFile.write(store) to store.settings.all()
        val before = kept()
        val revision = hers.revision
        val folder = createTempDirectory()
        DebugLog.start(folder.toString())
        DebugLog.turn(true)
        try {
            whileComposed(content = { Tour(hers, {}) }) { scene ->
                var time = 0L
                TourPage.entries.forEach { page ->
                    if (page == TourPage.RECORD) {
                        // Paused and played on, the entry is saved at once: no time passes for its countdown.
                        val submit = string(Res.string.submit)
                        time = scene.playUntil(time) { scene.texts().any { it.startsWith(submit) } }
                        listOf(ShellRes.string.tour_pause, ShellRes.string.tour_play).forEach {
                            time = scene.settle(scene.tapOn(scene.nodeNamed(string(it)), time))
                        }
                    }
                    time = scene.playUntil(time) { scene.offers(ShellRes.string.tour_again) }
                    val last = page == TourPage.entries.last()
                    if (!last) time = scene.tapText(string(DesignRes.string.setup_continue), time)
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
                    override val memoryDriver = ::freshDriver
                    override val pagesSlide = slides
                }
            val hers = AppModel(freshStore(), phone)
            whileComposed(content = { Tour(hers, {}) }) { scene ->
                val time = scene.tapText(string(DesignRes.string.setup_continue), scene.settle(0L))

                fun button() = scene.placedNodes().firstOrNull { node -> textsOf(node).any { it.startsWith(submit) } }
                scene.playUntil(time) { button() != null }
                // Navigation 3's own motion on the desktop, where this runs, is none.
                val atOnce = button()!!.positionInRoot.x < TestWindow.PHONE.width / 2
                assertEquals(slides, atOnce)
            }
        }
    }

    /** The tour from [page] on, which spares a sweep the pages before it. */
    @Composable
    private fun FromPage(page: TourPage) =
        TourPages(TourPage.entries.drop(page.ordinal), ownsBack = false, {}) { shown, resting ->
            PictureOf(shown, model, resting)
        }

    @Test
    fun everyPageIsWholeInEveryWindow() =
        wholeInEveryWindow(
            "tour",
            TourPage.entries.associate { page -> page.name.lowercase() to { FromPage(page) } },
        ) { name, _, _, scene ->
            val frame = scene.showcase().size
            assertTrue(frame.height >= Sizes.ShowcaseFloor.value, "$name has a picture $frame")
            assertTrue(scene.offers(DesignRes.string.setup_continue) || scene.offers(ShellRes.string.setup_done), name)
            assertTrue(scene.offers(ShellRes.string.tour_pause), "$name has its button")
            assertFalse(string(CalendarRes.string.calendar_no_room) in scene.texts(), "$name has a whole month")
        }
}
