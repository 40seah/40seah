package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions.OnClick
import androidx.compose.ui.semantics.getOrNull
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.ok
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayText
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.rules.EntryType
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
import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.postponedSeparation
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.ui.entry.SavedDialog
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.entry_choose_time
import app.fortyseah.ui.res.entry_counts_from
import app.fortyseah.ui.res.entry_earlier
import app.fortyseah.ui.res.entry_last_night
import app.fortyseah.ui.res.entry_mikvah_postponed
import app.fortyseah.ui.res.entry_night_of
import app.fortyseah.ui.res.entry_now
import app.fortyseah.ui.res.entry_save
import app.fortyseah.ui.res.entry_time
import app.fortyseah.ui.res.entry_today
import app.fortyseah.ui.res.entry_tonight
import app.fortyseah.ui.res.entry_tonight_counts_from
import app.fortyseah.ui.res.hint_counting
import app.fortyseah.ui.res.hint_needs_time
import app.fortyseah.ui.res.hint_submit
import app.fortyseah.ui.res.hint_when_was_it
import app.fortyseah.ui.res.status_mikvah_entered
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.submit_seconds
import app.fortyseah.ui.text.onahWhen
import app.fortyseah.zmanim.Onah
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/**
 * The entry screen when it asks when it was, and as the mikvah button opens it, by the time of day. Synthetic: of the
 * sample separation, mikvah night is Thursday Dec 10.
 */
class AskedEntryScreenshotTest : ScreenshotTests() {
    private val thursday = LocalDate(2026, 12, 10)
    private val friday = LocalDate(2026, 12, 11)
    private val shabbos = LocalDate(2026, 12, 12)
    private val sunday = LocalDate(2026, 12, 13)

    /** The mikvah button pressed at [now], with none entered yet. */
    private fun pressedAt(now: String) =
        sampleModel(Instant.parse(now), history = sampleSeparation()).apply { entry.press(Action.MIKVAH) }

    private val beforePostponed
        get() =
            sampleModel(Instant.parse("2027-10-11T02:00:00Z"), history = postponedSeparation())
                .apply { entry.press(Action.MIKVAH) }

    /** The hefsek button pressed at [now], after a sighting on the morning of [sightedOn]. Synthetic. */
    private fun hefsekAt(
        now: String,
        sightedOn: String,
    ) = sampleModel(Instant.parse(now), history = History().apply { sighting("${sightedOn}T10:00") })
        .apply { entry.press(Action.HEFSEK) }

    /** On Sunday Dec 6 at 9 AM: a hefsek can be of Friday, Shabbos or today. */
    private val afterShabbos get() = hefsekAt("2026-12-06T14:00:00Z", sightedOn = "2026-11-30")

    /** On Sunday Apr 25 at 9 AM, after Pesach and Shabbos: a hefsek can be of any day since Wednesday. */
    private val afterPesach get() = hefsekAt("2027-04-25T13:00:00Z", sightedOn = "2027-04-14")

    /** On Motzei Shabbos, Dec 12, at 7 PM: a sighting can be of now or earlier. */
    private val nowOrEarlier
        get() = sampleModel(Instant.parse("2026-12-13T00:00:00Z")).apply { entry.press(Action.SIGHTING) }

