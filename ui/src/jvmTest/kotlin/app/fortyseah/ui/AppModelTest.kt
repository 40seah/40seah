package app.fortyseah.ui

import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ShailahKind
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.TickState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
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
    private val model = AppModel(store, platform, clock).also { it.currentPlace = brooklyn }

    private fun todayTicks() = assertNotNull(model.today(now)).ticks

    /** The bedikos on the day card of [day] December 2026. */
    private fun card(day: Int) = assertNotNull(model.day(LocalDate(2026, 12, day), now)).bedikos

    @Test
    fun thePressTimeIsTheEntryTimeAndTheCountdownSavesIt() {
        model.press(Action.SIGHTING)
        val draft = assertNotNull(model.draft)
        assertEquals(now, draft.at)
        assertEquals(EntryType.SIGHTING, draft.type)
        // 10 seconds by default, doubled by the accessibility timeout.
        assertEquals(20.seconds, draft.autoSave.total)
        now += 5.minutes
        repeat(199) { model.tick(0.1.seconds) }
        assertNotNull(model.draft)
        model.tick(0.2.seconds)
        assertNull(model.draft)
        val saved = store.entries.active().single()
        assertEquals(Instant.parse("2026-11-29T15:00:00Z"), saved.at)
        assertEquals(EntryType.SIGHTING, model.justSaved?.entry?.type)
    }

    @Test
    fun anEditPausesAndOnlySubmitSaves() {
        model.press(Action.SIGHTING)
        model.edit { it.copy(type = EntryType.BEDIKAH) }
        repeat(100) { model.tick(1.seconds) }
        model.leaveApp()
        assertNotNull(model.draft)
        assertTrue(store.entries.active().isEmpty())
        model.submit()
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
        assertNull(model.draft)
        assertEquals(1, store.entries.active().size)
    }

    @Test
    fun undoMovesTheEntryToRecentlyDeleted() {
        model.press(Action.SIGHTING)
        model.submit()
        model.undo()
        assertTrue(store.entries.active().isEmpty())
        assertEquals(1, store.entries.recentlyDeleted().size)
        assertNull(model.justSaved)
    }

    @Test
    fun undoIsOfferedForItsTimeFromTheSaveWhateverIsOnScreen() {
        model.press(Action.SIGHTING)
        model.submit()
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
        assertFalse(assertNotNull(model.draft).timeChosen)
        model.pickClock(LocalTime(9, 30))
        assertEquals(Instant.parse("2026-11-24T14:30:00Z"), model.draft?.at)
        assertTrue(model.draft!!.timeChosen)
        model.pickDate(LocalDate(2026, 11, 23))
        assertEquals(Instant.parse("2026-11-23T14:30:00Z"), model.draft?.at)
    }

    @Test
    fun aMikvahFromAPastDayIsThatNightsMikvah() {
        model.pressOn(LocalDate(2026, 11, 24), Action.SIGHTING)
        model.pickType(EntryType.MIKVAH)
        val draft = assertNotNull(model.draft)
        assertTrue(draft.timeChosen)
        // Half an hour after nightfall (72 minutes after sunset) that evening in Brooklyn.
        assertEquals(model.mikvahTime(LocalDate(2026, 11, 24), brooklyn), draft.at)
        assertTrue(draft.at > Instant.parse("2026-11-24T23:00:00Z"))
        assertTrue(draft.at < Instant.parse("2026-11-25T00:00:00Z"))
        // Tonight's mikvah is never saved later than now.
        assertEquals(now, model.mikvahTime(LocalDate(2026, 11, 29), brooklyn))
    }

    @Test
    fun aSavedEntryCanBeChangedOrDeletedAndBroughtBack() {
        model.press(Action.SIGHTING)
        model.submit()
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
        val draft = assertNotNull(model.draft)
        assertEquals(id, draft.editing)
        assertNull(draft.autoSave.total)
        model.pickClock(LocalTime(9, 0))
        model.submit()
        assertNull(model.draft)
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
        model.currentPlace = null
        model.press(Action.SIGHTING)
        model.submit()
        model.leaveApp()
        assertTrue(store.entries.active().isEmpty())
        model.edit { it.copy(place = brooklyn) }
        model.submit()
        assertEquals(1, store.entries.active().size)
    }

    @Test
    fun autoSaveOffMeansSubmitOnly() {
        store.settings.put(AutoSave.SETTING_KEY, JsonPrimitive(0))
        model.press(Action.SIGHTING)
        assertNull(model.draft?.autoSave?.total)
        model.leaveApp()
        assertNotNull(model.draft)
    }

    @Test
    fun theTodayScreenFollowsTheEntries() {
        assertEquals(Action.SIGHTING, model.today(now)?.view?.action)
        model.press(Action.SIGHTING)
        model.submit()
        assertEquals(Action.HEFSEK, model.today(now)?.view?.action)
    }

    @Test
    fun bedikosAreCheckedOffFromTodayAndTheWeek() {
        store.addSampleSeparation()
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
        val ask = assertNotNull(model.draft)
        assertEquals(ShailahKind.BEDIKAH, ask.kind)
        assertEquals(BedikahSlot.OfDay(1), ask.slot)
        assertEquals(LocalDate(2026, 12, 4), ask.at.toLocalDateTime(brooklyn.timeZone).date)
        assertNull(ask.autoSave.total)
        model.cancel()
        // With none of the day's bedikos open, it is that day's with the time still to choose.
        model.checkOff(BedikahSlot.OfDay(1), LocalDate(2026, 12, 4))
        model.askAboutBedikah(model.bedikahDays(now).first())
        val none = assertNotNull(model.draft)
        assertNull(none.slot)
        assertFalse(none.timeChosen)
        assertEquals(LocalDate(2026, 12, 4), none.at.toLocalDateTime(brooklyn.timeZone).date)
        model.cancel()

        // Once is enough: Done on a reminder for a bedikah already checked off saves nothing.
        val count = store.entries.active().size
        model.checkOff(BedikahSlot.OfDay(1), LocalDate(2026, 12, 6))
        assertEquals(count, store.entries.active().size)

        // Switched off, Today shows no ticks; the week stays.
        model.setBedikahTicksShown(false)
        assertTrue(todayTicks().isEmpty())
    }

    @Test
    fun aTickAfterSunsetIsMarkedEverywhere() {
        store.addSampleSeparation()
        // Sunday 6 December in Brooklyn: the afternoon bedikah at 3 PM, before sunset, has no hint.
        now = Instant.parse("2026-12-06T20:00:00Z")
        model.tapBedikah(todayTicks()[1])
        // The morning one ticked at 6 PM, after sunset: saved as she ticked it, with the quiet hint (decided Dec 13).
        now = Instant.parse("2026-12-06T23:00:00Z")
        model.tapBedikah(todayTicks()[0])
        val marks = listOf(true, false)
        assertEquals(marks, todayTicks().map { it.afterSunset })
        val week = model.bedikahDays(now).last()
        assertEquals(marks, week.ticks.map { it.afterSunset })
        assertEquals(marks, card(6).map { it.afterSunset })
        assertTrue(todayTicks().all { it.state == TickState.DONE })
    }

    @Test
    fun theHefsekDayHasNoTicksAndABedikahFromTheEntryScreenFindsItsPlace() {
        store.addSampleSeparation()
        // The afternoon of the hefsek, Dec 3, is not one of the seven days.
        now = Instant.parse("2026-12-03T21:00:00Z")
        assertTrue(todayTicks().isEmpty())
        assertTrue(model.bedikahDays(now).isEmpty())

        // On day 1, a bedikah saved from the entry screen with no slot picked fills the morning.
        now = Instant.parse("2026-12-04T15:00:00Z")
        model.press(Action.SIGHTING)
        model.pickType(EntryType.BEDIKAH)
        model.submit()
        val saved = store.entries.active().single { it.type == EntryType.BEDIKAH }
        assertEquals(BedikahSlot.OfDay(1), saved.bedikahSlot)
    }

    @Test
    fun noBedikosToCheckOffOnceTheMikvahIsRecorded() {
        store.addSampleSeparation()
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
    fun aMikvahRecordedEarlyEndsTheSevenDaysBedikos() {
        store.addSampleSeparation()
        // Saved at 8 PM on Sunday Dec 6, day 3: Monday's Hebrew day has begun, so Sunday is the last with bedikos.
        store.entries.add(EntryType.MIKVAH, Instant.parse("2026-12-07T01:00:00Z"), brooklyn)
        now = Instant.parse("2026-12-08T15:00:00Z")
        assertTrue(todayTicks().isEmpty())
        assertTrue(model.bedikahDays(now).isEmpty())
        assertEquals(listOf(2, 0, 0), listOf(card(6), card(7), card(8)).map { it.size })
    }

    @Test
    fun aMikvahAfterMidnightEndsTheSameHebrewDay() {
        store.addSampleSeparation()
        // Saved at 12:30 AM on Monday Dec 7: the same Hebrew day as one at 8 PM Sunday, with the same result.
        store.entries.add(EntryType.MIKVAH, Instant.parse("2026-12-07T05:30:00Z"), brooklyn)
        now = Instant.parse("2026-12-08T15:00:00Z")
        assertEquals(listOf(2, 0), listOf(card(6), card(7)).map { it.size })
    }

    @Test
    fun aShailahAboutABedikahHoldsItsTickUntilAnswered() {
        store.addSampleSeparation()
        now = Instant.parse("2026-12-05T15:00:00Z")
        val shailah =
            store.entries.add(EntryType.SHAILAH, now, brooklyn, kind = ShailahKind.BEDIKAH, slot = BedikahSlot.OfDay(1))
        val tick = todayTicks().first()
        assertEquals(TickState.QUESTION, tick.state)
        store.entries.answerShailah(shailah.id, ShailahOutcome.CONTINUE, null)
        assertEquals(TickState.DONE, todayTicks().first().state)
    }

    /** A sighting and a hefsek, so the seven days are running from Dec 4. */
    @Test
    fun aPendingShailahOpensItsCardAndTheCountdownSavesTheAnswer() {
        store.addSampleSeparation()
        val shailah =
            store.entries.add(
                EntryType.SHAILAH,
                Instant.parse("2026-12-05T15:00:00Z"),
                brooklyn,
                kind = ShailahKind.STAIN,
            )
        now = Instant.parse("2026-12-05T16:00:00Z")
        assertEquals(Action.SHAILAH, model.today(now)?.view?.action)
        model.press(Action.SHAILAH)
        val card = assertNotNull(model.answering)
        assertEquals(shailah.id, card.shailah.id)
        assertFalse(card.fromList)
        assertFalse(card.complete)
        assertNotNull(model.previewAnswer(shailah.id, ShailahOutcome.NIDDAH))

        // Picking an answer starts the countdown; typing a note pauses it, and only Save saves then.
        model.pickAnswer(ShailahOutcome.CONTINUE)
        assertEquals(20.seconds, model.answering?.autoSave?.total)
        model.editAnswerNote("Rabbi K.")
        repeat(300) { model.tickAnswer(0.1.seconds) }
        assertNotNull(model.answering)
        model.submitAnswer()
        assertNull(model.answering)
        val saved = assertNotNull(store.entries.get(shailah.id))
        assertEquals(ShailahOutcome.CONTINUE, saved.shailahOutcome)
        assertEquals("Rabbi K.", saved.answerNote)
        assertEquals(Action.MIKVAH, model.today(now)?.view?.action)

        // Undo puts the shailah back as it was: open, with no note.
        assertEquals(ShailahOutcome.CONTINUE, model.justSaved?.answered?.saved)
        model.undo()
        assertEquals(ShailahOutcome.PENDING, store.entries.get(shailah.id)?.shailahOutcome)
        assertNull(store.entries.get(shailah.id)?.answerNote)
        assertEquals(Action.SHAILAH, model.today(now)?.view?.action)
    }

    @Test
    fun theCardSavesWhenItsCountdownEndsOrTheAppIsLeft() {
        store.addSampleSeparation()
        val first = store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-05T15:00:00Z"), brooklyn)
        now = Instant.parse("2026-12-05T16:00:00Z")
        model.openAnswer(first.id)
        model.pickAnswer(ShailahOutcome.NIDDAH)
        repeat(201) { model.tickAnswer(0.1.seconds) }
        assertNull(model.answering)
        assertEquals(ShailahOutcome.NIDDAH, store.entries.get(first.id)?.shailahOutcome)
        // Niddah counts as a sighting at the shailah's time: a new hefsek comes next.
        assertEquals(Action.HEFSEK, model.today(now)?.view?.action)

        // An answer saved before opens with it; changing it has no countdown and saves with Save.
        model.openAnswer(first.id)
        assertEquals(ShailahOutcome.NIDDAH, model.answering?.outcome)
        model.pickAnswer(ShailahOutcome.CONTINUE)
        assertNull(model.answering?.autoSave?.total)
        model.leaveApp()
        assertEquals(ShailahOutcome.NIDDAH, store.entries.get(first.id)?.shailahOutcome)
        model.returnToApp()
        model.submitAnswer()
        assertEquals(ShailahOutcome.CONTINUE, store.entries.get(first.id)?.shailahOutcome)

        // Leaving the app while the countdown runs saves at once.
        val second = store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-05T17:00:00Z"), brooklyn)
        model.openAnswer(second.id)
        model.pickAnswer(ShailahOutcome.CONTINUE)
        model.leaveApp()
        assertNull(model.answering)
        assertEquals(ShailahOutcome.CONTINUE, store.entries.get(second.id)?.shailahOutcome)
    }

    @Test
    fun severalOpenShailosOpenTheirListOldestFirst() {
        store.addSampleSeparation()
        val later = store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-06T15:00:00Z"), brooklyn)
        val earlier = store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-05T15:00:00Z"), brooklyn)
        now = Instant.parse("2026-12-06T16:00:00Z")
        model.press(Action.SHAILAH)
        assertTrue(model.shailahList)
        assertNull(model.answering)
        assertEquals(listOf(earlier.id, later.id), model.openShailahs().map { it.id })

        // A row opens its card; the arrows step through the list.
        model.openAnswer(earlier.id, fromList = true)
        assertEquals(false to true, model.answerNeighbours())
        model.moveAnswer(1)
        assertEquals(later.id, model.answering?.shailah?.id)
        assertEquals(true to false, model.answerNeighbours())
        model.moveAnswer(1)
        assertEquals(later.id, model.answering?.shailah?.id)
        // "Not yet" goes back to the list.
        model.cancel()
        assertTrue(model.shailahList)

        // A swipe answers at once, with Undo; the list closes with its last open shailah.
        model.answerNow(later.id, ShailahOutcome.CONTINUE)
        assertEquals(listOf(earlier.id), model.openShailahs().map { it.id })
        assertTrue(model.shailahList)
        model.undo()
        assertEquals(2, model.openShailahs().size)
        model.answerNow(later.id, ShailahOutcome.CONTINUE)
        model.answerNow(earlier.id, ShailahOutcome.NIDDAH)
        assertTrue(model.openShailahs().isEmpty())
        assertFalse(model.shailahList)
        assertEquals(ShailahOutcome.NIDDAH, store.entries.get(earlier.id)?.shailahOutcome)
    }

    @Test
    fun aShailahFromTheEntryScreenKeepsItsKindNoteAndAnswer() {
        store.addSampleSeparation()
        now = Instant.parse("2026-12-05T15:00:00Z")
        model.press(Action.MIKVAH)
        model.pickType(EntryType.SHAILAH)
        model.edit { it.copy(kind = ShailahKind.BEDIKAH, note = "  day 2  ", outcome = ShailahOutcome.NIDDAH) }
        val draft = assertNotNull(model.draft)
        // Niddah would start the count again: a hefsek comes next.
        assertEquals(Action.HEFSEK, model.previewDraft(draft)?.action)
        model.submit()
        val saved = store.entries.active().single { it.type == EntryType.SHAILAH }
        assertEquals(ShailahKind.BEDIKAH, saved.shailahKind)
        assertEquals("day 2", saved.note)
        assertEquals(ShailahOutcome.NIDDAH, saved.shailahOutcome)

        // Opened again, the entry screen shows all three, and they can change.
        model.openEntry(saved.id)
        val edit = assertNotNull(model.draft)
        assertEquals(ShailahKind.BEDIKAH, edit.kind)
        assertEquals("day 2", edit.note)
        assertEquals(ShailahOutcome.NIDDAH, edit.outcome)
        model.edit { it.copy(outcome = ShailahOutcome.PENDING, note = "") }
        model.submit()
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
        assertFalse(EntryType.SHAILAH in assertNotNull(model.draft).mainTypes)
        model.cancel()
        model.press(Action.SIGHTING)
        assertTrue(EntryType.SHAILAH in assertNotNull(model.draft).mainTypes)
    }

    @Test
    fun aDayShownFromTodayOpensItsCardAndBackReturnsToToday() {
        val day = LocalDate(2027, 1, 20)
        model.showDay(day)
        assertEquals(Tab.Calendar, model.tab)
        assertEquals(day, model.calendarDay)
        // The model's clock is in November.
        assertEquals(2, model.monthsAway(day, hebrew = false))
        assertTrue(model.hasOverlay)
        model.back()
        assertEquals(Tab.Today, model.tab)
        assertNull(model.calendarDay)
        assertFalse(model.hasOverlay)
    }

    @Test
    fun closingADayShownFromTodayReturnsToToday() {
        model.showDay(LocalDate(2026, 12, 20))
        model.closeDay()
        assertEquals(Tab.Today, model.tab)
        assertFalse(model.hasOverlay)
        // Opened from the calendar itself, closing the card stays there.
        model.selectTab(Tab.Calendar)
        model.calendarDay = LocalDate(2026, 12, 20)
        model.closeDay()
        assertEquals(Tab.Calendar, model.tab)
        assertNull(model.calendarDay)
    }

    @Test
    fun pickingATabYourselfLeavesBackToThePhone() {
        model.showDay(LocalDate(2026, 12, 20))
        model.selectTab(Tab.Calendar)
        assertFalse(model.hasOverlay)
    }
}
