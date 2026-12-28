package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions.OnClick
import androidx.compose.ui.semantics.getOrNull
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.res.tonight
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.engine.facts.Action
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.nodesThatCan
import app.fortyseah.screenkit.pageScroll
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.whileInWindow
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.postponedSeparation
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.ui.calendar.DayCardContent
import app.fortyseah.ui.entry.SavedDialog
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.entry_choose_time
import app.fortyseah.ui.res.entry_counts_from
import app.fortyseah.ui.res.entry_last_night
import app.fortyseah.ui.res.entry_mikvah_postponed
import app.fortyseah.ui.res.entry_night_of
import app.fortyseah.ui.res.entry_save
import app.fortyseah.ui.res.entry_tonight_counts_from
import app.fortyseah.ui.res.hint_counting
import app.fortyseah.ui.res.hint_submit
import app.fortyseah.ui.res.hint_which_night
import app.fortyseah.ui.res.status_mikvah_entered
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.submit_seconds
import app.fortyseah.zmanim.roundedLater
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** The entry screen as the mikvah button opens it, by the time of day. Synthetic: mikvah night is Thursday Dec 10. */
class MikvahEntryScreenshotTest : ScreenshotTests() {
    private val thursday = LocalDate(2026, 12, 10)
    private val friday = LocalDate(2026, 12, 11)

    /** The mikvah button pressed at [now], with none entered yet. */
    private fun pressedAt(now: String) =
        sampleModel(Instant.parse(now), history = sampleSeparation()).apply { entry.press(Action.MIKVAH) }

    private val beforePostponed
        get() =
            sampleModel(Instant.parse("2027-10-11T02:00:00Z"), history = postponedSeparation())
                .apply { entry.press(Action.MIKVAH) }

    private val beforeNightfall get() = pressedAt("2026-12-10T19:00:00Z")
    private val aDayLater get() = pressedAt("2026-12-11T19:00:00Z")
    private val atNight get() = pressedAt("2026-12-11T00:14:00Z")

    private fun date(night: LocalDate) = composed { keep -> keep(shortDateText(night)) }

    /** [night] as [name] has it: Tonight or Last night, with its date. */
    private fun named(
        name: StringResource,
        night: LocalDate,
    ) = "${string(name)}, ${date(night)}"

    /** [line] with nightfall of [night] and its city. */
    private fun fromNightfall(
        line: StringResource,
        night: LocalDate,
    ): String = string(line, nightfallText(night), brooklyn.label!!)

    /** Nightfall of [night] as the app says it. */
    private fun nightfallText(night: LocalDate) =
        composed { keep -> keep(timeText(nightfall(night).roundedLater(), brooklyn.timeZone)) }

    private fun assertSays(
        model: AppModel,
        vararg expected: String,
    ) = assertDraws(*expected) { EntryShot(model) }

    /** Each of [expected] is a text or a line of one, as the card's lines are drawn together. */
    private fun assertDraws(
        vararg expected: String,
        content: @Composable () -> Unit,
    ) {
        val texts = textsDrawn(content = content).flatMap { it.lines() }
        assertEquals(emptyList(), expected.filter { it !in texts }, "$texts")
    }

    @Test
    fun beforeNightfallItSaysTonightAndWaitsForSubmit() =
        assertSays(
            beforeNightfall,
            named(DesignRes.string.tonight, thursday),
            fromNightfall(Res.string.entry_counts_from, thursday),
            string(Res.string.hint_submit),
            string(Res.string.submit),
        )

    @Test
    fun aDayLaterItAsksWhichNightWithAButtonForEach() =
        assertSays(
            aDayLater,
            string(Res.string.entry_choose_time),
            fromNightfall(Res.string.entry_tonight_counts_from, friday),
            string(Res.string.hint_which_night),
            string(Res.string.entry_last_night),
            date(thursday),
            string(DesignRes.string.tonight),
            date(friday),
        )

    @Test
    fun theCalendarGoesUpToTonightAndNoFurther() =
        drawingApp(beforeNightfall) {
            tap(string(Res.string.entry_night_of))
            val days = listOf("Thursday, December 10, 2026", "Friday, December 11, 2026")
            assertEquals(listOf(false, true), days.map(::isOff))
        }

    @Test
    fun beforeAPostponedNightItSaysWhenItIs() =
        assertSays(
            beforePostponed,
            string(Res.string.entry_mikvah_postponed, date(LocalDate(2027, 10, 11))),
            string(Res.string.hint_submit),
        )

    @Test
    fun withAutoSaveOffThereIsNoHintToSave() {
        val model = beforeNightfall
        model.entry.cancel()
        model.settings.setAutoSaveSeconds(0)
        model.entry.press(Action.MIKVAH)
        assertTrue(string(Res.string.hint_submit) !in textsDrawn { EntryShot(model) })
    }