    /** At 12:30 AM in the seven days: a bedikah is of Tuesday Dec 8, which ended, at a time only she knows. */
    private val bedikahAtNight
        get() =
            sampleModel(Instant.parse("2026-12-09T05:30:00Z"), history = sampleSeparation()).apply {
                entry.press(Action.SIGHTING)
                entry.pickType(EntryType.BEDIKAH)
            }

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
    ): String {
        val time = composed { keep -> keep(timeText(nightfall(night), brooklyn.timeZone)) }
        return string(line, time, brooklyn.label!!)
    }

    private fun weekday(day: LocalDate) = composed { keep -> keep(weekdayText(day.dayOfWeek)) }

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
            named(Res.string.entry_tonight, thursday),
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
            string(Res.string.hint_when_was_it),
            string(Res.string.entry_last_night),
            date(thursday),
            string(Res.string.entry_tonight),
            date(friday),
        )

    @Test
    fun eachDayOfAHefsekHasItsButton() {
        val (friday, shabbos, sunday) = (4..6).map { LocalDate(2026, 12, it) }
        assertSays(
            afterShabbos,
            string(Res.string.entry_choose_time),
            string(Res.string.hint_when_was_it),
            weekday(friday),
            date(friday),
            weekday(shabbos),
            date(shabbos),
            string(Res.string.entry_today),
            date(sunday),
        )
    }

    @Test
    fun aDayGoneByIsNoLongerCalledToday() {
        val asked = assertNotNull(afterShabbos.entry.draft)
        val onMonday = sampleModel(Instant.parse("2026-12-07T14:00:00Z"))
        val texts = textsDrawn { EntryShot(onMonday, asked) }
        assertTrue(weekday(sunday) in texts && string(Res.string.entry_today) !in texts, "$texts")
    }

    @Test
    fun anOlderNightIsNamedByItsWeekday() =
        assertSays(
            pressedAt("2026-12-13T14:00:00Z"),
            string(Res.string.hint_when_was_it),
            composed { keep -> keep(onahWhen(weekdayText(friday.dayOfWeek), Onah.NIGHT)) },
            date(friday),
            string(Res.string.entry_last_night),
            date(shabbos),
            string(Res.string.entry_tonight),
            date(sunday),
        )

    /** The date dialog's own name for [friday], in the phone's language. */
    private val fridayInTheDialog = "Friday, December 11, 2026"

    /** Whether the time dialog is open: only it has AM and PM apart. */
    private fun AppScene.asksForTheTime() = "PM" in texts()

    @Test
    fun earlierOpensTheDayAndThenTheTime() {
        for (opens in listOf(Res.string.entry_earlier, Res.string.entry_time)) {
            val model = nowOrEarlier
            drawingApp(model) {
                tap(string(opens))
                assertFalse(asksForTheTime())
                tap(fridayInTheDialog)
                tap(string(DesignRes.string.ok))
                assertTrue(asksForTheTime(), "${texts()}")
                tap(string(DesignRes.string.ok))
                assertFalse(asksForTheTime())
            }
            val draft = assertNotNull(model.entry.draft)
            assertTrue(draft.timeChosen)
            assertEquals(friday, brooklyn.dateOf(draft.at))
        }
    }

    @Test
    fun nowSavesTheEntryAtOnce() {
        val model = nowOrEarlier
        drawingApp(model) { tap(string(Res.string.entry_now)) }
        assertEquals(EntryType.SIGHTING to model.now(), model.waiting.run { type to at })
    }

    @Test
    fun aCancelledDialogOfEarlierSavesNothing() =
        drawingApp(nowOrEarlier) {
            tap(string(Res.string.entry_earlier))
            tap(string(DesignRes.string.cancel))
            assertTrue(string(Res.string.hint_when_was_it) in texts() && !asksForTheTime(), "${texts()}")
            tap(string(Res.string.entry_earlier))
            tap(fridayInTheDialog)
            tap(string(DesignRes.string.ok))
            tap(string(DesignRes.string.cancel))
            assertTrue(string(Res.string.hint_needs_time) in texts() && !asksForTheTime(), "${texts()}")
        }

    @Test
    fun aBedikahAtNightOpensStraightAtTheTime() {
        val model = bedikahAtNight
        val needsTime = string(Res.string.hint_needs_time)
        val saved =
            drawingApp(model) {
                render()
                assertTrue(asksForTheTime(), "${texts()}")
                tap(string(DesignRes.string.cancel))
                assertTrue(needsTime in texts() && !asksForTheTime(), "${texts()}")
                model.pages.open(CardKind.ENTRY_PLACE)
                render()
                model.pages.back()
                render()
                assertFalse(asksForTheTime(), "back on the page")
                save()
            }
        drawingApp(model, restored = saved) {
            render()
            assertTrue(needsTime in texts() && !asksForTheTime(), "after the phone turned: ${texts()}")
            // Another entry has a dialog of its own.
            model.entry.cancel()
            render()
            model.entry.press(Action.SIGHTING)
            model.entry.pickType(EntryType.BEDIKAH)
            render()
            assertTrue(asksForTheTime(), "${texts()}")
        }
    }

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
            named(Res.string.entry_tonight, thursday),
            fromNightfall(Res.string.entry_counts_from, thursday),
        ) { Saved(tonight) }
        val lastNight = aDayLater.apply { entry.saveOn(thursday) }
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
        val entered =
            string(
                Res.string.status_mikvah_entered,
                composed { keep ->
                    keep(timeText(nightfall(thursday), brooklyn.timeZone))
                },
            )
        assertDraws(plainTerms(entered)) { TodayShot(assertNotNull(model.calendar.today())) }
    }

    @Test
    fun atNightItSaysTonightAndCountsDown() =
        assertSays(
            atNight,
            named(Res.string.entry_tonight, thursday),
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

    /** The questions, each with the number of its buttons. */
    private val questions
        get() =
            mapOf(
                "two-nights" to (aDayLater to 2),
                "now" to (nowOrEarlier to 2),
                "three-days" to (afterShabbos to 3),
                "five-days" to (afterPesach to 5),
            )

    private val screens: Map<String, @Composable () -> Unit>
        get() {
            val counting = atNight.apply { entry.tick(3.seconds) }
            val editing = beforeNightfall.apply { entry.submit() }.apply { entry.press(Action.MIKVAH) }
            val pastNight = aDayLater.apply { entry.pickDate(thursday) }
            val entered = beforeNightfall.apply { entry.submit() }
            val cards =
                mapOf(
                    "tonight" to beforeNightfall,
                    "counting" to counting,
                    "editing" to editing,
                    "postponed" to beforePostponed,
                    "past-night" to pastNight,
                    "in-seven-days" to pressedAt("2026-12-06T19:00:00Z").apply { entry.pause() },
                    "bedikah" to bedikahAtNight,
                ).plus(questions.mapValues { it.value.first })
                    .mapValues<_, _, @Composable () -> Unit> { (_, model) -> { EntryShot(model) } }
            return cards +
                mapOf(
                    "today" to { TodayShot(assertNotNull(entered.calendar.today())) },
                    "saved" to { Saved(entered) },
                )
        }

    @Test
    fun theScreensDrawInEveryLanguage() =
        inEveryLanguage { suffix, rtl ->
            screens.forEach { (name, screen) ->
                lightAndDark("asked-$name-$suffix", rtl, frames = SETTLING_FRAMES, content = screen)
            }
        }

    @Test
    fun everyQuestionIsWholeOrAScrollAwayInEveryWindow() {
        val answers = questions.mapValues { it.value.second }
        // Without the bedikah's: it opens Material's time dialog, which is cut at the largest text and on a phone's side.
        wholeInEveryWindow("asked", screens - "counting" - "bedikah") { name, _, _, scene ->
            // A row with no room leaves a button out instead of cutting it.
            val buttons = scene.nodesThatCan(OnClick).count { it.config[OnClick].label == string(Res.string.submit) }
            answers.filterKeys { it in name }.values.forEach { assertEquals(it, buttons, name) }
        }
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
