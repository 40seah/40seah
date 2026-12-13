package app.fortyseah.ui

import app.fortyseah.data.LocalStore
import app.fortyseah.data.openDriver
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.AutoSave
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class AppModelTest {
    // The store's own clock stays put; the model's is moved with `now`.
    private val store = testStore(TestClock(Instant.parse("2026-11-29T15:00:00Z")))
    private val clock = TestClock(Instant.parse("2026-11-29T15:00:00Z"))
    private var now: Instant by clock::time
    private val platform =
        object : Platform {
            // Doubles every timeout, like a user who asked for more time to act.
            override fun accessibilityTimeout(millis: Long): Long = millis * 2
        }
    private val model = AppModel(store, platform, clock).also { it.currentPlace = brooklyn }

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
        assertEquals(EntryType.SIGHTING, model.justSaved?.type)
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
    fun aPendingShailahOpensItsAnswer() {
        store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-29T15:00:00Z"), brooklyn)
        store.entries.add(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z"), brooklyn)
        val shailah = store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-05T15:00:00Z"), brooklyn)
        now = Instant.parse("2026-12-05T16:00:00Z")
        assertEquals(Action.SHAILAH, model.today(now)?.view?.action)
        model.press(Action.SHAILAH)
        assertEquals(shailah.id, model.answering?.id)
        assertNotNull(model.previewAnswer(ShailahOutcome.NIDDAH))
        model.answer(ShailahOutcome.CONTINUE)
        assertEquals(ShailahOutcome.CONTINUE, store.entries.get(shailah.id)?.shailahOutcome)
        assertEquals(Action.MIKVAH, model.today(now)?.view?.action)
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