    @Test
    fun theSavedWindowSaysWhichNightAndFromWhenItCounts() {
        val tonight = beforeNightfall.apply { entry.submit() }
        assertDraws(
            named(DesignRes.string.tonight, thursday),
            fromNightfall(Res.string.entry_counts_from, thursday),
        ) { Saved(tonight) }
        val lastNight = aDayLater.apply { entry.saveNight(thursday) }
        assertDraws(named(Res.string.entry_last_night, thursday)) { Saved(lastNight) }
    }

    @Composable
    private fun Saved(model: AppModel) =
        SavedDialog(
            model.saves.confirming,
            model.calendar::entryDay,
            model.calendar::mikvahNights,
            forNow = true,
            locationOff = false,
            {},
            {},
            {},
        )

    @Test
    fun todaySaysTheMikvahIsEntered() {
        val model = beforeNightfall.apply { entry.submit() }
        val entered = string(Res.string.status_mikvah_entered, nightfallText(thursday))
        assertDraws(plainTerms(entered)) { TodayShot(assertNotNull(model.calendar.today())) }
    }

    /** Its moment only stands for the night: cut to its minute, it would read as before the nightfall under it. */
    @Test
    fun theDaysCardGivesTheMikvahNoTime() {
        val model = beforeNightfall.apply { entry.submit() }
        val day = assertNotNull(model.calendar.day(thursday, now = Instant.parse("2026-12-10T19:00:00Z")))
        val before = composed { keep -> keep(timeText(nightfall(thursday), brooklyn.timeZone)) }
        val texts = textsDrawn { DayCardContent(day, {}, {}, {}) }
        assertEquals(emptyList(), texts.filter { before in it })
        assertEquals(1, texts.count { nightfallText(thursday) in it }, "$texts")
    }

    @Test
    fun atNightItSaysTonightAndCountsDown() =
        assertSays(
            atNight,
            named(DesignRes.string.tonight, thursday),
            string(Res.string.hint_counting),
            string(Res.string.submit_seconds, "10"),
        )

    @Test
    fun theButtonSaysAloudWhatItShows() {
        val saving = atNight
        saving.entry.submit()
        saving.entry.editConfirming()
        val words =
            listOf(atNight to Res.string.submit, aDayLater to Res.string.submit, saving to Res.string.entry_save)
        words.forEach { (model, word) ->
            val said = nodesDrawn(content = { EntryShot(model) }) { listOfNotNull(it.config.getOrNull(OnClick)?.label) }
            assertTrue(string(word) in said, "$said")
        }
    }

    private val screens: Map<String, @Composable () -> Unit>
        get() {
            val counting = atNight.apply { entry.tick(3.seconds) }
            val editing = beforeNightfall.apply { entry.submit() }.apply { entry.press(Action.MIKVAH) }
            val pastNight = aDayLater.apply { entry.pickDate(thursday) }
            val entered = beforeNightfall.apply { entry.submit() }
            val cards =
                mapOf(
                    "tonight" to beforeNightfall,
                    "which-night" to aDayLater,
                    "counting" to counting,
                    "editing" to editing,
                    "postponed" to beforePostponed,
                    "past-night" to pastNight,
                    "in-seven-days" to pressedAt("2026-12-06T19:00:00Z").apply { entry.pause() },
                ).mapValues<_, _, @Composable () -> Unit> { (_, model) -> { EntryShot(model) } }
            return cards +
                mapOf(
                    "today" to { TodayShot(assertNotNull(entered.calendar.today())) },
                    "saved" to { Saved(entered) },
                )
        }

    @Test
    fun theMikvahScreensDrawInEveryLanguage() =
        inEveryLanguage { suffix, rtl ->
            screens.forEach { (name, screen) ->
                lightAndDark("mikvah-$name-$suffix", rtl, frames = SETTLING_FRAMES, content = screen)
            }
        }

    @Test
    fun theCardWithBothNightsIsWholeOrAScrollAwayInEveryWindow() =
        wholeInEveryWindow("mikvah", screens - "counting") { name, _, _, scene ->
            // A row with no room leaves a button out instead of cutting it.
            val buttons = scene.nodesThatCan(OnClick).count { it.config[OnClick].label == string(Res.string.submit) }
            if ("which-night" in name) assertEquals(2, buttons, name)
        }

    @Test
    fun inAShortRoomTheQuestionIsInViewOnceItOpens() {
        val asking = aDayLater
        val saves = string(Res.string.submit)
        whileInWindow(TestWindow.TINY_SIDE, asPage = true, frames = SETTLING_FRAMES, content = { EntryShot(asking) }) {
            assertTrue(it.pageScroll() > 0f)
            val buttons = it.nodesThatCan(OnClick).filter { node -> node.config[OnClick].label == saves }
            assertEquals(2, buttons.count { node -> node.boundsInRoot.height >= node.size.height - 1 }, "in view")
        }
    }
}
