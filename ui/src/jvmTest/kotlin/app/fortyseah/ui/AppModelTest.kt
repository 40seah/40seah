package app.fortyseah.ui

import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ShailahKind
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.DayName
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.testing.History
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.TickState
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
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class AppModelTest {
    // The store's own clock stays put; the model's is moved with `now`.
    private val start = Instant.parse("2026-11-29T15:00:00Z")
    private val store = freshStore(TestClock(start))
    private val clock = TestClock(start)
    private var now: Instant by clock::time
    private val platform =
        object : Platform {
            // Doubles every timeout, like a user who asked for more time to act.
            override fun accessibilityTimeout(millis: Long): Long = millis * 2
        }
    private val model = AppModel(store, platform, clock).also { it.chooseDefaultPlace(brooklyn) }

    /** Presses the phone's Back on the app past its first run: true when it was left to the phone. */
    private fun back() = pressBack(model.pastFirstRun())

    private fun todayTicks() = assertNotNull(model.today(now)).ticks

    private fun todayLines() = assertNotNull(model.today(now)).view.lines

    /** The bedikos on the day card of [day] December 2026. */
    private fun card(day: Int) = assertNotNull(model.day(LocalDate(2026, 12, day), now)).bedikos

    @Test
    fun herAnswerAboutAMissedDayOneMovesMikvahNight() {
        // Synthetic: the seven days from Friday 4 December 2026, no bedikah on day 1 (rav question 16).
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-05T15:00:00Z")
        val asked =
            assertNotNull(
                model
                    .today(now)
                    ?.view
                    ?.lines
                    ?.filterIsInstance<StatusLine.BedikahMissing>()
                    ?.single(),
            )
        assertEquals(LocalDate(2026, 12, 4), asked.missing.date)
        model.answerMissingBedikah(asked.missing.date, checked = false)
        assertTrue(
            todayLines()
                .none { it is StatusLine.BedikahMissing },
        )
        assertEquals(
            StatusLine.DayOfSeven(1),
            todayLines()
                .first(),
        )
        assertNotNull(model.justSaved, "it can be undone")
        // Opened later from the day card, it keeps its own type, to delete or move to another day.
        model.openEntry(assertNotNull(model.justSaved).entry.id)
        assertTrue(EntryType.MISSED_BEDIKAH in assertNotNull(model.entry.draft).types)
    }

    @Test
    fun herAnswerThatSheCheckedSavesABedikahThatCountsEvenAfterSunset() {
        // Synthetic: asked about day 1 after its sunset, on its own civil date; the bedikah is saved at its midday.
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-04T23:00:00Z")
        model.answerMissingBedikah(LocalDate(2026, 12, 4), checked = true)
        now = Instant.parse("2026-12-05T15:00:00Z")
        assertTrue(
            todayLines()
                .none { it is StatusLine.BedikahMissing },
        )
        assertEquals(listOf(false), card(4).filter { it.entry != null }.map { it.fact?.timing?.afterSunset == true })
    }

    @Test
    fun aBedikahDoneAgainInTimeAfterOneTooEarlyIsSavedAndShown() {
        // Synthetic: day 1's morning bedikah at 6:30 AM, before sunrise, counts for nothing; Done on its reminder later
        // the same day saves one in time, which shows.
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-04T16:00:00Z")
        val day1 = LocalDate(2026, 12, 4)
        model.checkOff(BedikahSlot.OfDay(1), day1) { Instant.parse("2026-12-04T11:30:00Z") }
        assertEquals(
            false,
            card(4)
                .first()
                .fact
                ?.timing
                ?.counts,
            "not over yet, so still day 1, with its tick",
        )
        model.checkOff(BedikahSlot.OfDay(1), day1)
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
        store.add(History(brooklyn).apply { sighting("2026-11-29T21:00") })
        now = Instant.parse("2026-12-30T15:00:00Z")
        model.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, RAV_EACH_TIME)
        assertTrue(RavQuestion.ONAH_BEFORE_BEINONIS in model.ravQuestions(now))
    }

    @Test
    fun herRavsAnswerEndsItsQuestionAndCanBeTakenBack() {
        // Synthetic: a night sighting keeps day 29's day onah by the stricter default (rav question 11).
        store.add(History(brooklyn).apply { sighting("2026-11-29T21:00") })
        now = Instant.parse("2026-12-30T15:00:00Z")
        assertTrue(RavQuestion.ONAH_BEFORE_BEINONIS in model.ravQuestions(now))
        model.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, "never")
        assertTrue(RavQuestion.ONAH_BEFORE_BEINONIS !in model.ravQuestions(now))
        assertEquals(PresetId.CHASSIDISH, model.halachic().preset)
        model.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, null)
        assertTrue(RavQuestion.ONAH_BEFORE_BEINONIS in model.ravQuestions(now))
    }

    @Test
    fun daysAheadShowTheNextStepsOnTimeAsTheCalendarDoes() {
        store.add(sampleSighting())
        now = Instant.parse("2026-12-01T15:00:00Z")
        // A hefsek on Thursday Dec 3 is projected, so the Monday after is day 4 of the seven days.
        assertEquals(StatusLine.DayOfSeven(4), model.day(LocalDate(2026, 12, 7), now)?.status)
        // After the projected mikvah night, Thursday Dec 10, she is permitted.
        assertEquals(Action.SIGHTING, model.day(LocalDate(2026, 12, 12), now)?.action)
    }

    @Test
    fun theDayCardOfAFridayMikvahNightSaysMikvahTonight() {
        // A hefsek on Friday Dec 4 puts mikvah night on Friday night Dec 11; Today shows preparing instead.
        store.add(sampleSeparation("2026-12-04T14:00").apply { bedikah("2026-12-05T10:00") })
        now = Instant.parse("2026-12-11T15:00:00Z")
        assertEquals(StatusLine.MikvahTonight, model.day(LocalDate(2026, 12, 11), now)?.status)
        assertIs<StatusLine.PrepareMikvah>(
            model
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
        val today = assertNotNull(model.today(now))
        assertEquals(DayName.Shabbos, today.dayName)
        assertEquals(25, today.hebrewDate.dayOfMonth) // 25 Kislev
    }

    @Test
    fun thePressTimeIsTheEntryTimeAndTheCountdownSavesIt() {
        model.press(Action.SIGHTING)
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
        assertEquals(EntryType.SIGHTING, model.justSaved?.entry?.type)
    }

    @Test
    fun anEditPausesAndOnlySubmitSaves() {
        model.press(Action.SIGHTING)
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
        model.press(Action.SIGHTING)
        model.leaveApp()
        assertNull(model.entry.draft)
        assertEquals(1, store.entries.active().size)
    }

    @Test
    fun undoMovesTheEntryToRecentlyDeleted() {
        model.press(Action.SIGHTING)
        model.entry.submit()
        model.undo()
        assertTrue(store.entries.active().isEmpty())
        assertEquals(1, store.entries.recentlyDeleted().size)
        assertNull(model.justSaved)
    }

    @Test
    fun undoIsOfferedForItsTimeFromTheSaveWhateverIsOnScreen() {
        model.press(Action.SIGHTING)
        model.entry.submit()
        // 10 seconds, doubled by the accessibility timeout.
        assertEquals(20.seconds, model.undoLeft())
        now += 15.seconds
        model.expireUndo()
        assertNotNull(model.justSaved)
        assertEquals(5.seconds, model.undoLeft())
        // Time spent on another tab or away from the app counts too.
        now += 1.minutes
        model.leaveApp()
        model.returnToApp()
        assertNull(model.justSaved)
        assertEquals(1, store.entries.active().size)
    }

    @Test
    fun theDayAndTheTimeOfDayAreChosenApart() {
        // From the calendar: Tuesday, Nov 24, with no time yet.
        model.pressOn(LocalDate(2026, 11, 24), Action.SIGHTING)
        assertFalse(assertNotNull(model.entry.draft).timeChosen)
        model.pickClock(LocalTime(9, 30))
        assertEquals(Instant.parse("2026-11-24T14:30:00Z"), model.entry.draft?.at)
        assertTrue(model.entry.draft!!.timeChosen)
        model.pickDate(LocalDate(2026, 11, 23))
        assertEquals(Instant.parse("2026-11-23T14:30:00Z"), model.entry.draft?.at)
    }

    @Test
    fun aMikvahFromAPastDayIsThatNightsMikvah() {
        model.pressOn(LocalDate(2026, 11, 24), Action.SIGHTING)
        model.pickType(EntryType.MIKVAH)
        val draft = assertNotNull(model.entry.draft)
        assertTrue(draft.timeChosen)
        // Half an hour after nightfall (72 minutes after sunset) that evening in Brooklyn.
        assertEquals(model.usualTime(EntryType.MIKVAH, LocalDate(2026, 11, 24), brooklyn), draft.at)
        assertTrue(draft.at > Instant.parse("2026-11-24T23:00:00Z"))
        assertTrue(draft.at < Instant.parse("2026-11-25T00:00:00Z"))
        // Tonight's mikvah, entered right after nightfall, is saved as entered.
        now = model.sunset(LocalDate(2026, 11, 29), brooklyn) + 72.minutes + 5.minutes
        model.press(Action.MIKVAH)
        assertEquals(now, model.entry.draft?.at)
    }

    @Test
    fun aHefsekFromAPastDayIsBeforeThatDaysDeadline() {
        // From the calendar on Tuesday, Nov 24: half an hour before sunset (4:31 PM in Brooklyn), no time to pick.
        model.pressOn(LocalDate(2026, 11, 24), Action.HEFSEK)
        val tuesday = assertNotNull(model.entry.draft)
        assertTrue(tuesday.timeChosen)
        assertEquals(model.sunset(LocalDate(2026, 11, 24), brooklyn) - 30.minutes, tuesday.at)
        // Moved to Friday, Nov 27: half an hour before candle lighting.
        model.pickDate(LocalDate(2026, 11, 27))
        val friday = assertNotNull(model.entry.draft).at
        assertTrue(friday < model.sunset(LocalDate(2026, 11, 27), brooklyn) - 30.minutes - 15.minutes)
        // A sighting changed to a hefsek takes the time too; a hefsek changed to a mikvah takes that night's.
        model.cancel()
        model.pressOn(LocalDate(2026, 11, 24), Action.SIGHTING)
        model.pickType(EntryType.HEFSEK)
        assertEquals(tuesday.at, assertNotNull(model.entry.draft).at)
        model.pickType(EntryType.MIKVAH)
        assertEquals(model.usualTime(EntryType.MIKVAH, LocalDate(2026, 11, 24), brooklyn), model.entry.draft?.at)
        // Back to a sighting: noon, with the time still to choose.
        model.pickType(EntryType.SIGHTING)
        assertFalse(assertNotNull(model.entry.draft).timeChosen)
        assertEquals(Instant.parse("2026-11-24T17:00:00Z"), model.entry.draft?.at)
    }

    @Test
    fun aHefsekEnteredAfterSunsetIsSavedBeforeIt() {
        val today = LocalDate(2026, 11, 29)
        val beforeSunset = model.sunset(today, brooklyn) - 30.minutes
        // Pressed at 2 PM: the press time, well before sunset.
        now = Instant.parse("2026-11-29T19:00:00Z")
        model.press(Action.HEFSEK)
        assertEquals(now, model.entry.draft?.at)
        model.cancel()
        // Entered at 6:30 PM, after sunset: still today's hefsek, before sunset, with no time to fix.
        now = Instant.parse("2026-11-29T23:30:00Z")
        model.press(Action.HEFSEK)
        assertEquals(beforeSunset, model.entry.draft?.at)
        // Changed to a sighting: the press time comes back.
        model.pickType(EntryType.SIGHTING)
        assertEquals(now, model.entry.draft?.at)
        // A time she picked for a sighting keeps its time of day on another day.
        model.pickClock(LocalTime(15, 0))
        model.pickDate(LocalDate(2026, 11, 26))
        assertEquals(Instant.parse("2026-11-26T20:00:00Z"), model.entry.draft?.at)
        model.cancel()

        // A hefsek saved after sunset is fixed by choosing its day again.
        val late = store.entries.add(EntryType.HEFSEK, now, brooklyn)
        model.openEntry(late.id)
        model.pickDate(today)
        assertEquals(beforeSunset, model.entry.draft?.at)
    }

    @Test
    fun aTimeSheSetComesBackAfterAHefsekOrMikvah() {
        // Pressed at 4:25 PM; Hefsek tapped by mistake at 4:33, after sunset; back to Sighting: still 4:25.
        val pressed = Instant.parse("2026-11-29T21:25:00Z")
        now = pressed
        model.press(Action.SIGHTING)
        now += 8.minutes
        model.pickType(EntryType.HEFSEK)
        model.pickType(EntryType.MIKVAH)
        model.pickType(EntryType.SIGHTING)
        assertEquals(pressed, model.entry.draft?.at)
        model.cancel()
        // A saved sighting keeps its time the same way.
        val saved = store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-24T20:12:00Z"), brooklyn)
        model.openEntry(saved.id)
        model.pickType(EntryType.HEFSEK)
        model.pickType(EntryType.SIGHTING)
        assertEquals(saved.at, model.entry.draft?.at)
        model.cancel()
        // Hefsek, then another day, then back to Sighting: the picked day, at the time she set.
        model.openEntry(saved.id)
        model.pickType(EntryType.HEFSEK)
        model.pickDate(LocalDate(2026, 11, 23))
        model.pickType(EntryType.SIGHTING)
        assertEquals(Instant.parse("2026-11-23T20:12:00Z"), model.entry.draft?.at)
        model.cancel()
        // The bedikah time a shailah about it opens at stays when its day changes, and tapping its own type again
        // changes nothing.
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-06T15:00:00Z")
        model.askAboutBedikah(model.bedikahDays(now).first())
        val asked = assertNotNull(model.entry.draft)
        model.pickType(EntryType.SHAILAH)
        assertEquals(asked, model.entry.draft)
        model.pickDate(LocalDate(2026, 12, 5))
        assertEquals(asked.at + 1.days, model.entry.draft?.at)
        assertTrue(assertNotNull(model.entry.draft).timeChosen)
    }

    @Test
    fun aMikvahEnteredTheMorningAfterIsLastNights() {
        // Sunday night's mikvah, entered at 8 AM Monday: half an hour after Sunday's nightfall, 72 minutes after sunset.
        now = Instant.parse("2026-11-30T13:00:00Z")
        model.press(Action.MIKVAH)
        assertEquals(model.sunset(LocalDate(2026, 11, 29), brooklyn) + 72.minutes + 30.minutes, model.entry.draft?.at)
        assertEquals(LocalDate(2026, 11, 29), model.entryDay(EntryType.MIKVAH, now, brooklyn))
    }

    @Test
    fun aHefsekNeverGoesPastTheDeadline() {
        // A sighting in sunset's last minute: the hefsek entered later still goes before sunset.
        val sunset = model.sunset(LocalDate(2026, 11, 29), brooklyn)
        store.entries.add(EntryType.SIGHTING, sunset - 20.seconds, brooklyn)
        now = Instant.parse("2026-11-29T23:30:00Z")
        model.press(Action.HEFSEK)
        assertEquals(sunset - 1.milliseconds, model.entry.draft?.at)
    }

    @Test
    fun aHefsekGoesAfterASightingMinutesBefore() {
        // A sighting at 4:05 PM, then the hefsek entered at 6:30 PM: after the sighting, still before sunset.
        val sighting = store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-29T21:05:00Z"), brooklyn)
        now = Instant.parse("2026-11-29T23:30:00Z")
        model.press(Action.HEFSEK)
        val at = assertNotNull(model.entry.draft).at
        assertEquals(sighting.at + 1.minutes, at)
        assertTrue(at < model.sunset(LocalDate(2026, 11, 29), brooklyn))
    }

    @Test
    fun aHefsekOrMikvahEnteredAfterMidnightIsTheEveningBefores() {
        // 12:30 AM on Monday: Sunday's hefsek, before Sunday's sunset, and Sunday night's mikvah.
        val sunday = LocalDate(2026, 11, 29)
        now = Instant.parse("2026-11-30T05:30:00Z")
        model.press(Action.HEFSEK)
        assertEquals(model.sunset(sunday, brooklyn) - 30.minutes, model.entry.draft?.at)
        model.pickType(EntryType.MIKVAH)
        assertEquals(model.usualTime(EntryType.MIKVAH, sunday, brooklyn), model.entry.draft?.at)
        assertTrue(assertNotNull(model.entry.draft).at < now)
    }

    @Test
    fun aHefsekStaysOnItsDayWhenThePlaceChanges() {
        val day = LocalDate(2026, 11, 24)
        model.pressOn(day, Action.HEFSEK)
        model.pickPlace(jerusalem)
        assertEquals(model.usualTime(EntryType.HEFSEK, day, jerusalem), model.entry.draft?.at)
        assertTrue(assertNotNull(model.entry.draft).at < model.sunset(day, jerusalem))
    }

    @Test
    fun withNoPlaceTheTypeStillChangesAndAPlaceFillsInTheTime() {
        val model = AppModel(freshStore(clock), platform, clock)
        now = Instant.parse("2026-11-29T23:30:00Z")
        model.press(Action.SIGHTING)
        model.pickType(EntryType.HEFSEK)
        assertEquals(EntryType.HEFSEK, model.entry.draft?.type)
        // The location arrives and she picks it: the draft takes it, and the hefsek its time there.
        model.chooseDefaultPlace(brooklyn)
        model.pickPlace(brooklyn)
        assertEquals(brooklyn, model.entry.draft?.place)
        assertEquals(model.sunset(LocalDate(2026, 11, 29), brooklyn) - 30.minutes, model.entry.draft?.at)
    }

    @Test
    fun editingASavedHefsekKeepsItsTimeUnlessItsDayIsPicked() {
        // A hefsek at 2 PM, then a sighting at 3 PM the same day: opened, moved to a named place nearby and its
        // day confirmed, it stays put.
        val hefsek = store.entries.add(EntryType.HEFSEK, Instant.parse("2026-11-24T19:00:00Z"), brooklyn)
        store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-24T20:00:00Z"), brooklyn)
        model.openEntry(hefsek.id)
        model.pickPlace(brooklyn.copy(label = "Home"))
        model.pickDate(LocalDate(2026, 11, 24))
        assertEquals(hefsek.at, model.entry.draft?.at)
        model.cancel()
        // One saved after sunset shows the next day, as it counts; picking its own day puts it before sunset.
        val late = store.entries.add(EntryType.HEFSEK, Instant.parse("2026-11-26T23:30:00Z"), brooklyn)
        assertEquals(LocalDate(2026, 11, 27), model.entryDay(EntryType.HEFSEK, late.at, brooklyn))
        model.openEntry(late.id)
        model.pickDate(LocalDate(2026, 11, 26))
        assertTrue(assertNotNull(model.entry.draft).at < model.sunset(LocalDate(2026, 11, 26), brooklyn))
    }

    @Test
    fun aMikvahPressedInTheSevenDaysKeepsThePressTime() {
        store.add(sampleSeparation())
        // Day 3 in the afternoon: not last night, which would make her permitted days early.
        now = Instant.parse("2026-12-06T19:00:00Z")
        model.press(Action.MIKVAH)
        assertEquals(now, model.entry.draft?.at)
    }

    @Test
    fun aSavedEntryCanBeChangedOrDeletedAndBroughtBack() {
        model.press(Action.SIGHTING)
        model.entry.submit()
        val id =
            store.entries
                .active()
                .single()
                .id
        // The Undo bar's time runs out.
        now += 1.minutes
        model.expireUndo()

        // Opened again: no countdown, and Save overwrites the same row.
        model.openEntry(id)
        val draft = assertNotNull(model.entry.draft)
        assertEquals(id, draft.editing)
        assertNull(draft.autoSave.total)
        model.pickClock(LocalTime(9, 0))
        model.entry.submit()
        assertNull(model.entry.draft)
        assertNull(model.justSaved)
        assertEquals(Instant.parse("2026-11-29T14:00:00Z"), store.entries.get(id)?.at)
        assertEquals(1, store.entries.active().size)

        // Delete, with Undo.
        model.openEntry(id)
        model.deleteEditing()
        assertTrue(store.entries.active().isEmpty())
        assertTrue(assertNotNull(model.justSaved).deleted)
        model.undo()
        assertEquals(1, store.entries.active().size)

        // Delete again; Recently deleted brings it back.
        model.openEntry(id)
        model.deleteEditing()
        assertEquals(listOf(id), model.recentlyDeleted().map { it.id })
        model.restore(id)
        assertEquals(1, store.entries.active().size)
    }

    @Test
    fun withNoPlaceNothingSaves() {
        val store = freshStore(clock)
        val model = AppModel(store, platform, clock)
        model.press(Action.SIGHTING)
        model.entry.submit()
        model.leaveApp()
        assertTrue(store.entries.active().isEmpty())
        model.entry.edit { it.copy(place = brooklyn) }
        model.entry.submit()
        assertEquals(1, store.entries.active().size)
    }

    @Test
    fun autoSaveOffMeansSubmitOnly() {
        store.settings.put(AutoSave.SETTING_KEY, JsonPrimitive(0))
        model.press(Action.SIGHTING)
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
        assertEquals(Action.SIGHTING, model.today(now)?.view?.action)
        model.press(Action.SIGHTING)
        model.entry.submit()
        assertEquals(Action.HEFSEK, model.today(now)?.view?.action)
    }

    @Test
    fun twoBedikosAfterAnOnahAreTwoTicksTakenInTurn() {
        // Under R. Mordechai Eliyahu, onah beinonis on Dec 28 calls for a bedikah at its start and at its end.
        model.choosePreset(PresetId.MORDECHAI_ELIYAHU)
        store.add(sampleCycle())
        now = Instant.parse("2026-12-29T03:00:00Z")
        assertEquals(List(2) { BedikahSlot.AfterOnah }, todayTicks().map { it.slot })
        model.tapBedikah(todayTicks().first())
        assertEquals(listOf(TickState.DONE, TickState.OPEN), todayTicks().map { it.state })
        model.tapBedikah(todayTicks().last())
        assertTrue(todayTicks().none { it.slot == BedikahSlot.AfterOnah })
    }

    @Test
    fun stoppedNursingIsOfferedAfterABirthUnderROvadiaYosef() {
        store.entries.add(EntryType.BIRTH, Instant.parse("2026-11-20T15:00:00Z"), brooklyn)

        fun offered(): Boolean {
            model.press(Action.SIGHTING)
            model.showMore()
            return (EntryType.STOPPED_NURSING in assertNotNull(model.entry.draft).types).also { model.cancel() }
        }
        assertFalse(offered())
        model.choosePreset(PresetId.OVADIA_YOSEF)
        assertTrue(offered())
        store.entries.add(EntryType.STOPPED_NURSING, Instant.parse("2026-11-25T15:00:00Z"), brooklyn)
        assertFalse(offered())
    }

    @Test
    fun onANewPhoneNothingIsAskedAboutADayWithNoBedikahButTheWeekIsOpen() {
        // Synthetic: the seven days from Friday 4 December 2026 under Chassidish, nothing recorded, nothing ticked.
        val phone = freshStore(clock)
        val fresh = AppModel(phone, platform, clock).pastFirstRun().also { it.chooseDefaultPlace(brooklyn) }
        phone.add(sampleSeparation())
        now = Instant.parse("2026-12-08T15:00:00Z")
        val today = assertNotNull(fresh.today(now))
        // No day 1 question (rav question 16, add a day) and no note for the days between (ask your rav).
        assertTrue(today.view.lines.none { it is StatusLine.BedikahMissing }, "${today.view.lines}")
        assertTrue(today.ticks.isEmpty())
        assertTrue(today.inSevenDays, "the week page is still a tap away")
    }

    @Test
    fun aNewPhoneKeepsNoBedikahUntilSheTicksOneAndHerYesFillsOneSheKeeps() {
        assertEquals(BedikahPlan.NONE, AppModel(freshStore(clock), platform, clock).pastFirstRun().halachic().bedikos)
        // Synthetic: the seven days from Friday 4 December 2026; on Sunday, day 3, she keeps only its bedikah before sunset.
        store.add(sampleSeparation())
        store.settings.saveBedikahPlan(BedikahPlan.NONE)
        model.keepBedikah(3, BedikahTime.BEFORE_SUNSET, true)
        now = Instant.parse("2026-12-06T15:00:00Z")
        assertEquals(listOf(BedikahSlot.OfDay(2)), todayTicks().map { it.slot })
        // Day 1, kept before sunset only and with none recorded: her yes fills that one.
        model.keepBedikah(1, BedikahTime.BEFORE_SUNSET, true)
        model.answerMissingBedikah(LocalDate(2026, 12, 4), checked = true)
        assertEquals(
            listOf(TickState.DONE),
            model
                .bedikahDays(now)
                .first()
                .ticks
                .map { it.state },
        )
        // Untick it all again: nothing to check off.
        model.keepBedikah(1, BedikahTime.BEFORE_SUNSET, false)
        model.keepBedikah(3, BedikahTime.BEFORE_SUNSET, false)
        assertEquals(BedikahPlan.NONE, model.halachic().bedikos)
        assertTrue(todayTicks().isEmpty())
    }

    @Test
    fun bedikosAreCheckedOffFromTodayAndTheWeek() {
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-06T15:00:00Z")
        val ticks = todayTicks()
        assertEquals(listOf(BedikahSlot.OfDay(1), BedikahSlot.OfDay(2)), ticks.map { it.slot })
        assertTrue(ticks.all { it.state == TickState.OPEN })

        // A tap on today's morning tick checks it off at once, with Undo.
        model.tapBedikah(ticks.first())
        val saved = assertNotNull(model.justSaved).entry
        assertEquals(BedikahSlot.OfDay(1), saved.bedikahSlot)
        assertEquals(now, saved.at)

        assertEquals(TickState.DONE, todayTicks().first().state)

        // A missed afternoon bedikah of the first day, filled in from the week, goes before that day's sunset.
        val week = model.bedikahDays(now)
        assertEquals(listOf(1, 2, 3), week.map { it.number })
        model.tapBedikah(week.first().ticks[1], week.first().date)
        val missed = assertNotNull(model.justSaved).entry
        assertTrue(missed.at in Instant.parse("2026-12-04T20:00:00Z")..Instant.parse("2026-12-04T22:00:00Z"))
        val firstDay = model.bedikahDays(now).first()
        assertEquals(TickState.DONE, firstDay.ticks[1].state)

        // A shailah about the first day's bedikah opens with that day's open one picked, at its usual time, and
        // waits for Save rather than counting down.
        model.askAboutBedikah(model.bedikahDays(now).first())
        val ask = assertNotNull(model.entry.draft)
        assertEquals(ShailahKind.BEDIKAH, ask.kind)
        assertEquals(BedikahSlot.OfDay(1), ask.slot)
        assertEquals(LocalDate(2026, 12, 4), ask.at.toLocalDateTime(brooklyn.timeZone).date)
        assertNull(ask.autoSave.total)
        model.cancel()
        // With none of the day's bedikos open, it is that day's with the time still to choose.
        model.checkOff(BedikahSlot.OfDay(1), LocalDate(2026, 12, 4))
        model.askAboutBedikah(model.bedikahDays(now).first())
        val none = assertNotNull(model.entry.draft)
        assertNull(none.slot)
        assertFalse(none.timeChosen)
        assertEquals(LocalDate(2026, 12, 4), none.at.toLocalDateTime(brooklyn.timeZone).date)
        model.cancel()

        // Once is enough: Done on a reminder for a bedikah already checked off saves nothing.
        val count = store.entries.active().size
        model.checkOff(BedikahSlot.OfDay(1), LocalDate(2026, 12, 6))
        assertEquals(count, store.entries.active().size)

        // With no bedikah kept, Today and the week show only the bedikos she recorded, none still to do.
        store.settings.saveBedikahPlan(BedikahPlan.NONE)
        assertEquals(listOf(BedikahSlot.OfDay(1)), todayTicks().map { it.slot })
        assertTrue(model.bedikahDays(now).flatMap { it.ticks }.none { it.state == TickState.OPEN })
    }

    @Test
    fun aTickAfterSunsetIsMarkedEverywhere() {
        store.add(sampleSeparation())
        // Sunday 6 December in Brooklyn: the afternoon bedikah at 3 PM, before sunset, has no hint.
        now = Instant.parse("2026-12-06T20:00:00Z")
        model.tapBedikah(todayTicks()[1])
        // The morning one ticked at 6 PM, after sunset: saved as she ticked it, with the quiet hint (decided Dec 13).
        now = Instant.parse("2026-12-06T23:00:00Z")
        model.tapBedikah(todayTicks()[0])
        val marks = listOf(true, false)
        assertEquals(marks, todayTicks().map { it.fact?.timing?.afterSunset == true })
        val week = model.bedikahDays(now).last()
        assertEquals(marks, week.ticks.map { it.fact?.timing?.afterSunset == true })
        assertEquals(marks, card(6).map { it.fact?.timing?.afterSunset == true })
        assertTrue(todayTicks().all { it.state == TickState.DONE })
    }

    @Test
    fun theHefsekDayHasNoTicksAndABedikahFromTheEntryScreenFindsItsPlace() {
        store.add(sampleSeparation())
        // The afternoon of the hefsek, Dec 3, is not one of the seven days.
        now = Instant.parse("2026-12-03T21:00:00Z")
        assertTrue(todayTicks().isEmpty())
        assertTrue(model.bedikahDays(now).isEmpty())

        // On day 1, a bedikah saved from the entry screen with no slot picked fills the morning.
        now = Instant.parse("2026-12-04T15:00:00Z")
        model.press(Action.SIGHTING)
        model.pickType(EntryType.BEDIKAH)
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
        assertTrue(model.bedikahDays(now).isEmpty())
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
        assertTrue(model.bedikahDays(now).isEmpty())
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
        model.tapBedikah(tick)
        assertEquals(shailah.id, model.entry.draft?.editing)
        model.cancel()
        store.entries.answerShailah(shailah.id, ShailahOutcome.CONTINUE, null)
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
                kind = ShailahKind.STAIN,
            )
        now = Instant.parse("2026-12-05T16:00:00Z")
        assertEquals(Action.MIKVAH, model.today(now)?.view?.action)

        // Today's line opens the list even with one open; its row opens on the entry screen, as any saved entry:
        // no countdown, and only Save saves.
        model.openShailahList()
        assertEquals(Page.ShailahList, model.pages.last())
        model.openEntry(shailah.id)
        val draft = assertNotNull(model.entry.draft)
        assertEquals(shailah.id, draft.editing)
        assertNull(draft.autoSave.total)
        model.pickOutcome(ShailahOutcome.NIDDAH)
        model.pickClock(LocalTime(9, 30))
        model.setNote("Rabbi K.")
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
        assertEquals(Action.HEFSEK, model.today(now)?.view?.action)

        // Delete is the entry screen's, with Undo.
        model.openEntry(shailah.id)
        model.deleteEditing()
        assertTrue(assertNotNull(store.entries.get(shailah.id)).deleted)
        assertTrue(assertNotNull(model.justSaved).deleted)
        model.undo()
        assertFalse(assertNotNull(store.entries.get(shailah.id)).deleted)
    }

    @Test
    fun aNoteOnTheAnswerSavedBeforeJoinsTheShailahsNote() {
        val shailah =
            store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-05T15:00:00Z"), brooklyn, note = "day 2")
        store.entries.answerShailah(shailah.id, ShailahOutcome.CONTINUE, "Rabbi K.")
        model.openEntry(shailah.id)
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
        model.openShailahList()
        assertTrue(Page.ShailahList in model.pages)
        assertNull(model.entry.draft)
        assertEquals(listOf(earlier.id, later.id), model.openShailahs().map { it.id })

        // A row opens on the entry screen; closing it goes back to the list.
        model.openEntry(earlier.id)
        assertEquals(listOf(Page.ShailahList, Page.Entry), model.pages.takeLast(2))
        model.cancel()
        assertEquals(Page.ShailahList, model.pages.last())

        // A swipe answers at once, with Undo; the list closes with its last open shailah.
        model.answerNow(later.id, ShailahOutcome.CONTINUE)
        assertEquals(listOf(earlier.id), model.openShailahs().map { it.id })
        assertTrue(Page.ShailahList in model.pages)
        model.undo()
        assertEquals(2, model.openShailahs().size)
        model.answerNow(later.id, ShailahOutcome.CONTINUE)
        model.answerNow(earlier.id, ShailahOutcome.NIDDAH)
        assertTrue(model.openShailahs().isEmpty())
        assertFalse(Page.ShailahList in model.pages)
        assertEquals(ShailahOutcome.NIDDAH, store.entries.get(earlier.id)?.shailahOutcome)
    }

    @Test
    fun aDraftShailahAboutABedikahAnsweredOkPreviewsAsTheBedikah() {
        // Day 31's onah has passed with no bedikah; a shailah about it answered OK is that bedikah.
        store.add(History().apply { cycle("2027-01-03T10:00") })
        now = Instant.parse("2027-02-03T02:30:00Z")
        assertTrue(StatusLine.BedikahNeeded in assertNotNull(model.today(now)).view.lines)
        model.press(Action.SIGHTING)
        model.pickType(EntryType.SHAILAH)
        model.entry.edit { it.copy(kind = ShailahKind.BEDIKAH, outcome = ShailahOutcome.CONTINUE) }
        val preview = assertNotNull(model.previewDraft(assertNotNull(model.entry.draft)))
        assertFalse(StatusLine.BedikahNeeded in preview.lines)
    }

    @Test
    fun aShailahFromTheEntryScreenKeepsItsKindNoteAndAnswer() {
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-05T15:00:00Z")
        model.press(Action.MIKVAH)
        model.pickType(EntryType.SHAILAH)
        model.entry.edit { it.copy(kind = ShailahKind.BEDIKAH, note = "  day 2  ", outcome = ShailahOutcome.NIDDAH) }
        val draft = assertNotNull(model.entry.draft)
        // Niddah would start the count again: a hefsek comes next.
        assertEquals(Action.HEFSEK, model.previewDraft(draft)?.action)
        model.entry.submit()
        val saved = store.entries.active().single { it.type == EntryType.SHAILAH }
        assertEquals(ShailahKind.BEDIKAH, saved.shailahKind)
        assertEquals("day 2", saved.note)
        assertEquals(ShailahOutcome.NIDDAH, saved.shailahOutcome)

        // Opened again, the entry screen shows all three, and they can change.
        model.openEntry(saved.id)
        val edit = assertNotNull(model.entry.draft)
        assertEquals(ShailahKind.BEDIKAH, edit.kind)
        assertEquals("day 2", edit.note)
        assertEquals(ShailahOutcome.NIDDAH, edit.outcome)
        model.entry.edit { it.copy(outcome = ShailahOutcome.PENDING, note = "") }
        model.entry.submit()
        assertEquals(ShailahOutcome.PENDING, store.entries.get(saved.id)?.shailahOutcome)
        assertNull(store.entries.get(saved.id)?.note)
        assertEquals(1, model.openShailahs().size)
    }

    @Test
    fun shailahIsNotOfferedBeforeTheHefsek() {
        store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-29T15:00:00Z"), brooklyn)
        now = Instant.parse("2026-11-30T15:00:00Z")
        assertEquals(Action.HEFSEK, model.today(now)?.view?.action)
        model.press(Action.HEFSEK)
        assertFalse(EntryType.SHAILAH in assertNotNull(model.entry.draft).types)
        model.cancel()
        model.press(Action.SIGHTING)
        assertTrue(EntryType.SHAILAH in assertNotNull(model.entry.draft).types)
    }

    @Test
    fun aDayShownFromTodayOpensItsCardAndBackReturnsToToday() {
        val day = LocalDate(2027, 1, 20)
        model.showDay(day)
        assertEquals(Tab.Calendar, model.tab)
        assertEquals(day, model.calendarDay)
        assertFalse(back())
        assertEquals(Tab.Today, model.tab)
        assertNull(model.calendarDay)
        assertTrue(back())
    }

    @Test
    fun closingADayShownFromTodayReturnsToToday() {
        model.showDay(LocalDate(2026, 12, 20))
        model.closeDay()
        assertEquals(Tab.Today, model.tab)
        // Opened from the calendar itself, closing the card stays there.
        model.selectTab(Tab.Calendar)
        model.calendarDay = LocalDate(2026, 12, 20)
        model.closeDay()
        assertEquals(Tab.Calendar, model.tab)
        assertNull(model.calendarDay)
    }

    @Test
    fun backOnAnotherTabGoesToTodayAndOnlyTodayLeavesBackToThePhone() {
        for (tab in Tab.entries - Tab.Today) {
            model.selectTab(tab)
            assertFalse(back())
            assertEquals(Tab.Today, model.tab)
        }
        assertTrue(back())
    }

    @Test
    fun backOnTheCalendarClosesTheDayBeforeGoingToToday() {
        model.selectTab(Tab.Calendar)
        model.calendarDay = LocalDate(2026, 12, 20)
        assertFalse(back())
        assertEquals(Tab.Calendar, model.tab)
        assertNull(model.calendarDay)
        assertFalse(back())
        assertEquals(Tab.Today, model.tab)
    }

    @Test
    fun backOnZmanimGoesToTodayAndKeepsAnotherCity() {
        model.selectTab(Tab.Zmanim)
        model.zmanimPlace = jerusalem
        assertFalse(back())
        assertEquals(Tab.Today, model.tab)
        assertEquals(jerusalem, model.zmanimPlace)
    }

    @Test
    fun holdingBackPausesTheCountdownSoBackSavesNothing() {
        model.pastFirstRun().press(Action.SIGHTING)
        assertTrue(assertNotNull(model.entry.draft).autoSave.running)
        assertFalse(pressBack(model) { model.entry.tick(1.hours) })
        assertNull(model.entry.draft)
        assertTrue(store.entries.active().isEmpty())
        assertNull(model.justSaved)
    }

    @Test
    fun backCancelsAnOpenEntryLikeItsCloseButton() {
        model.press(Action.SIGHTING)
        assertFalse(back())
        assertNull(model.entry.draft)
        assertTrue(store.entries.active().isEmpty())
        assertNull(model.justSaved)
    }

    @Test
    fun pickingATabPutsItOverTodayAndTodayAlone() {
        model.selectTab(Tab.Calendar)
        model.selectTab(Tab.Zmanim)
        assertEquals(listOf(Page.Home(Tab.Today), Page.Home(Tab.Zmanim)), model.pages)
        model.selectTab(Tab.Today)
        assertEquals(listOf(Page.Home(Tab.Today)), model.pages)
    }

    @Test
    fun pagesStackInTheOrderTheyOpen() {
        store.add(sampleSeparation())
        now = Instant.parse("2026-12-06T15:00:00Z")
        model.openBedikahWeek()
        model.askAboutBedikah(model.bedikahDays(now).first())
        assertEquals(listOf(Page.BedikahWeek, Page.Entry), model.pages.takeLast(2))
        model.cancel()
        assertEquals(Page.BedikahWeek, model.pages.last())
    }

    @Test
    fun aDraftsPageIsOnTheStackExactlyWhileItsDraftIsOpen() {
        val (shailah, _) = twoOpenShailahs()
        val steps =
            listOf(
                { model.press(Action.SIGHTING) },
                model::cancel,
                { model.press(Action.SIGHTING) },
                model.entry::submit,
                {
                    model.openEntry(
                        store.entries
                            .active()
                            .first()
                            .id,
                    )
                },
                model::deleteEditing,
                { model.press(Action.SIGHTING) },
                model::leaveApp,
                { model.openEntry(shailah.id) },
                model::cancel,
                { model.openEntry(shailah.id) },
                { model.pickOutcome(ShailahOutcome.CONTINUE) },
                model.entry::submit,
                // A tab or a day picked while a draft's page slides in closes the draft with its page.
                { model.press(Action.SIGHTING) },
                { model.selectTab(Tab.Calendar) },
                { model.openEntry(shailah.id) },
                { model.showDay(LocalDate(2026, 12, 6)) },
            )
        for (step in steps) {
            step()
            assertEquals(model.entry.draft != null, Page.Entry in model.pages)
        }
        assertEquals(ShailahOutcome.CONTINUE, store.entries.get(shailah.id)?.shailahOutcome)
    }

    @Test
    fun answeringOrDeletingTheLastOpenShailahFromTheListClosesTheEntryScreenAndTheList() {
        val (earlier, later) = twoOpenShailahs()
        model.openShailahList()
        model.answerNow(later.id, ShailahOutcome.CONTINUE)
        model.openEntry(earlier.id)
        model.pickOutcome(ShailahOutcome.CONTINUE)
        model.entry.submit()
        assertEquals(listOf(Page.Home(Tab.Today)), model.pages)

        // Deleted instead, with Undo on Today.
        store.entries.answerShailah(earlier.id, ShailahOutcome.PENDING)
        model.openShailahList()
        model.openEntry(earlier.id)
        model.deleteEditing()
        assertEquals(listOf(Page.Home(Tab.Today)), model.pages)
        assertTrue(assertNotNull(model.justSaved).deleted)
    }

    @Test
    fun backClosesTheTopPageAsItsButtonDoes() {
        model.selectTab(Tab.Settings)
        model.open(Card(CardKind.MINHAG))
        val settings = listOf(Page.Home(Tab.Today), Page.Home(Tab.Settings))
        assertEquals(settings + Page.Setting(Card(CardKind.MINHAG)), model.pages)
        model.back()
        assertEquals(settings, model.pages)
        model.back()
        assertEquals(listOf(Page.Home(Tab.Today)), model.pages)
        model.back()
        assertEquals(listOf(Page.Home(Tab.Today)), model.pages)
    }

    /** Two synthetic open shailahs in the seven days, the earlier first. */
    private fun twoOpenShailahs(): Pair<StoredEntry, StoredEntry> {
        store.add(sampleSeparation())
        val later = store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-06T15:00:00Z"), brooklyn)
        val earlier = store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-05T15:00:00Z"), brooklyn)
        now = Instant.parse("2026-12-06T16:00:00Z")
        return earlier to later
    }
}
