package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpOffset
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.SettingScope
import app.fortyseah.data.SettingsRepository
import app.fortyseah.data.StoredEntry
import app.fortyseah.design.res.ok
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.time.Onah
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.ui.entry.SavedDialog
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answer_ok
import app.fortyseah.ui.res.delete_title
import app.fortyseah.ui.res.entry_delete
import app.fortyseah.ui.res.entry_night_of
import app.fortyseah.ui.res.location_off_note
import app.fortyseah.ui.res.saved_edit
import app.fortyseah.ui.res.saved_title
import app.fortyseah.ui.res.where_title
import app.fortyseah.ui.text.checkOffReminder
import app.fortyseah.ui.text.scheduledReminders
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.timeText
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** The one window that confirms every saved entry, and what waits for it (synthetic history). */
class ConfirmationTest : ScreenshotTests() {
    // Day 3 of the seven days, 10 AM in Brooklyn.
    private val now = Instant.parse("2026-12-06T15:00:00Z")
    private val clock = TestClock(now)
    private val store = freshStore(clock).also { it.add(sampleSeparation()) }
    private val platform =
        object : Platform {
            override val canRequestLocation = true
            override var locationAllowed = true
        }

    private fun reopened() = AppModel(store, platform, clock)

    private val model = reopened().pastFirstRun()

    private val title by lazy { string(Res.string.saved_title) }
    private val confirm by lazy { string(DesignRes.string.ok) }

    private fun openShailah() = store.entries.add(EntryType.SHAILAH, now - 2.hours, brooklyn)

    /** What [save] added or changed waits, all of it, until it is confirmed. */
    private fun waitsAfter(
        way: String,
        save: () -> Unit,
    ): List<StoredEntry> {
        val before = store.entries.active().toSet()
        save()
        val made = store.entries.active().toSet() - before
        assertTrue(made.isNotEmpty(), way)
        assertEquals(made, model.confirming.toSet(), way)
        return model.confirming.also {
            model.confirmed()
            assertTrue(model.confirming.isEmpty(), way)
        }
    }

    @Test
    fun everyWayOfSavingAnEntryWaitsToBeConfirmed() {
        waitsAfter("a bedikah checked off") { model.checkOff(BedikahSlot.OfDay(2), LocalDate(2026, 12, 5)) }
        waitsAfter("a missed day") { model.answerMissingBedikah(LocalDate(2026, 12, 4), checked = false) }
        val shailah = openShailah()
        waitsAfter("an answered shailah") { model.answerNow(shailah.id, ShailahOutcome.CONTINUE) }
        val made =
            waitsAfter("a new entry") {
                model.press(Action.SIGHTING)
                model.leaveApp()
            }.single()
        waitsAfter("an edited entry") {
            clock.advance(1.hours)
            model.openEntry(made.id)
            model.setNote("Synthetic")
            model.entry.submit()
        }
        waitsAfter("past periods") {
            model.savePastPeriods(listOf(PastPeriod(LocalDate(2026, 10, 25), Onah.DAY)), wentToMikvah = false)
        }
    }

    @Test
    fun anEditOrAnswerThatChangedNothingStillWaits() {
        val shailah = openShailah()
        model.openEntry(shailah.id)
        model.entry.submit()
        assertEquals(listOf(shailah), model.confirming)
        model.confirmed()
        model.answerNow(shailah.id, ShailahOutcome.PENDING)
        assertEquals(listOf(shailah), model.confirming)
    }

    @Test
    fun theWindowOutlivesTheAppBeingStopped() {
        model.checkOff(BedikahSlot.OfDay(1))
        assertEquals(EntryType.BEDIKAH, model.confirming.single().type)
        assertEquals(model.confirming, reopened().confirming)
    }

    @Test
    fun aRemindersDoneInAFreshProcessWaitsForTheAppToOpen() =
        runBlocking {
            val done = scheduledReminders(model, uses24HourClock = false).firstNotNullOf { it.done }
            reopened().checkOffReminder(done)
            assertEquals(EntryType.BEDIKAH, reopened().confirming.single().type)
        }

