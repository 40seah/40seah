package app.fortyseah.ui

import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ShailahKind
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.DayName
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.WhenWasIt
import app.fortyseah.engine.facts.WhenWasIt.Days
import app.fortyseah.engine.facts.WhenWasIt.Known
import app.fortyseah.engine.facts.WhenWasIt.NowOrEarlier
import app.fortyseah.engine.facts.WhenWasIt.TimeOf
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.testing.EVERY_BEDIKAH
import app.fortyseah.testing.History
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.losAngeles
import app.fortyseah.testing.TestPlaces.miami
import app.fortyseah.testing.add
import app.fortyseah.testing.at
import app.fortyseah.testing.findings
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.lateSunsetSeparation
import app.fortyseah.testing.mikvahNightStart
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.noteOnAnswer
import app.fortyseah.testing.postponedSeparation
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.testing.sevenDaysCheckedOn
import app.fortyseah.testing.sunset
import app.fortyseah.testing.tenthsFromShevat
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.DAY_SLOTS
import app.fortyseah.ui.model.EntryChoices
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.model.TickState
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class AppModelTest {
    // The store's own clock stays put; the model's is moved with `now`.
    private val start = Instant.parse("2026-11-29T15:00:00Z")
    private val store = freshStore(TestClock(start)).also { it.settings.saveBedikahPlan(EVERY_BEDIKAH) }
    private val clock = TestClock(start)
    private var now: Instant by clock::time
    private val platform =
        object : Platform {
            // Doubles every timeout, like a user who asked for more time to act.
            override fun accessibilityTimeout(millis: Long): Long = millis * 2
        }
    private val model =
        AppModel(store, platform, clock).also {
            it.locations.chooseDefaultPlace(brooklyn)
            it.settings.choosePreset(PresetId.CHASSIDISH)
        }

    /** Presses the phone's Back on the app past its first run: true when it was left to the phone. */
    private fun back() = pressBack(model.pastFirstRun())

    /** Past midday on Sunday, from when the app no longer asks whether a new entry was over Shabbos. */
    private fun afterMidday() {
        now += 3.hours
    }

    private fun todayTicks() = assertNotNull(model.calendar.today(now)).ticks

    private fun todayLines() = assertNotNull(model.calendar.today(now)).view.lines

    /** The bedikos on the day card of [day] December 2026. */
    private fun card(day: Int) = assertNotNull(model.calendar.day(LocalDate(2026, 12, day), now)).bedikos

    @Test
    fun herAnswerAboutAMissedDayOneMovesMikvahNight() {
        // Synthetic: the seven days from Friday 4 December 2026, no bedikah on day 1.
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-05T15:00:00Z")
        val asked =
            assertNotNull(
                model
                    .calendar
                    .today(now)
                    ?.view
                    ?.lines
                    ?.filterIsInstance<StatusLine.BedikahMissing>()
                    ?.single(),
            )
        assertEquals(LocalDate(2026, 12, 4), asked.missing.date)
        model.bedikos.answerMissingBedikah(asked.missing.date, checked = false)
        assertTrue(
            todayLines()
                .none { it is StatusLine.BedikahMissing },
        )
        assertEquals(
            StatusLine.DayOfSeven(1),
            todayLines()
                .first(),
        )
        // Opened later from the day card, it keeps its own type, to delete or move to another day.
        model.entry.openEntry(model.waiting.id)
        assertTrue(EntryType.MISSED_BEDIKAH in assertNotNull(model.entry.draft).types)
    }

    @Test
    fun herAnswerThatSheCheckedSavesABedikahThatCountsEvenAfterSunset() {
        // Synthetic: asked about day 1 after its sunset, on its own civil date; the bedikah is saved at its midday.
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-04T23:00:00Z")
        model.bedikos.answerMissingBedikah(LocalDate(2026, 12, 4), checked = true)
        now = Instant.parse("2026-12-05T15:00:00Z")
        assertTrue(
            todayLines()
                .none { it is StatusLine.BedikahMissing },
        )
        assertEquals(listOf(false), card(4).filter { it.entry != null }.map { it.fact?.timing?.tooLate == true })
    }

    @Test
    fun aBedikahDoneAgainInTimeAfterOneTooEarlyIsSavedAndShown() {
        // Synthetic: day 1's morning bedikah at 5 AM, before dawn, counts for nothing; Done on its reminder later
        // the same day saves one in time, which shows.
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-04T16:00:00Z")
        val day1 = LocalDate(2026, 12, 4)
        val early = Instant.parse("2026-12-04T10:00:00Z")
        store.entries.add(EntryType.BEDIKAH, early, brooklyn, slot = BedikahSlot.OfDay(1))
        assertEquals(
            false,
            card(4)
                .first()
                .fact
                ?.timing
                ?.counts,
            "not over yet, so still day 1, with its tick",
        )
        model.bedikos.checkOff(BedikahSlot.OfDay(1), day1)
        assertNull(
            card(4)
                .first()
                .fact
                ?.timing
                ?.tooEarly,
            "the one in time shows",
        )
    }

    @Test
    fun herRavsAnswerToBeAskedEachTimeKeepsTheQuestionRaised() {
        // Synthetic: a night sighting, the onah before whose day 30 is asked about.
        store.add(History(brooklyn).apply { sighting("2026-11-29T21:00") })
        now = Instant.parse("2026-12-30T15:00:00Z")
        model.settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, RAV_EACH_TIME)
        assertTrue(RavQuestion.ONAH_BEFORE_BEINONIS in model.calendar.ravQuestions(now))
    }

    @Test
    fun herRavsAnswerEndsItsQuestionAndTakenBackAsksNothing() {
        // Synthetic: a sighting a few minutes after sunset.
        model.settings.choosePreset(PresetId.SHULCHAN_ARUCH)
        store.add(History(brooklyn).apply { sighting("2026-11-29T16:45") })
        now = Instant.parse("2026-11-30T15:00:00Z")
        assertEquals(emptyList(), model.calendar.ravQuestions(now))
        model.settings.answerRav(RavQuestion.SIGHTING_AFTER_SUNSET, RAV_EACH_TIME)
        assertEquals(listOf(RavQuestion.SIGHTING_AFTER_SUNSET), model.calendar.ravQuestions(now))
        model.settings.answerRav(RavQuestion.SIGHTING_AFTER_SUNSET, "earlier-day")
        assertEquals(emptyList(), model.calendar.ravQuestions(now))
        assertEquals(PresetId.SHULCHAN_ARUCH, model.settings.halachic().preset)
        model.settings.answerRav(RavQuestion.SIGHTING_AFTER_SUNSET, null)
        assertEquals(emptyList(), model.calendar.ravQuestions(now))
    }

    @Test
    fun daysAheadShowTheNextStepsOnTimeAsTheCalendarDoes() {
        store.add(sampleSighting())
        now = Instant.parse("2026-12-01T15:00:00Z")
        // A hefsek on Thursday Dec 3 is projected, so the Monday after is day 4 of the seven days.
        assertEquals(StatusLine.DayOfSeven(4), model.calendar.day(LocalDate(2026, 12, 7), now)?.status)
        // After the projected mikvah night, Thursday Dec 10, she is permitted.
        assertEquals(Action.SIGHTING, model.calendar.day(LocalDate(2026, 12, 12), now)?.action)
    }

    @Test
    fun theDayCardOfAFridayMikvahNightSaysMikvahTonight() {
        // A hefsek on Friday Dec 4 puts mikvah night on Friday night Dec 11; Today shows preparing instead.
        store.add(sampleSeparation("2026-12-04T14:00").apply { bedikah("2026-12-05T10:00") })
        now = Instant.parse("2026-12-11T15:00:00Z")
        assertEquals(StatusLine.MikvahTonight, model.calendar.day(LocalDate(2026, 12, 11), now)?.status)
        assertIs<StatusLine.PrepareMikvah>(
            model
                .calendar
                .today(now)
                ?.view
                ?.lines
                ?.first(),
        )
    }

    @Test
    fun afterSunsetTheHeaderNamesTheWeekdayOfTheHebrewDay() {
        // 6 PM on Friday Dec 4 in Brooklyn: Shabbos has begun.
        now = Instant.parse("2026-12-04T23:00:00Z")
        val today = assertNotNull(model.calendar.today(now))
        assertEquals(DayName.Shabbos, today.dayName)
        assertEquals(25, today.hebrewDate.dayOfMonth) // 25 Kislev
    }

    @Test
    fun thePressTimeIsTheEntryTimeAndTheCountdownSavesIt() {
        // 5 PM there: nothing to ask about.
        model.locations.chooseDefaultPlace(jerusalem)
        model.entry.press(Action.SIGHTING)
        val draft = assertNotNull(model.entry.draft)
        assertEquals(now, draft.at)
        assertEquals(EntryType.SIGHTING, draft.type)
        // 10 seconds by default, doubled by the accessibility timeout.
        assertEquals(20.seconds, draft.autoSave.total)
        now += 5.minutes
        repeat(199) { model.entry.tick(0.1.seconds) }
        assertNotNull(model.entry.draft)
        model.entry.tick(0.2.seconds)
        assertNull(model.entry.draft)
        val saved = store.entries.active().single()
        assertEquals(Instant.parse("2026-11-29T15:00:00Z"), saved.at)
        assertEquals(EntryType.SIGHTING, model.waiting.type)
    }

    @Test
    fun anEditPausesAndOnlySubmitSaves() {
        afterMidday()
        model.entry.press(Action.SIGHTING)
        model.entry.edit { it.copy(type = EntryType.BEDIKAH) }
        repeat(100) { model.entry.tick(1.seconds) }
        model.leaveApp()
        assertNotNull(model.entry.draft)
        assertTrue(store.entries.active().isEmpty())
        model.entry.submit()
        assertEquals(
            EntryType.BEDIKAH,
            store.entries
                .active()
                .single()
                .type,
        )
    }

    @Test
    fun leavingTheAppWhileCountingSavesAtOnce() {
        afterMidday()
        model.entry.press(Action.SIGHTING)
        model.leaveApp()
        assertNull(model.entry.draft)
        assertEquals(1, store.entries.active().size)
    }

    @Test
    fun theDayAndTheTimeOfDayAreChosenApart() {
        // From the calendar: Tuesday, Nov 24, with no time yet.
        model.entry.pressOn(LocalDate(2026, 11, 24), Action.SIGHTING)
        assertFalse(assertNotNull(model.entry.draft).timeChosen)
        model.entry.pickClock(LocalTime(9, 30))
        assertEquals(Instant.parse("2026-11-24T14:30:00Z"), model.entry.draft?.at)
        assertTrue(model.entry.draft!!.timeChosen)
        model.entry.pickDate(LocalDate(2026, 11, 23))
        assertEquals(Instant.parse("2026-11-23T14:30:00Z"), model.entry.draft?.at)
    }

    @Test
    fun aMikvahFromAPastDayIsThatNightsMikvah() {
        model.entry.pressOn(LocalDate(2026, 11, 24), Action.SIGHTING)
        model.entry.pickType(EntryType.MIKVAH)
        val draft = assertNotNull(model.entry.draft)
        assertTrue(draft.timeChosen)
        // Half an hour after nightfall that evening in Brooklyn.
        assertEquals(model.calendar.usualTime(EntryType.MIKVAH, LocalDate(2026, 11, 24), brooklyn), draft.at)
        assertTrue(draft.at > Instant.parse("2026-11-24T23:00:00Z"))
        assertTrue(draft.at < Instant.parse("2026-11-25T00:00:00Z"))
        // Tonight's mikvah, entered right after nightfall, is saved as entered.
        now = nightfall(LocalDate(2026, 11, 29)) + 5.minutes
        model.entry.press(Action.MIKVAH)
        assertEquals(now.wholeMillisUp(), model.entry.draft?.at)
    }

    @Test
    fun aHefsekFromAPastDayIsBeforeThatDaysDeadline() {
        // From the calendar on Tuesday, Nov 24: half an hour before sunset (4:31 PM in Brooklyn), no time to pick.
        model.entry.pressOn(LocalDate(2026, 11, 24), Action.HEFSEK)
        val tuesday = assertNotNull(model.entry.draft)
        assertTrue(tuesday.timeChosen)
        assertEquals(
            (sunset(LocalDate(2026, 11, 24)) - 30.minutes).wholeMillisUp(),
            tuesday.at,
        )
        // Moved to Friday, Nov 27: half an hour before candle lighting.
        model.entry.pickDate(LocalDate(2026, 11, 27))
        val friday = assertNotNull(model.entry.draft).at
        assertTrue(friday < sunset(LocalDate(2026, 11, 27), brooklyn) - 30.minutes - 15.minutes)
        // A sighting changed to a hefsek takes the time too; a hefsek changed to a mikvah takes that night's.
        model.entry.cancel()
        model.entry.pressOn(LocalDate(2026, 11, 24), Action.SIGHTING)
        model.entry.pickType(EntryType.HEFSEK)
        assertEquals(tuesday.at, assertNotNull(model.entry.draft).at)
        model.entry.pickType(EntryType.MIKVAH)
        assertEquals(
            model.calendar.usualTime(EntryType.MIKVAH, LocalDate(2026, 11, 24), brooklyn),
            model.entry.draft?.at,
        )
        // Back to a sighting: noon, with the time still to choose.
        model.entry.pickType(EntryType.SIGHTING)
        assertFalse(assertNotNull(model.entry.draft).timeChosen)
        assertEquals(Instant.parse("2026-11-24T17:00:00Z"), model.entry.draft?.at)
    }

    @Test
    fun aHefsekEnteredAfterSunsetIsSavedBeforeIt() {
        val today = LocalDate(2026, 11, 29)
        val beforeSunset = (sunset(today) - 30.minutes).wholeMillisUp()
        // Pressed at 2 PM: the press time, well before sunset.
        now = Instant.parse("2026-11-29T19:00:00Z")
        model.entry.press(Action.HEFSEK)
        assertEquals(now, model.entry.draft?.at)
        model.entry.cancel()
        // Entered at 6:30 PM, after sunset: still today's hefsek, before sunset, with no time to fix.
        now = Instant.parse("2026-11-29T23:30:00Z")
        model.entry.press(Action.HEFSEK)
        assertEquals(beforeSunset, model.entry.draft?.at)
        // Changed to a sighting: the press time comes back.
        model.entry.pickType(EntryType.SIGHTING)
        assertEquals(now, model.entry.draft?.at)
        // A time she picked for a sighting keeps its time of day on another day.
        model.entry.pickClock(LocalTime(15, 0))
        model.entry.pickDate(LocalDate(2026, 11, 26))
        assertEquals(Instant.parse("2026-11-26T20:00:00Z"), model.entry.draft?.at)
        model.entry.cancel()

        // A hefsek saved after sunset is fixed by choosing its day again.
        val late = store.entries.add(EntryType.HEFSEK, now, brooklyn)
        model.entry.openEntry(late.id)
        model.entry.pickDate(today)
        assertEquals(beforeSunset, model.entry.draft?.at)
    }

    @Test
    fun aTimeSheSetComesBackAfterAHefsekOrMikvah() {
        // Pressed at 4:25 PM; Hefsek tapped by mistake at 4:33, after sunset; back to Sighting: still 4:25.
        val pressed = Instant.parse("2026-11-29T21:25:00Z")
        now = pressed
        model.entry.press(Action.SIGHTING)
        now += 8.minutes
        model.entry.pickType(EntryType.HEFSEK)
        model.entry.pickType(EntryType.MIKVAH)
        model.entry.pickType(EntryType.SIGHTING)
        assertEquals(pressed, model.entry.draft?.at)
        model.entry.cancel()
        // A saved sighting keeps its time the same way.
        val saved = store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-24T20:12:00Z"), brooklyn)
        model.entry.openEntry(saved.id)
        model.entry.pickType(EntryType.HEFSEK)
        model.entry.pickType(EntryType.SIGHTING)
        assertEquals(saved.at, model.entry.draft?.at)
        model.entry.cancel()
        // Hefsek, then another day, then back to Sighting: the picked day, at the time she set.
        model.entry.openEntry(saved.id)
        model.entry.pickType(EntryType.HEFSEK)
        model.entry.pickDate(LocalDate(2026, 11, 23))
        model.entry.pickType(EntryType.SIGHTING)
        assertEquals(Instant.parse("2026-11-23T20:12:00Z"), model.entry.draft?.at)
        model.entry.cancel()
        // The bedikah time a shailah about it opens at stays when its day changes, and tapping its own type again
        // changes nothing.
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-06T15:00:00Z")
        model.bedikos.askAboutBedikah(model.bedikos.bedikahDays(now).first())
        val asked = assertNotNull(model.entry.draft)
        model.entry.pickType(EntryType.SHAILAH)
        assertEquals(asked, model.entry.draft)
        model.entry.pickDate(LocalDate(2026, 12, 5))
        assertEquals(asked.at + 1.days, model.entry.draft?.at)
        assertTrue(assertNotNull(model.entry.draft).timeChosen)
    }

    @Test
    fun aMikvahEnteredTheMorningAfterIsLastNights() {
        // Sunday night's mikvah, entered at 8 AM Monday: half an hour after Sunday's nightfall.
        now = Instant.parse("2026-11-30T13:00:00Z")
        model.entry.press(Action.MIKVAH)
        val intoNight = nightfall(LocalDate(2026, 11, 29)) + 30.minutes
        assertEquals(intoNight.wholeMillisUp(), model.entry.draft?.at)
        assertEquals(LocalDate(2026, 11, 29), model.calendar.entryDay(EntryType.MIKVAH, now, brooklyn))
    }

    @Test
    fun aHefsekNeverGoesPastTheDeadline() {
        // A sighting in sunset's last minute: the hefsek entered later still goes before sunset.
        val sunset = sunset(LocalDate(2026, 11, 29))
        store.entries.add(EntryType.SIGHTING, sunset - 20.seconds, brooklyn)
        now = Instant.parse("2026-11-29T23:30:00Z")
        model.entry.press(Action.HEFSEK)
        assertEquals((sunset - 1.milliseconds).wholeMillisUp(), model.entry.draft?.at)
    }

    @Test
    fun aHefsekGoesAfterASightingMinutesBefore() {
        // A sighting at 4:05 PM, then the hefsek entered at 6:30 PM: after the sighting, still before sunset.
        val sighting = store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-29T21:05:00Z"), brooklyn)
        now = Instant.parse("2026-11-29T23:30:00Z")
        model.entry.press(Action.HEFSEK)
        val at = assertNotNull(model.entry.draft).at
        assertEquals(sighting.at + 1.minutes, at)
        assertTrue(at < sunset(LocalDate(2026, 11, 29), brooklyn))
    }

    @Test
    fun aHefsekOrMikvahEnteredAfterMidnightIsTheEveningBefores() {
        // 12:30 AM on Monday: Sunday's hefsek, before Sunday's sunset, and Sunday night's mikvah.
        val sunday = LocalDate(2026, 11, 29)
        now = Instant.parse("2026-11-30T05:30:00Z")
        model.entry.press(Action.HEFSEK)
        assertEquals((sunset(sunday) - 30.minutes).wholeMillisUp(), model.entry.draft?.at)
        model.entry.pickType(EntryType.MIKVAH)
        assertEquals(model.calendar.usualTime(EntryType.MIKVAH, sunday, brooklyn), model.entry.draft?.at)
        assertTrue(assertNotNull(model.entry.draft).at < now)
    }

    @Test
    fun aHefsekStaysOnItsDayWhenThePlaceChanges() {
        val day = LocalDate(2026, 11, 24)
        model.entry.pressOn(day, Action.HEFSEK)
        model.entry.pickPlace(jerusalem)
        assertEquals(model.calendar.usualTime(EntryType.HEFSEK, day, jerusalem), model.entry.draft?.at)
        assertTrue(assertNotNull(model.entry.draft).at < sunset(day, jerusalem))
    }

    @Test
    fun editingASavedHefsekKeepsItsTimeUnlessItsDayIsPicked() {
        // A hefsek at 2 PM, then a sighting at 3 PM the same day: opened and its day confirmed, it stays put. Moved to
        // a named place nearby, it stays before the sighting.
        val hefsek = store.entries.add(EntryType.HEFSEK, Instant.parse("2026-11-24T19:00:00Z"), brooklyn)
        val sighting = store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-24T20:00:00Z"), brooklyn)
        model.entry.openEntry(hefsek.id)
        model.entry.pickDate(LocalDate(2026, 11, 24))
        assertEquals(hefsek.at, model.entry.draft?.at)
        model.entry.pickPlace(brooklyn.copy(label = "Home"))
        model.entry.pickDate(LocalDate(2026, 11, 24))
        assertTrue(assertNotNull(model.entry.draft).at < sighting.at)
        model.entry.cancel()
        // One saved after sunset shows the next day, as it counts; picking its own day puts it before sunset.
        val late = store.entries.add(EntryType.HEFSEK, Instant.parse("2026-11-26T23:30:00Z"), brooklyn)
        assertEquals(LocalDate(2026, 11, 27), model.calendar.entryDay(EntryType.HEFSEK, late.at, brooklyn))
        model.entry.openEntry(late.id)
        model.entry.pickDate(LocalDate(2026, 11, 26))
        assertTrue(assertNotNull(model.entry.draft).at < sunset(LocalDate(2026, 11, 26), brooklyn))
    }

    @Test
    fun aMikvahPressedInTheSevenDaysKeepsThePressTime() {
        // Day 3 in the afternoon: not last night, which would make her permitted days early.
        press(Action.MIKVAH, sampleSeparation(), LocalDate(2026, 12, 6))
        assertEquals(now, model.entry.draft?.at)
        model.entry.submit()
        assertFalse(permitted())
    }

    /** Permitted now: the round button is for a sighting again. */
    private fun permitted() = assertNotNull(model.calendar.today(now)).view.action == Action.SIGHTING

    /** With [history] in the store, she presses the button for [action] at [time] on [on]. */
    private fun press(
        action: Action,
        history: History,
        on: LocalDate,
        time: LocalTime = LocalTime(14, 0),
    ) {
        store.add(history)
        now = on.at(time.hour, time.minute)
        model.entry.press(action)
    }

    @Test
    fun aMikvahEnteredInTheDaytimeOfMikvahNightCountsFromNightfall() =
        tonightCountsFromNightfall(sampleSeparation(), LocalDate(2026, 12, 10))

    @Test
    fun soDoesOneEnteredInTheDaytimeOfAPostponedNight() =
        tonightCountsFromNightfall(postponedSeparation(), LocalDate(2027, 10, 11))

    private fun tonightCountsFromNightfall(
        history: History,
        night: LocalDate,
    ) {
        press(Action.MIKVAH, history, night)
        val draft = assertNotNull(model.entry.draft)
        assertEquals(night, model.calendar.entryDay(draft.type, draft.at, draft.place))
        assertFalse(draft.autoSave.running)
        model.entry.submit()
        assertCountsFromNightfall(night)
    }

    /** The mikvah of [night] is saved, and she is separated until its nightfall. */
    private fun assertCountsFromNightfall(night: LocalDate) {
        assertNull(model.entry.draft)
        assertFalse(permitted(), "still the day before the mikvah")
        now = nightfall(night) - 1.minutes
        assertFalse(permitted(), "a minute before nightfall")
        now = nightfall(night) + 1.minutes
        assertTrue(permitted(), "from nightfall")
    }

    /** On Friday Dec 11 at 2 PM, with no mikvah entered on mikvah night, Thursday; the screen asks which night it was. */
    private fun askedWhichNight(): Pair<LocalDate, LocalDate> {
        val (thursday, friday) = LocalDate(2026, 12, 10) to LocalDate(2026, 12, 11)
        press(Action.MIKVAH, sampleSeparation(), friday)
        assertAsks(Days(listOf(thursday, friday)))
        return thursday to friday
    }

    private fun assertAsks(asked: WhenWasIt) {
        val draft = assertNotNull(model.entry.draft)
        assertEquals(asked, draft.asked)
        assertFalse(draft.timeChosen || draft.autoSave.running)
    }

    @Test
    fun aMikvahEnteredByDayAfterMikvahNightIsSavedOnlyOnceSheSaysWhichNight() {
        val (lastNight) = askedWhichNight()
        model.entry.submit()
        model.leaveApp()
        assertNotNull(model.entry.draft, "neither Submit nor leaving the app saves it")
        model.entry.saveOn(lastNight)
        assertNull(model.entry.draft)
        assertTrue(permitted(), "she went last night")
    }

    @Test
    fun aMikvahOfTonightEnteredADayLateCountsFromNightfall() {
        val (_, tonight) = askedWhichNight()
        model.entry.saveOn(tonight)
        assertCountsFromNightfall(tonight)
    }

    @Test
    fun anotherNightCanBePickedWhileItAsks() {
        press(Action.MIKVAH, sampleSeparation(), LocalDate(2026, 12, 13))
        assertAsks(Days(listOf(LocalDate(2026, 12, 12), LocalDate(2026, 12, 13))))
        val mikvahNight = LocalDate(2026, 12, 10)
        model.entry.pickDate(mikvahNight)
        val picked = assertNotNull(model.entry.draft)
        assertTrue(picked.timeChosen && picked.asked == Known)
        assertEquals(model.calendar.usualTime(EntryType.MIKVAH, mikvahNight, brooklyn), picked.at)
        // It stays the night she picked through another type and another city.
        model.entry.pickType(EntryType.SIGHTING)
        model.entry.pickType(EntryType.MIKVAH)
        model.entry.pickPlace(jerusalem)
        val kept = assertNotNull(model.entry.draft)
        assertEquals(mikvahNight, model.calendar.entryDay(kept.type, kept.at, kept.place))
        assertEquals(Known, kept.asked)
    }

    @Test
    fun itAsksAfterSheChangedTheTimeOfAnotherTypeToo() {
        val nights = askedWhichNight().toList()
        model.entry.pickType(EntryType.SIGHTING)
        model.entry.pickClock(LocalTime(9, 0))
        model.entry.pickType(EntryType.MIKVAH)
        assertAsks(Days(nights))
    }

    @Test
    fun aCityWhereNightfallIsStillAheadStopsTheCountdown() {
        // 6:15 PM on mikvah night: night in Brooklyn, not yet in Miami.
        press(Action.MIKVAH, sampleSeparation(), LocalDate(2026, 12, 10), LocalTime(18, 15))
        assertTrue(assertNotNull(model.entry.draft).autoSave.running)
        model.locations.foundPlace(miami)
        val there = assertNotNull(model.entry.draft)
        assertFalse(there.autoSave.running)
        assertEquals(nightfall(LocalDate(2026, 12, 10), miami).wholeMillisUp(), there.at)
    }

    @Test
    fun beforeAPostponedNightOnlySheSavesAMikvah() {
        press(Action.MIKVAH, postponedSeparation(), LocalDate(2027, 10, 10), LocalTime(22, 0))
        val draft = assertNotNull(model.entry.draft)
        assertFalse(draft.autoSave.running)
        model.leaveApp()
        assertNotNull(model.entry.draft, "leaving the app does not save it")
    }

    @Test
    fun theButtonOpensTheMikvahAlreadyEnteredForTonight() {
        press(Action.MIKVAH, sampleSeparation(), LocalDate(2026, 12, 10))
        model.entry.submit()
        val entered = store.entries.active().last()

        fun assertOpen() =
            assertEquals(
                entered.id,
                model.entry.draft
                    ?.editing
                    ?.id,
            )
        model.entry.press(Action.MIKVAH)
        assertOpen()
        model.entry.cancel()
        // A new entry of another type made a mikvah gives way to it too.
        model.entry.press(Action.SIGHTING)
        model.entry.pickType(EntryType.MIKVAH)
        assertOpen()
        model.entry.deleteEditing()
        model.entry.press(Action.MIKVAH)
        assertNull(assertNotNull(model.entry.draft).editing)
    }

    @Test
    fun anotherTypeOnTheMikvahTheButtonOpenedIsANewEntry() {
        press(Action.MIKVAH, sampleSeparation(), LocalDate(2026, 12, 10))
        model.entry.submit()
        val before = store.entries.active()
        model.entry.press(Action.MIKVAH)
        model.entry.pickType(EntryType.SHAILAH)
        val shailah = assertNotNull(model.entry.draft)
        assertNull(shailah.editing)
        assertEquals(now, shailah.at)
        assertFalse(shailah.autoSave.running)
        // As on any new entry, a wrong tap hides no type, and what she wrote on the card stays.
        model.entry.pickType(EntryType.HEFSEK)
        assertTrue(EntryType.SHAILAH in assertNotNull(model.entry.draft).types)
        model.entry.pickType(EntryType.MIKVAH)
        model.entry.setNote("Synthetic")
        model.entry.pickPlace(jerusalem)
        model.entry.pickType(EntryType.SIGHTING)
        assertEquals("Synthetic" to jerusalem, assertNotNull(model.entry.draft).run { note to place })
        model.entry.cancel()
        model.entry.press(Action.MIKVAH)
        model.entry.pickType(EntryType.SHAILAH)
        // Mikvah again is the one entered, and from the day's list its type is changed, as any entry's.
        model.entry.pickType(EntryType.MIKVAH)
        val entered = assertNotNull(model.entry.draft?.editing)
        model.entry.pickType(EntryType.SHAILAH)
        model.entry.submit()
        val added = store.entries.active() - before.toSet()
        assertEquals(EntryType.SHAILAH, added.single().type)
        assertEquals(before.size + 1, store.entries.active().size)
        model.entry.openEntry(entered.id)
        model.entry.pickType(EntryType.SHAILAH)
        assertEquals(
            entered.id,
            model.entry.draft
                ?.editing
                ?.id,
        )
    }

    @Test
    fun withTonightsMikvahEnteredOneOfAnotherDayIsStillANewEntry() {
        press(Action.MIKVAH, sampleSeparation(), LocalDate(2026, 12, 10))
        model.entry.submit()
        val earlier = LocalDate(2026, 11, 12)
        model.entry.pressOn(earlier, Action.SIGHTING)
        model.entry.pickType(EntryType.MIKVAH)
        val draft = assertNotNull(model.entry.draft)
        assertNull(draft.editing)
        assertEquals(earlier, model.calendar.entryDay(draft.type, draft.at, draft.place))
    }

    @Test
    fun itAsksHoweverSheComesToAMikvah() {
        val nights = askedWhichNight().toList()
        // From another type and back; its own time is there in between.
        model.entry.pickType(EntryType.SIGHTING)
        assertEquals(now, assertNotNull(model.entry.draft).at)
        assertTrue(assertNotNull(model.entry.draft).timeChosen)
        model.entry.pickType(EntryType.MIKVAH)
        assertAsks(Days(nights))
        // In Jerusalem it is night already: tonight's, with nothing to ask.
        model.entry.pickPlace(jerusalem)
        val there = assertNotNull(model.entry.draft)
        assertTrue(there.timeChosen)
        assertEquals(nights.last(), model.calendar.entryDay(there.type, there.at, there.place))
    }

    @Test
    fun fromNightfallAMikvahCountsDownAsTonights() {
        press(Action.MIKVAH, sampleSeparation(), LocalDate(2026, 12, 11), LocalTime(18, 0))
        val draft = assertNotNull(model.entry.draft)
        assertTrue(draft.timeChosen && draft.autoSave.running)
        assertEquals(now, draft.at)
    }

    @Test
    fun aMikvahSavedAsLastNightsCanBeChangedToTonight() {
        val (lastNight, tonight) = askedWhichNight()
        model.entry.saveOn(lastNight)
        val saved = store.entries.active().last()
        // As if this entry were not there, tonight can be picked; with it there, no mikvah is due.
        assertEquals(listOf(lastNight, tonight), model.calendar.mikvahNights(brooklyn, changing = saved).offered)
        assertEquals(listOf(lastNight), model.calendar.mikvahNights(brooklyn, changing = null).offered)
        model.entry.openEntry(saved.id)
        model.entry.pickDate(tonight)
        model.entry.submit()
        assertFalse(permitted())
    }

    /** On Motzei Shabbos, Dec 5, she presses Hefsek [atHour], her sighting being of [sightedOn]. */
    private fun hefsekAfterShabbos(
        sightedOn: String,
        atHour: Int = 19,
    ) = press(
        Action.HEFSEK,
        History().apply { sighting("${sightedOn}T10:00") },
        LocalDate(2026, 12, 5),
        LocalTime(atHour, 0),
    )

    /** On Motzei Shabbos, Dec 12, while permitted, she presses Sighting; the screen asks whether it was now. */
    private fun askedNowOrEarlier() {
        press(Action.SIGHTING, sampleCycle(), LocalDate(2026, 12, 12), LocalTime(19, 0))
        assertAsks(NowOrEarlier)
    }

    /** The one hefsek saved is of [day], and mikvah night after it is on [mikvahNight]. */
    private fun assertHefsek(
        day: LocalDate,
        mikvahNight: LocalDate,
    ) {
        assertNull(model.entry.draft)
        val hefsek = store.entries.active().single { it.type == EntryType.HEFSEK }
        assertEquals(day, model.calendar.entryDay(hefsek.type, hefsek.at, hefsek.place))
        val status = assertNotNull(model.calendar.day(mikvahNight, now)).status
        assertIs<StatusLine.MikvahTonight>(status, "$status")
    }

    @Test
    fun aHefsekOfFridayEnteredAfterShabbosGivesFridaysMikvahNight() {
        val (friday, shabbos) = LocalDate(2026, 12, 4) to LocalDate(2026, 12, 5)
        hefsekAfterShabbos("2026-11-30")
        assertAsks(Days(listOf(friday, shabbos)))
        model.entry.saveOn(friday)
        assertHefsek(friday, mikvahNight = LocalDate(2026, 12, 11))
        store.entries.delete(model.waiting.id)
        model.entry.press(Action.HEFSEK)
        model.entry.saveOn(shabbos)
        assertHefsek(shabbos, mikvahNight = LocalDate(2026, 12, 12))
    }

    @Test
    fun withOneDayPossibleAHefsekCountsDownAsAlways() {
        hefsekAfterShabbos("2026-12-01")
        val draft = assertNotNull(model.entry.draft)
        assertEquals(Known, draft.asked)
        assertTrue(draft.autoSave.running)
        model.entry.submit()
        assertHefsek(LocalDate(2026, 12, 5), mikvahNight = LocalDate(2026, 12, 12))
    }

    @Test
    fun nowSavesAtThePress() {
        askedNowOrEarlier()
        val pressed = now
        now += 3.minutes
        model.entry.saveNow()
        assertNull(model.entry.draft)
        assertEquals(EntryType.SIGHTING to pressed, model.waiting.run { type to at })
    }

    @Test
    fun nothingSavesUntilSheAnswers() {
        askedNowOrEarlier()
        val before = store.entries.active()
        model.entry.submit()
        model.entry.tick(1.minutes)
        model.leaveApp()
        now += 1.hours
        model.returnToApp()
        assertAsks(NowOrEarlier)
        assertEquals(before, store.entries.active())
    }

    @Test
    fun anEarlierDayStillNeedsItsTime() {
        askedNowOrEarlier()
        val friday = LocalDate(2026, 12, 11)
        model.entry.pickDate(friday)
        val picked = assertNotNull(model.entry.draft)
        assertEquals(Known, picked.asked)
        assertFalse(picked.timeChosen)
        model.entry.pickClock(LocalTime(20, 0))
        model.entry.submit()
        assertEquals(friday.at(20), model.waiting.at)
    }

    @Test
    fun aTimeSheSetIsNotAskedOver() {
        askedNowOrEarlier()
        model.entry.pickClock(LocalTime(18, 30))
        model.entry.pickType(EntryType.SHAILAH)
        val draft = assertNotNull(model.entry.draft)
        assertEquals(Known, draft.asked)
        assertEquals(LocalDate(2026, 12, 12).at(18, 30), draft.at)
    }

    @Test
    fun aBedikahAfterSunsetOpensOnTheDayThatEnded() {
        val ended = LocalDate(2026, 12, 8)
        press(Action.SIGHTING, sampleSeparation(), LocalDate(2026, 12, 9), LocalTime(0, 30))
        model.entry.pickType(EntryType.BEDIKAH)
        assertAsks(TimeOf(ended))
        val draft = assertNotNull(model.entry.draft)
        assertEquals(ended, model.calendar.entryDay(draft.type, draft.at, draft.place))
        // Another type has the press again, and a city found meanwhile is still this entry's.
        model.entry.pickType(EntryType.SHAILAH)
        assertEquals(now, model.entry.draft?.at)
        model.entry.pickType(EntryType.BEDIKAH)
        model.locations.foundPlace(miami)
        assertAsks(TimeOf(ended))
        model.entry.pickClock(LocalTime(17, 0))
        model.entry.submit()
        assertEquals(ended.at(17, 0, miami) to miami, model.waiting.run { at to place })
    }

    @Test
    fun aDaySheHasStillToGiveATimeStaysHers() {
        askedNowOrEarlier()
        // Today, but earlier: neither another type nor another city asks again or takes the press.
        model.entry.pickDate(LocalDate(2026, 12, 12))
        model.entry.pickType(EntryType.SHAILAH)
        model.entry.pickPlace(losAngeles)
        val draft = assertNotNull(model.entry.draft)
        assertEquals(Known, draft.asked)
        assertFalse(draft.timeChosen)
        assertEquals(LocalDate(2026, 12, 12), model.calendar.entryDay(draft.type, draft.at, draft.place))
    }

    @Test
    fun theNextMorningItStillAsksAboutTheMomentOfThePress() {
        hefsekAfterShabbos("2026-11-30")
        val pressed = now
        now = LocalDate(2026, 12, 6).at(8)
        for (type in listOf(EntryType.SIGHTING, EntryType.SHAILAH, EntryType.BEDIKAH)) {
            model.entry.pickType(type)
            assertAsks(NowOrEarlier)
            assertEquals(pressed, model.entry.draft?.at, "$type")
        }
        model.entry.pickType(EntryType.HEFSEK)
        assertAsks(Days(listOf(LocalDate(2026, 12, 4), LocalDate(2026, 12, 5))))
    }

    @Test
    fun aCityPickedAfterMidnightLeavesThePressAsItWas() {
        press(Action.SIGHTING, sampleCycle(), LocalDate(2026, 12, 12), LocalTime(23, 50))
        val pressed = now
        now += 1.hours
        model.entry.pickPlace(miami)
        assertAsks(NowOrEarlier)
        model.entry.saveNow()
        assertEquals(pressed to miami, model.waiting.run { at to place })
    }

    @Test
    fun aBedikahPressedBeforeSunsetIsNotAskedAboutAfterIt() {
        // Pressed at 4:25 PM; Bedikah tapped at 4:33, after sunset.
        press(Action.SIGHTING, sampleSeparation(), LocalDate(2026, 12, 8), LocalTime(16, 25))
        val pressed = now
        now += 8.minutes
        model.entry.pickType(EntryType.BEDIKAH)
        val draft = assertNotNull(model.entry.draft)
        assertEquals(Known to pressed, draft.asked to draft.at)
    }

    @Test
    fun thePressIsNoTimeOfADayPickedWhileItAsked() {
        val friday = LocalDate(2026, 12, 4)
        hefsekAfterShabbos("2026-11-30")
        model.entry.pickDate(friday)
        model.entry.pickType(EntryType.SIGHTING)
        val sighting = assertNotNull(model.entry.draft)
        assertFalse(sighting.timeChosen)
        assertEquals(friday, model.calendar.entryDay(sighting.type, sighting.at, sighting.place))
        model.entry.cancel()
        // A time she set herself moves with the day.
        model.entry.press(Action.SIGHTING)
        model.entry.pickClock(LocalTime(18, 30))
        model.entry.pickType(EntryType.HEFSEK)
        model.entry.pickDate(friday)
        model.entry.pickType(EntryType.SIGHTING)
        val set = assertNotNull(model.entry.draft)
        assertTrue(set.timeChosen)
        assertEquals(friday.at(18, 30), set.at)
    }

    @Test
    fun aShailahAboutTodaysBedikahIsNotAskedAboutOnSundayMorning() {
        store.add(sampleSeparation())
        now = LocalDate(2026, 12, 6).at(9)
        model.bedikos.askAboutBedikah(model.bedikos.bedikahDays(now).last())
        val draft = assertNotNull(model.entry.draft)
        assertEquals(Known to now, draft.asked to draft.at)
        assertEquals(BedikahSlot.OfDay(1), draft.slot)
        assertTrue(draft.autoSave.running)
    }

    @Test
    fun aShailahOfTheWeekPageIsOfItsPressInAnyCityButAnotherTypeIsAskedAbout() {
        store.add(sampleSeparation())
        now = LocalDate(2026, 12, 6).at(9)
        val today = model.bedikos.bedikahDays(now).last()
        // As on a phone, no two looks at the clock are the same.
        clock.beforeRead = { clock.time += 1.milliseconds }
        model.bedikos.askAboutBedikah(today)
        val pressed = assertNotNull(model.entry.draft).openedAt
        for (change in listOf({}, { model.locations.foundPlace(jerusalem) }, { model.entry.pickPlace(miami) })) {
            change()
            assertEquals(Known to pressed, model.entry.draft?.run { asked to at })
        }
        model.entry.pickType(EntryType.SIGHTING)
        assertAsks(NowOrEarlier)
        model.entry.pickType(EntryType.SHAILAH)
        assertEquals(Known, model.entry.draft?.asked)
        model.entry.pickKind(ShailahKind.SPOTTING)
        assertAsks(NowOrEarlier)
    }

    @Test
    fun aShailahAboutABedikahAfterSunsetIsOfTheDayThatEndedHoweverSheComesToIt() {
        val ended = LocalDate(2026, 12, 8)
        press(Action.SIGHTING, sampleSeparation(), LocalDate(2026, 12, 9), LocalTime(0, 30))
        model.entry.pickType(EntryType.SHAILAH)
        assertEquals(Known, model.entry.draft?.asked)
        model.entry.pickKind(ShailahKind.BEDIKAH)
        assertAsks(TimeOf(ended))
        // About a spot, or a sighting, it is of the press again.
        model.entry.pickKind(ShailahKind.SPOTTING)
        assertEquals(Known to now, model.entry.draft?.run { asked to at })
        model.entry.pickKind(ShailahKind.BEDIKAH)
        model.entry.pickType(EntryType.SIGHTING)
        assertEquals(Known to now, model.entry.draft?.run { asked to at })
        model.entry.pickType(EntryType.SHAILAH)
        assertAsks(TimeOf(ended))
        model.entry.pickClock(LocalTime(9, 0))
        model.entry.submit()
        assertEquals(ended.at(9) to BedikahSlot.OfDay(1), model.waiting.run { at to bedikahSlot })
    }

    @Test
    fun aSavedShailahIsNotAskedAboutOnceItIsOfABedikah() {
        store.add(sampleSeparation())
        now = LocalDate(2026, 12, 8).at(21)
        model.entry.openEntry(store.entries.add(EntryType.SHAILAH, now, brooklyn, kind = ShailahKind.SPOTTING).id)
        model.entry.pickKind(ShailahKind.BEDIKAH)
        assertEquals(Known to now, model.entry.draft?.run { asked to at })
    }

    @Test
    fun theDayCardsButtonAsksOnTheDayInProgressAndNotOnAnEarlierOne() {
        val shabbos = LocalDate(2026, 12, 12)
        store.add(sampleCycle())
        now = shabbos.at(19)
        model.entry.pressOn(shabbos, Action.SIGHTING)
        assertAsks(NowOrEarlier)
        model.entry.cancel()
        model.entry.pressOn(shabbos.plusDays(-1), Action.SIGHTING)
        assertEquals(Known to false, model.entry.draft?.run { asked to timeChosen })
    }

    @Test
    fun theQuestionFollowsThePlace() {
        val days = Days(listOf(LocalDate(2026, 12, 4), LocalDate(2026, 12, 5)))
        hefsekAfterShabbos("2026-11-30", atHour = 18)
        assertAsks(days)
        // 3 PM there, still Shabbos.
        model.locations.foundPlace(losAngeles)
        val there = assertNotNull(model.entry.draft)
        assertEquals(losAngeles to Known, there.place to there.asked)
        model.entry.pickPlace(brooklyn)
        assertAsks(days)
        // A day she picked herself is not asked about again.
        model.entry.pickDate(LocalDate(2026, 12, 5))
        model.entry.pickPlace(brooklyn.copy(label = "Home"))
        assertEquals(Known, model.entry.draft?.asked)
    }

    @Test
    fun onSundayAfterMiddayAndOnAWeekdayNothingIsAsked() {
        store.add(sampleCycle())
        for (day in listOf(13, 15)) {
            now = LocalDate(2026, 12, day).at(14)
            for (action in Action.entries) {
                model.entry.press(action)
                val draft = assertNotNull(model.entry.draft)
                assertEquals(Known, draft.asked, "$action")
                assertTrue(draft.autoSave.running, "$action")
                model.entry.cancel()
            }
            model.entry.press(Action.SIGHTING)
            model.entry.showMore()
            for (type in assertNotNull(model.entry.draft).types) {
                model.entry.pickType(type)
                val draft = assertNotNull(model.entry.draft)
                assertEquals(Known, draft.asked, "$type")
                // Any change of the type stops the countdown, so there is none to compare.
                assertTrue(draft.timeChosen, "$type")
            }
            model.entry.cancel()
        }
    }

    @Test
    fun aSavedEntryCanBeChangedOrDeletedAndBroughtBack() {
        afterMidday()
        model.entry.press(Action.SIGHTING)
        model.entry.submit()
        val id =
            store.entries
                .active()
                .single()
                .id

        // Opened again: no countdown, and Save overwrites the same row.
        model.entry.openEntry(id)
        val draft = assertNotNull(model.entry.draft)
        assertEquals(id, draft.editing?.id)
        assertNull(draft.autoSave.total)
        model.entry.pickClock(LocalTime(9, 0))
        model.entry.submit()
        assertNull(model.entry.draft)
        assertEquals(Instant.parse("2026-11-29T14:00:00Z"), store.entries.get(id)?.at)
        assertEquals(1, store.entries.active().size)

        // Deleted; Recently deleted brings it back.
        model.entry.openEntry(id)
        model.entry.deleteEditing()
        assertTrue(store.entries.active().isEmpty())
        assertEquals(listOf(id), model.records.recentlyDeleted().map { it.id })
        model.records.restore(id)
        assertEquals(1, store.entries.active().size)
    }

    @Test
    fun withNoPlaceNoEntryOpens() {
        val model = AppModel(freshStore(clock), platform, clock)
        model.entry.press(Action.SIGHTING)
        assertNull(model.entry.draft)
    }

    @Test
    fun autoSaveOffMeansSubmitOnly() {
        afterMidday()
        store.settings.put(PhoneValue.AUTO_SAVE_SECONDS, JsonPrimitive(0))
        model.entry.press(Action.SIGHTING)
        assertNull(
            model.entry.draft
                ?.autoSave
                ?.total,
        )
        model.leaveApp()
        assertNotNull(model.entry.draft)
    }

    @Test
    fun theTodayScreenFollowsTheEntries() {
        afterMidday()
        assertEquals(
            Action.SIGHTING,
            model.calendar
                .today(now)
                ?.view
                ?.action,
        )
        model.entry.press(Action.SIGHTING)
        model.entry.submit()
        assertEquals(
            Action.HEFSEK,
            model.calendar
                .today(now)
                ?.view
                ?.action,
        )
    }

    @Test
    fun beforeASunsetAfterMidnightATickIsSavedNowForTheDayGoingOut() {
        val history = lateSunsetSeparation()
        store.add(history)
        model.locations.chooseDefaultPlace(history.place)
        now = history.at("2026-06-17T00:30")
        model.bedikos.tapBedikah(todayTicks().first())
        assertEquals(now, model.waiting.at)
        assertEquals(TickState.DONE, todayTicks().first().state)

        fun day(day: Int) = assertNotNull(model.calendar.day(LocalDate(2026, 6, day), now))
        assertEquals(TickState.DONE, day(16).bedikos.first().state)
        // The calendar's date has a card, but its button and bedikos wait until its day begins.
        assertFalse(day(16).isFuture)
        assertTrue(day(17).isFuture)
        val week = model.bedikos.bedikahDays(now).single()
        assertFalse(week.isToday, "an entry made now is of the calendar's date")
        model.bedikos.tapBedikah(week.ticks.last(), week.date)
        assertEquals(now, model.waiting.at)
        assertTrue(todayTicks().all { it.state == TickState.DONE })
        val month = assertNotNull(model.calendar.month(LocalDate(2026, 6, 1)..LocalDate(2026, 6, 30), now))
        assertEquals(
            LocalDate(2026, 6, 16),
            month.weeks
                .flatten()
                .single { it.isToday }
                .date,
        )
        // On the entry screen the day beside its time is the calendar's, and stays the one picked.
        model.entry.openEntry(model.waiting.id)
        model.entry.pickClock(LocalTime(0, 20))
        assertEquals(history.at("2026-06-17T00:20"), model.entry.draft?.at)
        model.entry.pickDate(LocalDate(2026, 6, 18))
        assertEquals(history.at("2026-06-18T00:20"), model.entry.draft?.at)
        model.entry.cancel()
        // The button on the card of the day going out is Today's: it counts down.
        model.entry.pressOn(LocalDate(2026, 6, 16), Action.SIGHTING)
        assertEquals(now, model.entry.draft?.at)
    }

    @Test
    fun twoBedikosAfterAnOnahAreTwoTicksTakenInTurn() {
        // Under R. Mordechai Eliyahu, onah beinonis on Dec 28 calls for a bedikah at its start and at its end.
        model.settings.choosePreset(PresetId.MORDECHAI_ELIYAHU)
        store.add(sampleCycle())
        now = Instant.parse("2026-12-29T03:00:00Z")
        assertEquals(List(2) { BedikahSlot.AfterOnah }, todayTicks().map { it.slot })
        model.bedikos.tapBedikah(todayTicks().first())
        assertEquals(listOf(TickState.DONE, TickState.OPEN), todayTicks().map { it.state })
        model.bedikos.tapBedikah(todayTicks().last())
        assertTrue(todayTicks().none { it.slot == BedikahSlot.AfterOnah })
    }

    @Test
    fun aBedikahAloneIsCheckedOffInItsOnah() {
        // Under R. Mordechai Eliyahu, blood on a bedikah on 10 Shevat, 10 Adar I and 10 Adar II asks for one on 10 Nissan.
        model.settings.choosePreset(PresetId.MORDECHAI_ELIYAHU)
        val history = findings(tenthsFromShevat(3))
        store.add(history)
        now = history.at("2027-04-17T10:00")

        fun lines() = assertNotNull(model.calendar.today(now)).view.lines
        assertTrue(StatusLine.BedikahFirst in lines())
        val texts = textsDrawn { TodayShot(assertNotNull(model.calendar.today(now))) }
        assertTrue(texts.containsAll(listOf("Permitted", "after a clean bedikah", "During onah")), "$texts")
        assertTrue(texts.none { "more day" in it }, "$texts")
        model.bedikos.tapBedikah(todayTicks().single())
        assertTrue(StatusLine.BedikahFirst !in lines() && todayTicks().isEmpty())
    }

    /** Synthetic, under R. Mordechai Eliyahu: day 7 is 15 January 2027, with bedikos on days 1 and 3 alone. */
    private fun daySevenMissed() {
        model.settings.choosePreset(PresetId.MORDECHAI_ELIYAHU)
        store.add(sevenDaysCheckedOn("2027-01-09", "2027-01-11"))
        now = brooklyn.at("2027-01-15T20:00")
    }

    private val offeredBeforeMikvah = listOf(BedikahSlot.BeforeMikvah, BedikahSlot.AfterOnah)

    private fun slotsAndSlot() = assertNotNull(model.entry.draft).run { slots to slot }

    /** A new entry of [type] on the entry screen, about a bedikah. */
    private fun enterAboutABedikah(type: EntryType) {
        model.entry.press(Action.MIKVAH)
        model.entry.pickType(type)
        if (type == EntryType.SHAILAH) model.entry.pickKind(ShailahKind.BEDIKAH)
    }

    @Test
    fun aLastDayMissedIsMadeUpByOneBedikahBeforeTheMikvahSavedAsOfNow() {
        daySevenMissed()
        val open = BedikahTick(BedikahSlot.BeforeMikvah, TickState.OPEN)
        // The day after it too, when it is no day of the seven.
        listOf("2027-01-16T10:00", "2027-01-15T20:00").forEach { at ->
            now = brooklyn.at(at)
            assertEquals(listOf(open), todayTicks(), at)
        }
        val texts = textsDrawn { TodayShot(assertNotNull(model.calendar.today(now))) }
        assertTrue("Before the mikvah" in texts && texts.none { it.startsWith("Day 7") }, "$texts")
        // On the entry screen it is a bedikah of now too, with no time of day 7 to give.
        enterAboutABedikah(EntryType.BEDIKAH)
        assertEquals(now to WhenWasIt.Known, assertNotNull(model.entry.draft).run { at to asked })
        assertEquals(offeredBeforeMikvah to null, slotsAndSlot())
        // Moved to day 7 itself, it is one of that day's again.
        model.entry.pickSlot(BedikahSlot.BeforeMikvah)
        model.entry.pickClock(LocalTime(10, 0))
        assertEquals(DAY_SLOTS + BedikahSlot.AfterOnah to null, slotsAndSlot())
        model.entry.cancel()
        model.bedikos.tapBedikah(open)
        val made = todayTicks().single()
        assertEquals(TickState.DONE, made.state)
        assertEquals(now to BedikahSlot.BeforeMikvah, assertNotNull(made.entry).run { at to bedikahSlot })
        assertTrue(todayLines().none { it is StatusLine.BedikahMissing })
        // Once is enough: Done again saves nothing.
        val saved = store.entries.active()
        model.bedikos.checkOff(BedikahSlot.BeforeMikvah)
        assertEquals(saved, store.entries.active())
    }

    @Test
    fun theBedikahBeforeTheMikvahShowsUntilTheEndOfTheDayAfterAndAShailahCanBeAboutIt() {
        daySevenMissed()
        model.bedikos.checkOff(BedikahSlot.BeforeMikvah)
        listOf("2027-01-15T21:00", "2027-01-16T01:00", "2027-01-16T10:00").forEach { at ->
            now = brooklyn.at(at)
            assertEquals(TickState.DONE, todayTicks().single().state, at)
            enterAboutABedikah(EntryType.SHAILAH)
            assertEquals(offeredBeforeMikvah to null, slotsAndSlot(), at)
            model.entry.cancel()
        }
        now = brooklyn.at("2027-01-16T20:00")
        assertEquals(emptyList(), todayTicks())
    }

    @Test
    fun oneMadeInAnotherSlotMakesUpForDaySevenAndTheNextIsSavedOnlyInASlotThePageOffers() {
        daySevenMissed()
        store.entries.add(EntryType.BEDIKAH, now, brooklyn, slot = BedikahSlot.AfterOnah)
        now = brooklyn.at("2027-01-15T21:00")
        enterAboutABedikah(EntryType.BEDIKAH)
        model.entry.submit()
        assertEquals(EntryType.BEDIKAH to null, model.waiting.run { type to bedikahSlot })
        now = brooklyn.at("2027-01-16T10:00")
        assertEquals(emptyList(), todayTicks())
    }

    @Test
    fun aSavedBedikahMovedToAnotherTimeShowsTheSlotItStaysSavedIn() {
        daySevenMissed()
        listOf(BedikahSlot.BeforeMikvah, BedikahSlot.AfterOnah).forEach { slot ->
            val saved = store.entries.add(EntryType.BEDIKAH, now, brooklyn, slot = slot)
            model.entry.openEntry(saved.id)
            assertEquals(offeredBeforeMikvah to slot, slotsAndSlot())
            val chips = textsDrawn { EntryShot(model) }
            assertTrue("Before the mikvah" in chips && "Morning" !in chips, "$chips")
            model.entry.pickSlot(BedikahSlot.BeforeMikvah)
            model.entry.pickClock(LocalTime(10, 0))
            assertEquals((DAY_SLOTS + BedikahSlot.AfterOnah + slot).distinct() to slot, slotsAndSlot())
            model.entry.cancel()
            store.entries.delete(saved.id)
        }
    }

    @Test
    fun stoppedNursingIsOfferedAfterABirthUnderROvadiaYosef() {
        store.entries.add(EntryType.BIRTH, Instant.parse("2026-11-20T15:00:00Z"), brooklyn)

        fun offered(): Boolean {
            model.entry.press(Action.SIGHTING)
            model.entry.showMore()
            return (EntryType.STOPPED_NURSING in assertNotNull(model.entry.draft).types).also { model.entry.cancel() }
        }
        assertFalse(offered())
        model.settings.choosePreset(PresetId.OVADIA_YOSEF)
        assertTrue(offered())
        store.entries.add(EntryType.STOPPED_NURSING, Instant.parse("2026-11-25T15:00:00Z"), brooklyn)
        assertFalse(offered())
    }

    @Test
    fun onANewPhoneNothingIsAskedAboutADayWithNoBedikahAndNothingShown() {
        // Synthetic: the seven days from Friday 4 December 2026 under Chassidish, nothing recorded, nothing ticked.
        val phone = freshStore(clock)
        val fresh = AppModel(phone, platform, clock).pastFirstRun()
        phone.add(sampleSeparation())
        now = Instant.parse("2026-12-08T15:00:00Z")
        val today = assertNotNull(fresh.calendar.today(now))
        assertTrue(today.view.lines.none { it is StatusLine.BedikahMissing }, "${today.view.lines}")
        assertTrue(today.ticks.isEmpty())
        assertFalse(today.inSevenDays, "no link to the week")
    }

    @Test
    fun onlyTheBedikosSheIsRemindedOfAreCheckedOffAndHerYesFillsOne() {
        // Synthetic: the seven days from Friday 4 December 2026; on Sunday, day 3, only its bedikah before sunset.
        store.add(sampleSeparation())
        val third = BedikahPlan.NONE.keeping(3, BedikahTime.BEFORE_SUNSET, true)
        model.settings.remindOfBedikos(third)
        now = Instant.parse("2026-12-06T15:00:00Z")
        assertEquals(listOf(BedikahSlot.OfDay(2)), todayTicks().map { it.slot })
        // Day 1, before sunset only and with none recorded: her yes fills that one.
        model.settings.remindOfBedikos(third.keeping(1, BedikahTime.BEFORE_SUNSET, true))
        model.bedikos.answerMissingBedikah(LocalDate(2026, 12, 4), checked = true)
        assertEquals(
            listOf(TickState.DONE),
            model
                .bedikos
                .bedikahDays(now)
                .first()
                .ticks
                .map { it.state },
        )
        model.settings.remindOfBedikos(BedikahPlan.NONE)
        assertTrue(todayTicks().isEmpty())
    }

    @Test
    fun bedikosAreCheckedOffFromTodayAndTheWeek() {
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-06T15:00:00Z")
        val ticks = todayTicks()
        assertEquals(listOf(BedikahSlot.OfDay(1), BedikahSlot.OfDay(2)), ticks.map { it.slot })
        assertTrue(ticks.all { it.state == TickState.OPEN })

        // A tap on today's morning tick checks it off at once.
        model.bedikos.tapBedikah(ticks.first())
        val saved = model.waiting
        model.saves.confirmed()
        assertEquals(BedikahSlot.OfDay(1), saved.bedikahSlot)
        assertEquals(now, saved.at)

        assertEquals(TickState.DONE, todayTicks().first().state)

        // A missed afternoon bedikah of the first day, filled in from the week, goes before that day's sunset.
        val week = model.bedikos.bedikahDays(now)
        assertEquals(listOf(1, 2, 3), week.map { it.number })
        model.bedikos.tapBedikah(week.first().ticks[1], week.first().date)
        val missed = model.waiting
        assertTrue(missed.at in Instant.parse("2026-12-04T20:00:00Z")..Instant.parse("2026-12-04T22:00:00Z"))
        val firstDay = model.bedikos.bedikahDays(now).first()
        assertEquals(TickState.DONE, firstDay.ticks[1].state)

        // A shailah about the first day's bedikah opens with that day's open one picked, at its usual time, and
        // waits for Save rather than counting down.
        model.bedikos.askAboutBedikah(model.bedikos.bedikahDays(now).first())
        val ask = assertNotNull(model.entry.draft)
        assertEquals(ShailahKind.BEDIKAH, ask.kind)
        assertEquals(BedikahSlot.OfDay(1), ask.slot)
        assertEquals(LocalDate(2026, 12, 4), ask.at.toLocalDateTime(brooklyn.timeZone).date)
        assertNull(ask.autoSave.total)
        model.entry.cancel()
        // With none of the day's bedikos open, it is that day's with the time still to choose.
        model.bedikos.checkOff(BedikahSlot.OfDay(1), LocalDate(2026, 12, 4))
        model.bedikos.askAboutBedikah(model.bedikos.bedikahDays(now).first())
        val none = assertNotNull(model.entry.draft)
        assertNull(none.slot)
        assertFalse(none.timeChosen)
        assertEquals(LocalDate(2026, 12, 4), none.at.toLocalDateTime(brooklyn.timeZone).date)
        model.entry.cancel()

        // Once is enough: Done on a reminder for a bedikah already checked off saves nothing.
        val count = store.entries.active().size
        model.bedikos.checkOff(BedikahSlot.OfDay(1), LocalDate(2026, 12, 6))
        assertEquals(count, store.entries.active().size)

        // Reminded of another day only, today shows the one she recorded, and none still to do.
        store.settings.saveBedikahPlan(BedikahPlan.NONE.keeping(7, BedikahTime.MORNING, true))
        assertEquals(listOf(BedikahSlot.OfDay(1)), todayTicks().map { it.slot })
        assertTrue(
            model.bedikos
                .bedikahDays(now)
                .flatMap { it.ticks }
                .none { it.state == TickState.OPEN },
        )
        // With reminders off, none is shown.
        model.settings.remindOfBedikos(BedikahPlan.NONE)
        assertTrue(todayTicks().isEmpty())
    }

    @Test
    fun onlyATimeSheSetAfterSunsetIsMarkedAndThatEverywhere() {
        store.add(sampleSeparation())
        // Sunday 6 December in Brooklyn: the afternoon bedikah at 3 PM, before sunset, has no hint.
        now = Instant.parse("2026-12-06T20:00:00Z")
        model.bedikos.tapBedikah(todayTicks()[1])
        model.saves.confirmed()
        // The morning one ticked at 6 PM, after sunset: saved at its usual time that day, with no hint.
        now = Instant.parse("2026-12-06T23:00:00Z")
        model.bedikos.tapBedikah(todayTicks()[0])
        assertEquals(LocalDate(2026, 12, 6).at(9), model.waiting.at)

        fun assertMarked(vararg marks: Boolean) {
            val week = model.bedikos.bedikahDays(now).last()
            for (ticks in listOf(todayTicks(), week.ticks, card(6))) {
                assertEquals(marks.toList(), ticks.map { it.fact?.timing?.tooLate == true })
                assertTrue(ticks.all { it.state == TickState.DONE })
            }
        }
        assertMarked(false, false)
        // Its time set to 6 PM by her: that is when it was, with the quiet hint.
        model.entry.openEntry(model.waiting.id)
        model.entry.pickClock(LocalTime(18, 0))
        model.entry.submit()
        assertMarked(true, false)
    }

    @Test
    fun doneOnAReminderAfterSunsetIsSavedInItsTimeThatDay() {
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-06T23:00:00Z")
        val sunday = LocalDate(2026, 12, 6)
        model.bedikos.checkOff(BedikahSlot.OfDay(2), sunday)
        assertTrue(model.waiting.at < model.calendar.sunset(sunday, brooklyn))
        assertEquals(listOf(TickState.OPEN, TickState.DONE), card(6).map { it.state })
    }

    @Test
    fun aBedikahThatStillCountsAfterSunsetIsSavedAtItsOwnTime() {
        // Synthetic: ten minutes after the sunset of Tuesday Dec 8, day 5, which both Sephardi presets still count.
        store.add(sampleSeparation())
        val tuesday = LocalDate(2026, 12, 8)
        now = model.calendar.sunset(tuesday, brooklyn) + 10.minutes
        for (preset in listOf(PresetId.SHULCHAN_ARUCH, PresetId.OVADIA_YOSEF)) {
            model.settings.choosePreset(preset)
            // The count line is of Wednesday already, so Today says which day the bedikos are of.
            assertEquals(tuesday, assertNotNull(model.calendar.today(now)).endedDay?.date, preset.key)
            model.bedikos.checkOff(BedikahSlot.OfDay(2), tuesday)
            assertEquals(now, model.waiting.at, preset.key)
            store.entries.delete(model.waiting.id)
            model.bedikos.askAboutBedikah(model.bedikos.bedikahDays(now).last())
            assertEquals(Known to now, model.entry.draft?.run { asked to at }, preset.key)
            model.entry.cancel()
            model.entry.press(Action.SIGHTING)
            model.entry.pickType(EntryType.BEDIKAH)
            assertEquals(Known to now, model.entry.draft?.run { asked to at }, preset.key)
            model.entry.cancel()
        }
    }

    @Test
    fun aBedikahCheckedOffAtNightMovesNothingInAnyPreset() {
        // Synthetic: day 1 is Monday Dec 7 and day 7 Sunday Dec 13.
        val separated = sampleSeparation("2026-12-06T15:00")
        for (preset in PresetId.entries - PresetId.CUSTOM) {
            for (day in listOf(7, 13).map { LocalDate(2026, 12, it) }) {
                for (after in listOf(21.hours, 24.5.hours)) assertMovesNothing(separated, preset, day, after)
            }
        }
    }

    /** With [separated] under [preset], a bedikah of [day] tapped on Today, [after] its midnight, is saved in its time. */
    private fun assertMovesNothing(
        separated: History,
        preset: PresetId,
        day: LocalDate,
        after: Duration,
    ) {
        val store = freshStore(clock).also { it.settings.saveBedikahPlan(EVERY_BEDIKAH) }
        val model = AppModel(store, platform, clock).also { it.locations.chooseDefaultPlace(brooklyn) }
        model.settings.choosePreset(preset)
        store.add(separated)

        fun mikvahNight() = store.mikvahNightStart(model.settings.halachic(), brooklyn, now)
        // Day 1's own is checked off in its time.
        if (day != LocalDate(2026, 12, 7)) {
            store.entries.add(EntryType.BEDIKAH, separated.at("2026-12-07T10:00"), brooklyn)
        }
        now = separated.at("${day}T00:00") + after
        val night = mikvahNight()
        model.bedikos.tapBedikah(assertNotNull(model.calendar.today(now)).ticks.first())
        assertEquals(night, mikvahNight(), "$preset, $day after $after")
        assertEquals(separated.at("${day}T09:00"), model.waiting.at, "$preset, $day after $after")
    }

    @Test
    fun afterMidnightTheBedikosAreStillOfTheDayThatEnded() {
        // Synthetic: 12:30 AM on Wednesday Dec 9, day 6, before its bedikah may begin.
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-09T05:30:00Z")
        val tuesday = LocalDate(2026, 12, 8)
        val shown = model.bedikos.bedikahDays(now).last()
        assertEquals(tuesday to false, shown.date to shown.isToday)
        // A shailah about one is of its time that day, and waits for Save.
        model.bedikos.askAboutBedikah(shown)
        val ask = assertNotNull(model.entry.draft)
        assertEquals(tuesday.at(9), ask.at)
        assertNull(ask.autoSave.total)
        model.entry.cancel()
        model.bedikos.tapBedikah(todayTicks().first())
        assertEquals(listOf(TickState.DONE, TickState.OPEN), card(8).map { it.state })
        // Wednesday's own card is today's, but its bedikos wait.
        val wednesday = assertNotNull(model.calendar.day(LocalDate(2026, 12, 9), now))
        assertFalse(wednesday.isFuture)
        assertTrue(wednesday.bedikosAhead)
        now = Instant.parse("2026-12-09T13:00:00Z")
        assertFalse(assertNotNull(model.calendar.day(LocalDate(2026, 12, 9), now)).bedikosAhead)
    }

    @Test
    fun fromSunsetUntilTheNextMayBeginTheBedikosOnTodaySayWhichDayTheyAreOf() {
        store.add(sampleSeparation())
        val (tuesday, wednesday) = (8..9).map { LocalDate(2026, 12, it) }

        fun ended(at: Instant) = assertNotNull(model.calendar.today(at)).endedDay?.run { date to day }
        assertNull(ended(tuesday.at(15)))
        for (at in listOf(tuesday.at(21), wednesday.at(0, 30))) assertEquals(tuesday to 5, ended(at))
        assertNull(ended(wednesday.at(8)))
    }

    @Test
    fun aBedikahEnteredBeforeItsDayMayBeginFillsThatDaysMorning() {
        // Synthetic: 5 AM on Wednesday Dec 9, day 6, before dawn: too early, and shown so on that day.
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-09T10:00:00Z")
        model.bedikos.tapBedikah(todayTicks().first())
        model.saves.confirmed()
        model.entry.press(Action.SIGHTING)
        model.entry.pickType(EntryType.BEDIKAH)
        // It asks for a time on the day that ended; she says it was this morning.
        model.entry.pickDate(LocalDate(2026, 12, 9))
        model.entry.pickClock(LocalTime(5, 0))
        model.entry.submit()
        assertEquals(BedikahSlot.OfDay(1), model.waiting.bedikahSlot)
        assertNotNull(
            card(9)
                .first()
                .fact
                ?.timing
                ?.tooEarly,
        )
    }

    @Test
    fun aBedikahEnteredOnceTheSevenDaysEndedTakesNoPlaceInTheDay() {
        // An hour after what ended them: the mikvah of Thursday Dec 10, day 7, or a sighting on Tuesday evening, day 5.
        val sightedAgain = sampleSeparation().apply { sighting("2026-12-08T20:00") }
        for ((history, day) in listOf(sampleCycle() to 10, sightedAgain to 8)) {
            store.entries.active().forEach { store.entries.delete(it.id) }
            press(Action.SIGHTING, history, LocalDate(2026, 12, day), LocalTime(21, 0))
            model.entry.pickType(EntryType.BEDIKAH)
            model.entry.submit()
            assertNull(model.waiting.bedikahSlot, "$day")
            model.saves.confirmed()
        }
    }

    @Test
    fun theHefsekDayHasNoTicksAndABedikahFromTheEntryScreenFindsItsPlace() {
        store.add(sampleSeparation())
        // The afternoon of the hefsek, Dec 3, is not one of the seven days.
        now = Instant.parse("2026-12-03T21:00:00Z")
        assertTrue(todayTicks().isEmpty())
        assertTrue(model.bedikos.bedikahDays(now).isEmpty())

        // On day 1, a bedikah saved from the entry screen with no slot picked fills the morning.
        now = Instant.parse("2026-12-04T15:00:00Z")
        model.entry.press(Action.SIGHTING)
        model.entry.pickType(EntryType.BEDIKAH)
        model.entry.submit()
        val saved = store.entries.active().single { it.type == EntryType.BEDIKAH }
        assertEquals(BedikahSlot.OfDay(1), saved.bedikahSlot)
    }

    @Test
    fun noBedikosToCheckOffOnceTheMikvahIsRecorded() {
        store.add(sampleSeparation())
        // Mikvah night is Thursday Dec 10, day 7. Before nightfall that day's bedikos are still there to check off.
        now = Instant.parse("2026-12-10T20:00:00Z")
        assertEquals(2, todayTicks().size)
        // Back from the mikvah at 8 PM, still the civil date of day 7: permitted, with nothing left to check off.
        store.entries.add(EntryType.MIKVAH, Instant.parse("2026-12-11T01:00:00Z"), brooklyn)
        now = Instant.parse("2026-12-11T01:30:00Z")
        assertTrue(todayTicks().isEmpty())
        assertTrue(model.bedikos.bedikahDays(now).isEmpty())
        // Day 7's own card keeps its bedikos, as a record.
        assertEquals(2, card(10).size)
    }

    @Test
    fun aMikvahRecordedEarlyKeepsTheSevenDaysBedikos() {
        store.add(sampleSeparation())
        // Saved at 8 PM on Sunday Dec 6, day 3: before mikvah night it does not count, so the bedikos go on.
        store.entries.add(EntryType.MIKVAH, Instant.parse("2026-12-07T01:00:00Z"), brooklyn)
        now = Instant.parse("2026-12-08T15:00:00Z")
        assertTrue(todayTicks().isNotEmpty())
        assertEquals(listOf(2, 2, 2), listOf(card(6), card(7), card(8)).map { it.size })
    }

    @Test
    fun aMikvahAfterMidnightEndsTheSevenDaysOnMikvahNight() {
        store.add(sampleSeparation())
        // Saved at 12:30 AM on Friday Dec 11: still mikvah night after day 7, Thursday Dec 10.
        store.entries.add(EntryType.MIKVAH, Instant.parse("2026-12-11T05:30:00Z"), brooklyn)
        now = Instant.parse("2026-12-12T15:00:00Z")
        assertTrue(model.bedikos.bedikahDays(now).isEmpty())
        assertEquals(listOf(2, 0), listOf(card(10), card(11)).map { it.size })
    }

    @Test
    fun aShailahAboutABedikahHoldsItsTickUntilAnswered() {
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-05T15:00:00Z")
        val shailah =
            store.entries.add(EntryType.SHAILAH, now, brooklyn, kind = ShailahKind.BEDIKAH, slot = BedikahSlot.OfDay(1))
        val tick = todayTicks().first()
        assertEquals(TickState.QUESTION, tick.state)
        // Tapped, it opens the shailah on the entry screen.
        model.bedikos.tapBedikah(tick)
        assertEquals(
            shailah.id,
            model.entry.draft
                ?.editing
                ?.id,
        )
        model.entry.cancel()
        store.entries.edit(shailah.id, outcome = ShailahOutcome.CONTINUE)
        assertEquals(TickState.DONE, todayTicks().first().state)
    }

    /** A sighting and a hefsek, so the seven days are running from Dec 4. */
    @Test
    fun aPendingShailahOpensOnTheEntryScreenToAnswerChangeOrDelete() {
        store.add(sampleSeparation())
        val shailah =
            store.entries.add(
                EntryType.SHAILAH,
                Instant.parse("2026-12-05T15:00:00Z"),
                brooklyn,
                kind = ShailahKind.SPOTTING,
            )
        now = Instant.parse("2026-12-05T16:00:00Z")
        assertEquals(
            Action.MIKVAH,
            model.calendar
                .today(now)
                ?.view
                ?.action,
        )

        // Today's line opens the list even with one open; its row opens on the entry screen, as any saved entry:
        // no countdown, and only Save saves.
        model.pages.openShailahList()
        assertEquals(Page.ShailahList, model.pages.stack.last())
        model.entry.openEntry(shailah.id)
        val draft = assertNotNull(model.entry.draft)
        assertEquals(shailah.id, draft.editing?.id)
        assertNull(draft.autoSave.total)
        model.entry.pickOutcome(ShailahOutcome.NIDDAH)
        model.entry.pickClock(LocalTime(9, 30))
        model.entry.setNote("Rabbi K.")
        model.leaveApp()
        assertEquals(ShailahOutcome.PENDING, store.entries.get(shailah.id)?.shailahOutcome)
        model.returnToApp()
        model.entry.submit()
        assertNull(model.entry.draft)
        val saved = assertNotNull(store.entries.get(shailah.id))
        assertEquals(ShailahOutcome.NIDDAH, saved.shailahOutcome)
        assertEquals("Rabbi K.", saved.note)
        assertEquals(LocalTime(9, 30), saved.at.toLocalDateTime(brooklyn.timeZone).time)
        // Niddah counts as a sighting at the shailah's time: a new hefsek comes next.
        assertEquals(
            Action.HEFSEK,
            model.calendar
                .today(now)
                ?.view
                ?.action,
        )

        // Delete is the entry screen's.
        model.entry.openEntry(shailah.id)
        model.entry.deleteEditing()
        assertTrue(assertNotNull(store.entries.get(shailah.id)).deleted)
    }

    @Test
    fun aSavedEntryChangedOnItsScreenIsOneChange() {
        val shailah = store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-05T15:00:00Z"), brooklyn)
        val before = store.changeLog.all().size
        model.entry.openEntry(shailah.id)
        model.entry.pickOutcome(ShailahOutcome.CONTINUE)
        model.entry.pickClock(LocalTime(9, 30))
        model.entry.setNote("day 2")
        model.entry.submit()
        assertEquals(before + 1, store.changeLog.all().size)
    }

    @Test
    fun aNoteOnTheAnswerSavedBeforeJoinsTheShailahsNote() {
        val shailah =
            store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-05T15:00:00Z"), brooklyn, note = "day 2")
        store.noteOnAnswer(shailah.id, "Rabbi K.")
        store.entries.edit(shailah.id, outcome = ShailahOutcome.CONTINUE)
        model.entry.openEntry(shailah.id)
        assertEquals("day 2\nRabbi K.", model.entry.draft?.note)
        model.entry.submit()
        val saved = assertNotNull(store.entries.get(shailah.id))
        assertEquals("day 2\nRabbi K.", saved.note)
        assertNull(saved.answerNote)
        assertEquals(ShailahOutcome.CONTINUE, saved.shailahOutcome)
    }

    @Test
    fun severalOpenShailosOpenTheirListOldestFirst() {
        val (earlier, later) = twoOpenShailahs()
        model.pages.openShailahList()
        assertTrue(Page.ShailahList in model.pages.stack)
        assertNull(model.entry.draft)
        assertEquals(listOf(earlier.id, later.id), model.shailahs.openShailahs().map { it.id })

        // A row opens on the entry screen; closing it goes back to the list.
        model.entry.openEntry(earlier.id)
        assertEquals(listOf(Page.ShailahList, Page.Entry), model.pages.stack.takeLast(2))
        model.entry.cancel()
        assertEquals(Page.ShailahList, model.pages.stack.last())

        // A swipe answers at once, and Edit on its window puts it back; the list closes with its last open shailah.
        model.shailahs.answerNow(later.id, ShailahOutcome.CONTINUE)
        assertEquals(listOf(earlier.id), model.shailahs.openShailahs().map { it.id })
        assertTrue(Page.ShailahList in model.pages.stack)
        model.entry.editConfirming()
        model.entry.pickOutcome(ShailahOutcome.PENDING)
        model.entry.submit()
        assertEquals(2, model.shailahs.openShailahs().size)
        model.shailahs.answerNow(later.id, ShailahOutcome.CONTINUE)
        model.shailahs.answerNow(earlier.id, ShailahOutcome.NIDDAH)
        assertTrue(model.shailahs.openShailahs().isEmpty())
        assertFalse(Page.ShailahList in model.pages.stack)
        assertEquals(ShailahOutcome.NIDDAH, store.entries.get(earlier.id)?.shailahOutcome)
    }

    @Test
    fun aDraftShailahAboutABedikahAnsweredOkPreviewsAsTheBedikah() {
        // Day 31's onah has passed with no bedikah; a shailah about it answered OK is that bedikah.
        store.add(History().apply { cycle("2027-01-03T10:00") })
        now = Instant.parse("2027-02-03T02:30:00Z")
        assertTrue(StatusLine.BedikahNeeded in assertNotNull(model.calendar.today(now)).view.lines)
        model.entry.press(Action.SIGHTING)
        model.entry.pickType(EntryType.SHAILAH)
        model.entry.edit { it.copy(kind = ShailahKind.BEDIKAH, outcome = ShailahOutcome.CONTINUE) }
        val preview = model.shailahs.previewDraft(assertNotNull(model.entry.draft))
        assertFalse(StatusLine.BedikahNeeded in preview.today.lines)
    }

    @Test
    fun aShailahFromTheEntryScreenKeepsItsKindNoteAndAnswer() {
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-05T15:00:00Z")
        model.entry.press(Action.MIKVAH)
        model.entry.pickType(EntryType.SHAILAH)
        model.entry.edit { it.copy(kind = ShailahKind.BEDIKAH, note = "  day 2  ", outcome = ShailahOutcome.NIDDAH) }
        val draft = assertNotNull(model.entry.draft)
        // Niddah would start the count again: a hefsek comes next.
        assertEquals(
            Action.HEFSEK,
            model.shailahs
                .previewDraft(draft)
                .today.action,
        )
        model.entry.submit()
        val saved = store.entries.active().single { it.type == EntryType.SHAILAH }
        assertEquals(ShailahKind.BEDIKAH, saved.shailahKind)
        assertEquals("day 2", saved.note)
        assertEquals(ShailahOutcome.NIDDAH, saved.shailahOutcome)

        // Opened again, the entry screen shows all three, and they can change.
        model.entry.openEntry(saved.id)
        val edit = assertNotNull(model.entry.draft)
        assertEquals(ShailahKind.BEDIKAH, edit.kind)
        assertEquals("day 2", edit.note)
        assertEquals(ShailahOutcome.NIDDAH, edit.outcome)
        model.entry.edit { it.copy(outcome = ShailahOutcome.PENDING, note = "") }
        model.entry.submit()
        assertEquals(ShailahOutcome.PENDING, store.entries.get(saved.id)?.shailahOutcome)
        assertNull(store.entries.get(saved.id)?.note)
        assertEquals(1, model.shailahs.openShailahs().size)
    }

    /** On Thursday Dec 3, the first day for a hefsek, she opens the button and picks Shailah in its place. */
    private fun asksBeforeTheHefsek(): EntryDraft {
        store.add(sampleSighting())
        now = Instant.parse("2026-12-03T15:00:00Z")
        model.entry.press(Action.HEFSEK)
        assertTrue(EntryType.SHAILAH in assertNotNull(model.entry.draft).types)
        model.entry.pickType(EntryType.SHAILAH)
        return assertNotNull(model.entry.draft)
    }

    /** What the open entry can be about, what it is about now, and its answer. */
    private fun about() = assertNotNull(model.entry.draft).run { Triple(kinds, kind, outcome) }

    private val onlySpotting = Triple(EntryChoices.beforeHefsek, ShailahKind.SPOTTING, ShailahOutcome.PENDING)

    @Test
    fun beforeAHefsekAShailahCanOnlyBeSpotting() {
        val spot = asksBeforeTheHefsek()
        assertEquals(onlySpotting, about())
        assertFalse(spot.aboutBedikah)
        model.entry.cancel()

        // In the seven days it can be about anything, and she says what.
        store.entries.add(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z"), brooklyn)
        now = Instant.parse("2026-12-06T15:00:00Z")
        model.entry.press(Action.MIKVAH)
        model.entry.pickType(EntryType.SHAILAH)
        assertEquals(Triple(ShailahKind.entries, null, ShailahOutcome.PENDING), about())
    }

    @Test
    fun whatAShailahCanBeAboutGoesByItsOwnDayAndTime() {
        // From the wait to a day before her period, when she was permitted: there a spot waits for an answer.
        asksBeforeTheHefsek()
        model.entry.pickDate(LocalDate(2026, 11, 25))
        assertEquals(Triple(ShailahKind.entries, null, ShailahOutcome.PENDING), about(), "she says what")
        model.entry.pickDate(LocalDate(2026, 12, 2))
        assertEquals(onlySpotting, about())
        model.entry.cancel()

        // The card of the hefsek's day: before it only a spot, that evening anything, and it can be answered.
        store.entries.add(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z"), brooklyn)
        now = Instant.parse("2026-12-04T15:00:00Z")
        model.entry.pressOn(LocalDate(2026, 12, 3), Action.HEFSEK)
        model.entry.pickType(EntryType.SHAILAH)
        model.entry.pickClock(LocalTime(21, 0))
        assertEquals(Triple(ShailahKind.entries, null, ShailahOutcome.PENDING), about())
        model.entry.pickKind(ShailahKind.BEDIKAH)
        model.entry.pickOutcome(ShailahOutcome.NIDDAH)
        val picked = Triple(ShailahKind.entries, ShailahKind.BEDIKAH, ShailahOutcome.NIDDAH)
        assertEquals(picked, about())
        // The wrong hour and back, by way of another of the wait: what she picked is there again.
        for (hour in listOf(13, 14)) {
            model.entry.pickClock(LocalTime(hour, 0))
            assertEquals(onlySpotting, about())
        }
        model.entry.pickClock(LocalTime(21, 0))
        assertEquals(picked, about())
        // Spotting she taps herself is picked too, and her answer stays as on any change of kind.
        model.entry.pickClock(LocalTime(13, 0))
        model.entry.pickKind(ShailahKind.SPOTTING)
        model.entry.pickClock(LocalTime(21, 0))
        assertEquals(picked.copy(second = ShailahKind.SPOTTING), about())
    }

    @Test
    fun aKeptSpotMovedIntoTheSevenDaysCanBeAnswered() {
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-06T15:00:00Z")
        val at = Instant.parse("2026-12-02T15:00:00Z")
        val spot = store.entries.add(EntryType.SHAILAH, at, brooklyn, kind = ShailahKind.SPOTTING)
        model.entry.openEntry(spot.id)
        assertEquals(onlySpotting, about())
        model.entry.pickDate(LocalDate(2026, 12, 5))
        assertEquals(Triple(ShailahKind.entries, ShailahKind.SPOTTING, ShailahOutcome.PENDING), about())
    }

    @Test
    fun aKeptSpotOpenedMonthsLaterIsStillOnlyKept() {
        store.add(sampleSeparation())
        val at = Instant.parse("2026-12-02T15:00:00Z")
        val spot = store.entries.add(EntryType.SHAILAH, at, brooklyn, kind = ShailahKind.SPOTTING)
        now = Instant.parse("2027-03-10T15:00:00Z")
        model.entry.openEntry(spot.id)
        assertEquals(onlySpotting, about())
    }

    @Test
    fun aSpotBeforeAHefsekIsNotAnOpenShailah() {
        val day = LocalDate(2026, 12, 3)
        asksBeforeTheHefsek()
        val before = todayLines()
        model.entry.submit()
        val spot = store.entries.active().single { it.type == EntryType.SHAILAH }
        now += 1.minutes
        assertTrue(model.shailahs.openShailahs().isEmpty())
        assertEquals(before, todayLines())
        val card = assertNotNull(model.calendar.day(day, now))
        assertEquals(listOf(spot.id), card.entries.map { it.id })
        assertTrue(card.openShailahs.isEmpty())
        // Opened again it is as it was made: only a spot, with nothing to answer.
        model.entry.openEntry(spot.id)
        assertEquals(onlySpotting, about())
        model.entry.cancel()

        // A question of any other kind, or of none, waits there.
        val others = listOf(ShailahKind.BEDIKAH, ShailahKind.OTHER, null)
        val open = others.map { store.entries.add(EntryType.SHAILAH, spot.at, brooklyn, kind = it).id }.toSet()
        assertEquals(
            open,
            model.shailahs
                .openShailahs()
                .map { it.id }
                .toSet(),
        )
        assertEquals(open, assertNotNull(model.calendar.day(day, now)).openShailahs)
        model.entry.openEntry(open.first())
        assertEquals(ShailahKind.entries, about().first)
    }

    @Test
    fun aDayShownFromTodayOpensItsCardAndBackReturnsToToday() {
        val day = LocalDate(2027, 1, 20)
        model.pages.showDay(day)
        assertEquals(Tab.Calendar, model.pages.tab)
        assertEquals(day, model.pages.calendarDay)
        assertFalse(back())
        assertEquals(Tab.Today, model.pages.tab)
        assertNull(model.pages.calendarDay)
        assertTrue(back())
    }

    @Test
    fun closingADayShownFromTodayReturnsToToday() {
        model.pages.showDay(LocalDate(2026, 12, 20))
        model.pages.closeDay()
        assertEquals(Tab.Today, model.pages.tab)
        // Opened from the calendar itself, closing the card stays there.
        model.pages.selectTab(Tab.Calendar)
        model.pages.calendarDay = LocalDate(2026, 12, 20)
        model.pages.closeDay()
        assertEquals(Tab.Calendar, model.pages.tab)
        assertNull(model.pages.calendarDay)
    }

    @Test
    fun backOnAnotherTabGoesToTodayAndOnlyTodayLeavesBackToThePhone() {
        for (tab in Tab.entries - Tab.Today) {
            model.pages.selectTab(tab)
            assertFalse(back())
            assertEquals(Tab.Today, model.pages.tab)
        }
        assertTrue(back())
    }

    @Test
    fun backOnTheCalendarClosesTheDayBeforeGoingToToday() {
        model.pages.selectTab(Tab.Calendar)
        model.pages.calendarDay = LocalDate(2026, 12, 20)
        assertFalse(back())
        assertEquals(Tab.Calendar, model.pages.tab)
        assertNull(model.pages.calendarDay)
        assertFalse(back())
        assertEquals(Tab.Today, model.pages.tab)
    }

    @Test
    fun backOnZmanimGoesToTodayAndKeepsAnotherCity() {
        model.pages.selectTab(Tab.Zmanim)
        model.showZmanimAt(jerusalem)
        assertFalse(back())
        assertEquals(Tab.Today, model.pages.tab)
        assertEquals(jerusalem, model.zmanimPlace)
    }

    @Test
    fun holdingBackPausesTheCountdownSoBackSavesNothing() {
        afterMidday()
        model.pastFirstRun().entry.press(Action.SIGHTING)
        assertTrue(assertNotNull(model.entry.draft).autoSave.running)
        assertFalse(pressBack(model) { model.entry.tick(1.hours) })
        assertNull(model.entry.draft)
        assertTrue(store.entries.active().isEmpty())
        assertTrue(model.saves.confirming.isEmpty())
    }

    @Test
    fun backCancelsAnOpenEntryLikeItsCloseButton() {
        afterMidday()
        model.entry.press(Action.SIGHTING)
        assertFalse(back())
        assertNull(model.entry.draft)
        assertTrue(store.entries.active().isEmpty())
        assertTrue(model.saves.confirming.isEmpty())
    }

    @Test
    fun pickingATabPutsItOverTodayAndTodayAlone() {
        model.pages.selectTab(Tab.Calendar)
        model.pages.selectTab(Tab.Zmanim)
        assertEquals(listOf(Page.Home(Tab.Today), Page.Home(Tab.Zmanim)), model.pages.stack)
        model.pages.selectTab(Tab.Today)
        assertEquals(listOf(Page.Home(Tab.Today)), model.pages.stack)
    }

    @Test
    fun pagesStackInTheOrderTheyOpen() {
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-06T15:00:00Z")
        model.pages.openBedikahWeek()
        model.bedikos.askAboutBedikah(model.bedikos.bedikahDays(now).first())
        assertEquals(listOf(Page.BedikahWeek, Page.Entry), model.pages.stack.takeLast(2))
        model.entry.cancel()
        assertEquals(Page.BedikahWeek, model.pages.stack.last())
    }

    @Test
    fun aDraftsPageIsOnTheStackExactlyWhileItsDraftIsOpen() {
        val (shailah, _) = twoOpenShailahs()
        val steps =
            listOf(
                { model.entry.press(Action.SIGHTING) },
                model.entry::cancel,
                { model.entry.press(Action.SIGHTING) },
                model.entry::submit,
                {
                    model.entry.openEntry(
                        store.entries
                            .active()
                            .first()
                            .id,
                    )
                },
                model.entry::deleteEditing,
                { model.entry.press(Action.SIGHTING) },
                model::leaveApp,
                { model.entry.openEntry(shailah.id) },
                model.entry::cancel,
                { model.entry.openEntry(shailah.id) },
                { model.entry.pickOutcome(ShailahOutcome.CONTINUE) },
                model.entry::submit,
                // A tab or a day picked while a draft's page slides in closes the draft with its page.
                { model.entry.press(Action.SIGHTING) },
                { model.pages.selectTab(Tab.Calendar) },
                { model.entry.openEntry(shailah.id) },
                { model.pages.showDay(LocalDate(2026, 12, 6)) },
            )
        for (step in steps) {
            step()
            assertEquals(model.entry.draft != null, Page.Entry in model.pages.stack)
        }
        assertEquals(ShailahOutcome.CONTINUE, store.entries.get(shailah.id)?.shailahOutcome)
    }

    @Test
    fun answeringOrDeletingTheLastOpenShailahFromTheListClosesTheEntryScreenAndTheList() {
        val (earlier, later) = twoOpenShailahs()
        model.pages.openShailahList()
        model.shailahs.answerNow(later.id, ShailahOutcome.CONTINUE)
        model.entry.openEntry(earlier.id)
        model.entry.pickOutcome(ShailahOutcome.CONTINUE)
        model.entry.submit()
        assertEquals(listOf(Page.Home(Tab.Today)), model.pages.stack)

        // Deleted instead.
        store.entries.edit(earlier.id, outcome = ShailahOutcome.PENDING)
        model.pages.openShailahList()
        model.entry.openEntry(earlier.id)
        model.entry.deleteEditing()
        assertEquals(listOf(Page.Home(Tab.Today)), model.pages.stack)
    }

    @Test
    fun backClosesTheTopPageAsItsButtonDoes() {
        model.pages.selectTab(Tab.Settings)
        model.pages.open(CardKind.MINHAG)
        val settings = listOf(Page.Home(Tab.Today), Page.Home(Tab.Settings))
        assertEquals(settings + Page.Setting(CardKind.MINHAG), model.pages.stack)
        model.pages.back()
        assertEquals(settings, model.pages.stack)
        model.pages.back()
        assertEquals(listOf(Page.Home(Tab.Today)), model.pages.stack)
        model.pages.back()
        assertEquals(listOf(Page.Home(Tab.Today)), model.pages.stack)
    }

    /** Two synthetic open shailahs in the seven days, the earlier first. */
    private fun twoOpenShailahs(): Pair<StoredEntry, StoredEntry> {
        store.add(sampleSeparation())
        val later = store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-06T15:00:00Z"), brooklyn)
        val earlier = store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-05T15:00:00Z"), brooklyn)
        now = Instant.parse("2026-12-06T18:00:00Z")
        return earlier to later
    }
}
