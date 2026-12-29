package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions.OnClick
import androidx.compose.ui.semantics.getOrNull
import app.fortyseah.data.BedikahSlot
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.motzei_shabbos
import app.fortyseah.design.res.ok
import app.fortyseah.design.res.save
import app.fortyseah.design.res.tonight
import app.fortyseah.design.text.dateTimeText
import app.fortyseah.design.text.dayMonthText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayText
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.WhenWasIt
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.nodesThatCan
import app.fortyseah.screenkit.pageScroll
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whileInWindow
import app.fortyseah.testing.EVERY_BEDIKAH
import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.mikvahDue
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.postponedSeparation
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.testing.sevenDaysCheckedOn
import app.fortyseah.ui.calendar.DayCardContent
import app.fortyseah.ui.entry.SavedDialog
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.entry_choose_time
import app.fortyseah.ui.res.entry_counts_from
import app.fortyseah.ui.res.entry_earlier
import app.fortyseah.ui.res.entry_last_night
import app.fortyseah.ui.res.entry_mikvah_postponed
import app.fortyseah.ui.res.entry_night_of
import app.fortyseah.ui.res.entry_note
import app.fortyseah.ui.res.entry_now
import app.fortyseah.ui.res.entry_sunset_today
import app.fortyseah.ui.res.entry_time
import app.fortyseah.ui.res.entry_time_note
import app.fortyseah.ui.res.entry_today
import app.fortyseah.ui.res.entry_tonight_counts_from
import app.fortyseah.ui.res.hint_counting
import app.fortyseah.ui.res.hint_needs_time
import app.fortyseah.ui.res.hint_submit
import app.fortyseah.ui.res.hint_when_was_it
import app.fortyseah.ui.res.hint_which_night
import app.fortyseah.ui.res.status_mikvah_entered
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.submit_seconds
import app.fortyseah.ui.res.type_mikvah
import app.fortyseah.ui.text.onahOf
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.roundedLater
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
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

    /** The Friday, Shabbos and Sunday [afterShabbos] is about. */
    private val hefsekDays = (4..6).map { LocalDate(2026, 12, it) }

    /** The date dialog's own name for [friday], in the phone's language. */
    private val fridayInTheDialog = "Friday, December 11, 2026"

    /** The button for [action] pressed at [now], after [history]. */
    private fun pressed(
        action: Action,
        now: String,
        history: History = sampleCycle(),
    ) = sampleModel(Instant.parse(now), history = history).apply { entry.press(action) }

    /** The mikvah button pressed at [now], with none entered yet. */
    private fun mikvahAt(now: String) = pressed(Action.MIKVAH, now, sampleSeparation())

    private val beforePostponed get() = pressed(Action.MIKVAH, "2027-10-11T02:00:00Z", postponedSeparation())

    /** On Sunday Dec 6 at 9 AM: a hefsek can be of Friday, Shabbos or today. */
    private val afterShabbos get() = pressed(Action.HEFSEK, "2026-12-06T14:00:00Z", sampleSighting())

    /** On Motzei Shabbos, Dec 5, at 7 PM: a hefsek can be of Friday or Shabbos. */
    private val atMotzeiShabbos get() = pressed(Action.HEFSEK, "2026-12-06T00:00:00Z", sampleSighting())

    /** On Sunday Apr 25 at 9 AM, after Pesach and Shabbos: a hefsek can be of any day since Wednesday. Synthetic. */
    private val afterPesach
        get() =
            pressed(Action.HEFSEK, "2027-04-25T13:00:00Z", History().apply { sighting("2027-04-14T10:00") })

    /** On Monday Oct 18 at 9 AM, after Shabbos and a Sunday of Sukkos: a mikvah can be of any night since Friday. */
    private val afterSukkos
        get() = pressed(Action.MIKVAH, "2027-10-18T13:00:00Z", mikvahDue(LocalDate(2027, 10, 15)))

    /** On Motzei Shabbos, Dec 12, at 7 PM: a sighting can be of now or earlier. */
    private val nowOrEarlier get() = pressed(Action.SIGHTING, "2026-12-13T00:00:00Z")

    /** At 12:30 AM in the seven days: a bedikah is of Tuesday Dec 8, which ended, at a time only she knows. */
    private val bedikahAtNight get() = bedikahAt("2026-12-09T05:30:00Z")

    /** Bedikah picked on the entry screen, opened at [now] in the seven days. */
    private fun bedikahAt(now: String) =
        sampleModel(Instant.parse(now), history = sampleSeparation()).apply { enterBedikah() }

    /** The night after day 7, missed, by R. Mordechai Eliyahu: its slots begin with the bedikah before the mikvah. */
    private val beforeMikvah
        get() =
            sampleModel(
                Instant.parse("2027-01-16T01:00:00Z"),
                EVERY_BEDIKAH,
                history = sevenDaysCheckedOn("2027-01-09", "2027-01-11"),
            ).apply {
                settings.choosePreset(PresetId.MORDECHAI_ELIYAHU)
                enterBedikah()
                entry.pickSlot(BedikahSlot.BeforeMikvah)
            }

    private fun AppModel.enterBedikah() {
        entry.press(Action.SIGHTING)
        entry.pickType(EntryType.BEDIKAH)
    }

    private val beforeNightfall get() = mikvahAt("2026-12-10T19:00:00Z")
    private val aDayLater get() = mikvahAt("2026-12-11T19:00:00Z")
    private val atNight get() = mikvahAt("2026-12-11T00:14:00Z")

    private fun date(night: LocalDate) = composed { keep -> keep(shortDateText(night)) }

    /** [day]'s date without its weekday, as it stands under a name that has it. */
    private fun dayMonth(day: LocalDate) = composed { keep -> keep(dayMonthText(day)) }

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
    fun eachDayOfAHefsekHasItsButton() {
        val (friday, shabbos, today) = hefsekDays
        assertSays(
            afterShabbos,
            string(Res.string.entry_choose_time),
            string(Res.string.hint_when_was_it),
            weekday(friday),
            dayMonth(friday),
            weekday(shabbos),
            dayMonth(shabbos),
            string(Res.string.entry_today),
            date(today),
        )
    }

    @Test
    fun onMotzeiShabbosNoDayIsCalledToday() {
        val texts = textsDrawn { EntryShot(atMotzeiShabbos) }
        val (friday, shabbos) = hefsekDays
        assertTrue(texts.containsAll(listOf(weekday(friday), weekday(shabbos))), "$texts")
        assertTrue(string(Res.string.entry_today) !in texts, "$texts")
    }

    @Test
    fun aDayGoneByIsNoLongerCalledToday() {
        val asked = assertNotNull(afterShabbos.entry.draft)
        val onMonday = sampleModel(Instant.parse("2026-12-07T14:00:00Z"))
        val texts = textsDrawn { EntryShot(onMonday, asked) }
        assertTrue(weekday(hefsekDays.last()) in texts && string(Res.string.entry_today) !in texts, "$texts")
    }

    @Test
    fun anOlderNightIsNamedByItsWeekday() =
        assertSays(
            mikvahAt("2026-12-13T14:00:00Z"),
            string(Res.string.hint_which_night),
            composed { keep -> keep(onahOf(friday, Onah.NIGHT)) },
            dayMonth(friday),
            string(Res.string.entry_last_night),
            date(shabbos),
            string(DesignRes.string.tonight),
            date(sunday),
        )

    @Test
    fun theNightAfterShabbosIsMotzeiShabbos() =
        assertSays(
            afterSukkos,
            string(DesignRes.string.motzei_shabbos),
            dayMonth(LocalDate(2027, 10, 16)),
            string(Res.string.entry_last_night),
        )

    /** Whether [model]'s entry screen names the sunset of its day. */
    private fun saysSunset(model: AppModel): Boolean {
        val draft = assertNotNull(model.entry.draft)
        val sunset = model.calendar.sunset(model.calendar.entryDay(draft.type, draft.at, draft.place), draft.place)
        val time = composed { keep -> keep(timeText(sunset, brooklyn.timeZone)) }
        val line = string(Res.string.entry_sunset_today, time, brooklyn.label!!)
        return line in textsDrawn { EntryShot(model) }
    }

    @Test
    fun sunsetOfAHefsekShowsOnlyOnceItsDayIsKnown() {
        val hefsek = afterShabbos
        assertFalse(saysSunset(hefsek))
        hefsek.entry.pickDate(hefsekDays.first())
        assertTrue(saysSunset(hefsek))
        assertTrue(saysSunset(mikvahAt("2026-12-13T00:00:00Z")), "a mikvah's, on Motzei Shabbos")
    }

    @Test
    fun whileItAsksNowOrEarlierNeitherTheDayNorTheTimeIsSaid() {
        val model = nowOrEarlier
        val texts = textsDrawn { EntryShot(model) }
        assertEquals(2, texts.count { it == string(Res.string.entry_choose_time) }, "$texts")
        assertFalse(string(Res.string.entry_today) in texts || saysSunset(model), "$texts")
        model.entry.pickClock(LocalTime(18, 30))
        assertTrue(string(Res.string.entry_today) in textsDrawn { EntryShot(model) } && saysSunset(model))
    }

    @Test
    fun nowSaysTheTimeItSavesAndLaterItsDateToo() {
        val asked = nowOrEarlier
        val draft = assertNotNull(asked.entry.draft)
        val (time, dated) =
            composed { keep ->
                keep(timeText(draft.at, brooklyn.timeZone) to dateTimeText(draft.at, brooklyn.timeZone))
            }
        assertSays(asked, string(Res.string.entry_now), time)
        val nextDay = sampleModel(Instant.parse("2026-12-13T13:00:00Z"))
        assertDraws(string(Res.string.entry_now), dated) { EntryShot(nextDay, draft) }
    }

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
    fun onlyTheTimeOfThePressIsCalledSo() {
        val note = string(Res.string.entry_time_note)
        val saysSo = { model: AppModel -> textsDrawn { EntryShot(model) }.any { note in it } }
        val aWeekday = pressed(Action.SIGHTING, "2026-12-15T15:00:00Z")
        assertTrue(saysSo(aWeekday))
        for (model in listOf(aWeekday, nowOrEarlier, bedikahAtNight)) {
            model.entry.pickClock(LocalTime(8, 0))
            assertFalse(saysSo(model))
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
                val day = date(LocalDate(2026, 12, 8))
                assertEquals(2, texts().count { it == day }, "in the Day row and over the dialog: ${texts()}")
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
            model.enterBedikah()
            render()
            assertTrue(asksForTheTime(), "${texts()}")
        }
    }

    @Test
    fun aCityFoundLateAsksForTheTimeOnlyOnceTheOpenDialogCloses() {
        // Synthetic: 3 PM in the seven days in Brooklyn, and 8 PM, after sunset, in London.
        val model = bedikahAt("2026-12-08T20:00:00Z")
        drawingApp(model) {
            tap(string(Res.string.entry_note))
            type("Synthetic note")
            model.locations.foundPlace(london)
            render()
            assertIs<WhenWasIt.TimeOf>(model.entry.draft?.asked)
            assertFalse(asksForTheTime(), "${texts()}")
            tap(string(DesignRes.string.ok))
            assertEquals("Synthetic note", model.entry.draft?.note)
            assertTrue(asksForTheTime(), "${texts()}")
            tap(string(DesignRes.string.cancel))
            assertFalse(asksForTheTime(), "once")
        }
    }

    @Test
    fun theCalendarGoesUpToTonightAndNoFurther() =
        drawingApp(beforeNightfall) {
            tap(string(Res.string.entry_night_of))
            val days = listOf("Thursday, December 10, 2026", fridayInTheDialog)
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
            listOf(atNight to Res.string.submit, aDayLater to Res.string.submit, saving to DesignRes.string.save)
        words.forEach { (model, word) ->
            val said = nodesDrawn(content = { EntryShot(model) }) { listOfNotNull(it.config.getOrNull(OnClick)?.label) }
            assertTrue(string(word) in said, "$said")
        }
    }

    @Test
    fun onlyNowIsSaidAloudToSubmitAndNotEarlier() {
        val answers = listOf(Res.string.entry_now, Res.string.entry_earlier).map(::string)
        val said =
            nodesDrawn(content = { EntryShot(nowOrEarlier) }) { node ->
                val button = generateSequence(node) { it.parent }.firstOrNull { OnClick in it.config }
                textsOf(node).filter { it in answers }.map { it to button?.config[OnClick]?.label }
            }
        assertEquals(answers.zip(listOf(string(Res.string.submit), null)), said)
    }

    /** The questions, each with the number of its buttons. */
    private val questions
        get() =
            mapOf(
                "two-nights" to (aDayLater to 2),
                "now" to (nowOrEarlier to 2),
                "three-days" to (afterShabbos to 3),
                "five-days" to (afterPesach to 5),
                "older-nights" to (afterSukkos to 4),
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
                    "in-seven-days" to mikvahAt("2026-12-06T19:00:00Z").apply { entry.pause() },
                    "bedikah" to bedikahAtNight,
                    "before-mikvah" to beforeMikvah,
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
        // Without the bedikah's, whose question is the time dialog: PickersScreenshotTest draws it in every window.
        wholeInEveryWindow("asked", screens - "counting" - "bedikah") { name, _, _, scene ->
            val expected = answers.entries.firstOrNull { it.key in name }?.value ?: return@wholeInEveryWindow
            // A row with no room leaves a button out instead of cutting it.
            val buttons =
                if ("now" in name) {
                    scene.texts().count { it in listOf(string(Res.string.entry_now), string(Res.string.entry_earlier)) }
                } else {
                    scene.nodesThatCan(OnClick).count { it.config[OnClick].label == string(Res.string.submit) }
                }
            assertEquals(expected, buttons, name)
            // A pinned foot leaves the types over it, but for More… on the smallest phone; one that scrolls follows them.
            val types = scene.nodeShowing(string(Res.string.type_mikvah))
            val hints = listOf(Res.string.hint_when_was_it, Res.string.hint_which_night).map { string(it) }
            val asked = scene.placedNodes().first { node -> textsOf(node).any { it in hints } }
            assertTrue(asked.positionInRoot.y >= types.positionInRoot.y + types.size.height, name)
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