    @Test
    fun severalWaitingShowOneAfterAnother() {
        model.checkOff(BedikahSlot.OfDay(1))
        model.checkOff(BedikahSlot.OfDay(2))
        drawingApp(model) {
            assertEquals(BedikahSlot.OfDay(1), model.confirming.single().bedikahSlot)
            tap(confirm)
            assertEquals(BedikahSlot.OfDay(2), model.confirming.single().bedikahSlot)
            assertTrue(title in texts())
            tap(confirm)
            assertFalse(title in texts())
        }
        assertTrue(model.confirming.isEmpty())
    }

    @Test
    fun anEntrySavedThenEditedWaitsOnce() {
        model.checkOff(BedikahSlot.OfDay(1))
        model.openEntry(model.confirming.single().id)
        model.entry.submit()
        model.confirmed()
        assertTrue(model.confirming.isEmpty())
    }

    @Test
    fun aWaitingEntryThatIsGoneIsSkipped() {
        model.checkOff(BedikahSlot.OfDay(1))
        store.entries.delete(model.confirming.single().id)
        assertTrue(model.confirming.isEmpty())
        store.settings.put(AppModel.TO_CONFIRM_KEY, JsonPrimitive("x"))
        assertTrue(model.confirming.isEmpty())
    }

    @Test
    fun deletingAndRestoringAnEntryAsksNothing() {
        model.checkOff(BedikahSlot.OfDay(1))
        val id = model.confirming.single().id
        model.openEntry(id)
        model.deleteEditing()
        assertTrue(model.confirming.isEmpty())
        model.restore(id)
        assertTrue(model.confirming.isEmpty())
    }

    @Test
    fun pastPeriodsSavedTogetherWaitAsOne() {
        val periods = listOf(LocalDate(2026, 10, 25), LocalDate(2026, 9, 27)).map { PastPeriod(it, Onah.DAY) }
        val count = store.entries.active().size
        model.savePastPeriods(periods, wentToMikvah = true)
        assertEquals(store.entries.active().size - count, model.confirming.size)
        assertEquals(2, model.confirming.count { it.type == EntryType.SIGHTING })
        drawingApp(model) {
            assertTrue("2 past periods" in texts())
            assertTrue(checkNotNull(brooklyn.label) in texts())
            assertFalse(string(Res.string.saved_edit) in texts())
        }
        model.confirmed()
        assertTrue(model.confirming.isEmpty())
        // Saved already, so there is nothing new to confirm.
        model.savePastPeriods(periods, wentToMikvah = true)
        assertTrue(model.confirming.isEmpty())
    }

    @Test
    fun whatWaitsNeverLeavesThePhone() {
        model.checkOff(BedikahSlot.OfDay(1))
        assertEquals(SettingScope.DEVICE, SettingsRepository.scopeOf(AppModel.TO_CONFIRM_KEY))
        assertFalse(AppModel.TO_CONFIRM_KEY in RecordsFile.write(store))
    }

    @Test
    fun theWindowWaitsBehindTheAppLock() {
        model.setFlag(Flag.APP_LOCK, true)
        val locked = reopened()
        locked.checkOff(BedikahSlot.OfDay(1))
        drawingApp(locked) {
            assertFalse(title in texts())
            locked.unlock()
            render()
            assertTrue(title in texts())
        }
    }

    @Test
    fun theWindowWaitsBehindTheEntryScreenAndWhereAreYou() {
        model.checkOff(BedikahSlot.OfDay(1))
        drawingApp(model) {
            for (open in listOf({ model.press(Action.SIGHTING) }, { model.open(Card(CardKind.WHERE)) })) {
                open()
                render()
                assertFalse(title in texts(), "${model.pages.last()}")
                model.back()
                render()
                assertTrue(title in texts(), "${model.pages.last()}")
            }
        }
    }

    @Test
    fun theWindowWaitsUntilAPlaceIsKnown() {
        model.checkOff(BedikahSlot.OfDay(1))
        store.settings.remove(LocationSource.CHOSEN.key)
        drawingApp(reopened()) {
            assertTrue(string(Res.string.where_title) in texts())
            assertFalse(title in texts())
        }
    }

    @Test
    fun backDoesNotCloseTheWindow() {
        model.selectTab(Tab.Settings)
        model.checkOff(BedikahSlot.OfDay(1))
        drawingApp(model) {
            pressBack()
            render()
            assertTrue(title in texts())
        }
        assertEquals(1, model.confirming.size)
        assertEquals(Tab.Settings, model.tab)
    }

    @Test
    fun editOpensTheEntryAndDropsTheWindow() {
        model.checkOff(BedikahSlot.OfDay(1))
        val id = model.confirming.single().id
        drawingApp(model) { tap(string(Res.string.saved_edit)) }
        assertEquals(id, model.entry.draft?.editing)
        assertTrue(model.confirming.isEmpty())
    }

    @Test
    fun anEntryFromTheDayCardIsConfirmedOverTheCard() {
        model.selectTab(Tab.Calendar)
        val day = LocalDate(2026, 12, 6)
        model.calendarDay = day
        drawingApp(model) {
            model.tapBedikah(assertNotNull(model.today()).ticks.first())
            render()
            tap(string(Res.string.saved_edit))
            assertNull(model.calendarDay, "the card would cover the entry")
            model.cancel()
            model.calendarDay = day
            model.press(Action.SIGHTING)
            render()
            model.entry.submit()
            render()
            tap(confirm)
            assertTrue(model.confirming.isEmpty(), "the tap reached the window, not the card")
            assertEquals(day, model.calendarDay)
        }
    }

    @Test
    fun withLocationOffTheWindowSaysSo() {
        model.checkOff(BedikahSlot.OfDay(1))
        val note = string(Res.string.location_off_note)
        drawingApp(model) { assertFalse(note in texts()) }
        platform.locationAllowed = false
        drawingApp(model) { assertTrue(note in texts()) }
    }

    @Test
    fun deleteAsksFirst() {
        model.checkOff(BedikahSlot.OfDay(1))
        val id = model.confirming.single().id
        model.editConfirming()
        val delete = string(Res.string.entry_delete)
        drawingApp(model) {
            tap(delete)
            assertTrue(string(Res.string.delete_title) in texts())
            assertTrue(store.entries.active().any { it.id == id })
            tap(delete)
        }
        assertEquals(listOf(id), model.recentlyDeleted().map { it.id })
        assertTrue(model.confirming.isEmpty())
    }

    /** The texts of the window for a new entry of [type] at [at]. */
    private fun shownFor(
        type: EntryType,
        at: Instant,
    ): List<String> {
        val entry = store.entries.add(type, at, brooklyn)
        return textsDrawn { Saved(listOf(entry), locationOff = false) }
    }

    @Test
    fun aHefsekShowsItsDayAndNoTime() {
        // After sunset on the 3rd, a hefsek is of the 4th.
        val at = Instant.parse("2026-12-03T23:00:00Z")
        val texts = shownFor(EntryType.HEFSEK, at)
        assertTrue(composed { keep -> keep(shortDateText(LocalDate(2026, 12, 4))) } in texts, "$texts")
        val time = composed { keep -> keep(timeText(at, brooklyn.timeZone)) }
        assertTrue(texts.none { time in it }, "$texts")
    }

    @Test
    fun aMikvahShowsItsNight() {
        val texts = shownFor(EntryType.MIKVAH, Instant.parse("2026-12-11T02:00:00Z"))
        assertTrue(string(Res.string.entry_night_of) in texts, "$texts")
    }

    @Test
    fun theWindowDrawsInEveryLanguage() {
        val answered = store.entries.answerShailah(openShailah().id, ShailahOutcome.CONTINUE)
        val mikvah = store.entries.add(EntryType.MIKVAH, Instant.parse("2026-12-11T02:00:00Z"), brooklyn)
        // A tap outside changes nothing; after it the window has faded in.
        val outside = DpOffset.Zero
        inEveryLanguage { suffix, rtl ->
            mapOf(
                "shailah" to listOf(answered),
                "mikvah" to listOf(mikvah),
                "periods" to store.entries.active(),
            ).forEach { (name, entries) ->
                lightAndDark("saved-$name-$suffix", rtl, tap = outside) { Saved(entries) }
            }
            assertTrue(string(Res.string.answer_ok) in textsDrawn { Saved(listOf(answered)) }, "the answer in $suffix")
            themed("saved-large-text-$suffix", rtl, fontScale = LARGEST_FONT, tap = outside) { Saved(listOf(answered)) }
        }
    }

    @Composable
    private fun Saved(
        entries: List<StoredEntry>,
        locationOff: Boolean = true,
    ) = SavedDialog(entries, model::entryDay, locationOff, {}, {})
}
