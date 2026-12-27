package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpOffset
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.slot
import app.fortyseah.design.res.ok
import app.fortyseah.design.text.dateTimeText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.WhyLine
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapAt
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.testing.EVERY_BEDIKAH
import app.fortyseah.testing.History
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.TestPlaces.losAngeles
import app.fortyseah.testing.TestPlaces.melbourne
import app.fortyseah.testing.TestPlaces.miami
import app.fortyseah.testing.add
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.ui.entry.SavedDialog
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.model.ReminderSpan
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answer_ok
import app.fortyseah.ui.res.delete_title
import app.fortyseah.ui.res.entry_delete
import app.fortyseah.ui.res.entry_location
import app.fortyseah.ui.res.entry_night_of
import app.fortyseah.ui.res.location_off_note
import app.fortyseah.ui.res.place_search
import app.fortyseah.ui.res.saved_edit
import app.fortyseah.ui.res.saved_title
import app.fortyseah.ui.res.somewhere_else_now
import app.fortyseah.ui.res.somewhere_else_then
import app.fortyseah.ui.res.where_title
import app.fortyseah.ui.res.where_title_then
import app.fortyseah.ui.settings.EntryPlacePage
import app.fortyseah.ui.text.checkOffReminder
import app.fortyseah.ui.text.scheduledReminders
import app.fortyseah.ui.text.typeName
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.place.Location
import app.fortyseah.zmanim.ui.place.LocationSource
import app.fortyseah.zmanim.ui.place.placeLabel
import app.fortyseah.zmanim.ui.res.location_allow
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The one window that confirms every saved entry, and what waits for it (synthetic history). */
class ConfirmationTest : ScreenshotTests() {
    // Day 3 of the seven days, 10 AM in Brooklyn.
    private val now = Instant.parse("2026-12-06T15:00:00Z")
    private val clock = TestClock(now)
    private val store =
        freshStore(clock).also {
            it.add(sampleSeparation())
            it.settings.saveBedikahPlan(EVERY_BEDIKAH)
        }
    private val platform = LocationPhone(locationAllowed = true)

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
        assertEquals(made, model.saves.confirming.toSet(), way)
        return model.saves.confirming.also {
            model.saves.confirmed()
            assertTrue(model.saves.confirming.isEmpty(), way)
        }
    }

    @Test
    fun everyWayOfSavingAnEntryWaitsToBeConfirmed() {
        waitsAfter("a bedikah checked off") { model.bedikos.checkOff(BedikahSlot.OfDay(2), LocalDate(2026, 12, 5)) }
        waitsAfter("a missed day") { model.bedikos.answerMissingBedikah(LocalDate(2026, 12, 4), checked = false) }
        val shailah = openShailah()
        waitsAfter("an answered shailah") { model.shailahs.answerNow(shailah.id, ShailahOutcome.CONTINUE) }
        val made =
            waitsAfter("a new entry") {
                model.entry.press(Action.SIGHTING)
                model.leaveApp()
            }.single()
        waitsAfter("an edited entry") {
            clock.advance(1.hours)
            model.entry.openEntry(made.id)
            model.entry.setNote("Synthetic")
            model.entry.submit()
        }
        waitsAfter("past periods") {
            model.records.savePastPeriods(listOf(PastPeriod(LocalDate(2026, 10, 25), Onah.DAY)), wentToMikvah = false)
        }
    }

    /** The phone is told of a change once it is saved, so already the first time it finds all that [save] did. */
    private fun savesWhole(
        way: String,
        save: () -> Unit,
    ) {
        fun stored() = store.entries.active() to store.settings.all()
        val before = stored()
        val found = mutableSetOf<Pair<List<StoredEntry>, Map<String, JsonElement>>>()
        store.onLogged = { found += stored() }
        save()
        assertNotEquals(before, stored(), way)
        assertEquals(setOf(stored()), found, way)
    }

    @Test
    fun aSaveOfSeveralChangesIsNeverHalfSaved() {
        val periods = listOf(LocalDate(2026, 10, 25), LocalDate(2026, 9, 27)).map { PastPeriod(it, Onah.DAY) }
        savesWhole("past periods") { model.records.savePastPeriods(periods, wentToMikvah = true) }
        savesWhole("their city") { model.saves.correctPlace(miami) }
        model.entry.openEntry(openShailah().id)
        model.entry.setNote("Synthetic")
        model.entry.pickOutcome(ShailahOutcome.CONTINUE)
        savesWhole("an edited shailah and its answer") { model.entry.submit() }
        savesWhole("a bedikah checked off") { model.bedikos.checkOff(BedikahSlot.OfDay(1)) }
        val last = store.entries.active().last()
        model.entry.openEntry(last.id)
        savesWhole("a deleted entry") { model.entry.deleteEditing() }
        model.settings.setNotificationPrefs(everyReminderOn)
        savesWhole("the bedikos turned off, with their reminder") { model.settings.remindOfBedikos(BedikahPlan.NONE) }
    }

    @Test
    fun withLocationOffTheCityOfAnEntryAndWhereSheIsAreSavedTogether() {
        platform.locationAllowed = false
        model.entry.press(Action.SIGHTING)
        model.entry.pickPlace(miami)
        savesWhole("a new entry in a city she picked") { model.entry.submit() }
        assertEquals(miami, model.calendar.place())
        savesWhole("its city corrected") { model.saves.correctPlace(brooklyn) }
        assertEquals(brooklyn, model.calendar.place())
    }

    @Test
    fun anEditOrAnswerThatChangedNothingStillWaits() {
        val shailah = openShailah()
        model.entry.openEntry(shailah.id)
        model.entry.submit()
        assertEquals(listOf(shailah), model.saves.confirming)
        model.saves.confirmed()
        model.shailahs.answerNow(shailah.id, ShailahOutcome.PENDING)
        assertEquals(listOf(shailah), model.saves.confirming)
    }

    @Test
    fun theWindowOutlivesTheAppBeingStopped() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        assertEquals(
            EntryType.BEDIKAH,
            model.saves.confirming
                .single()
                .type,
        )
        assertEquals(model.saves.confirming, reopened().saves.confirming)
    }

    @Test
    fun aRemindersDoneInAFreshProcessWaitsForTheAppToOpen() =
        runBlocking {
            model.settings.setNotificationPrefs(everyReminderOn)
            val reminders = scheduledReminders(model, uses24HourClock = false, ReminderSpan.ANDROID)
            val done = reminders.firstNotNullOf { it.done }
            reopened().checkOffReminder(done)
            assertEquals(
                EntryType.BEDIKAH,
                reopened()
                    .saves.confirming
                    .single()
                    .type,
            )
        }

    @Test
    fun severalWaitingShowOneAfterAnother() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        model.bedikos.checkOff(BedikahSlot.OfDay(2))
        drawingApp(model) {
            assertEquals(
                BedikahSlot.OfDay(1),
                model.saves.confirming
                    .single()
                    .bedikahSlot,
            )
            render()
            tap(confirm)
            assertEquals(
                BedikahSlot.OfDay(2),
                model.saves.confirming
                    .single()
                    .bedikahSlot,
            )
            assertTrue(title in texts())
            tap(confirm)
            assertFalse(title in texts())
        }
        assertTrue(model.saves.confirming.isEmpty())
    }

    @Test
    fun aDoubleTapOnOkConfirmsOnlyTheWindowSheSaw() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        model.bedikos.checkOff(BedikahSlot.OfDay(2))
        drawingApp(model) {
            render()
            doubleTap(confirm)
            assertEquals(
                BedikahSlot.OfDay(2),
                model.saves.confirming
                    .single()
                    .bedikahSlot,
            )
            tap(confirm)
        }
        assertTrue(model.saves.confirming.isEmpty())
    }

    @Test
    fun aTapOutsideTheWindowAnswersNothing() {
        val entry = savedNow()
        var answers = 0
        whileComposed(content = { Saved(listOf(entry)) { answers++ } }) { scene ->
            val time = scene.settle(0)
            val tapped = scene.settle(scene.tapAt(DpOffset.Zero, time))
            assertEquals(0, answers)
            assertTrue(title in scene.texts())
            scene.tapText(confirm, tapped)
            assertEquals(1, answers, "a button does answer")
        }
    }

    @Test
    fun whatWaitsIsKeptUnderFixedKeys() {
        /** The row of the one entry [save] makes, its id left out. */
        fun kept(save: () -> Unit): String {
            save()
            val id =
                model.saves.confirming
                    .single()
                    .id
            val row = store.settings[PhoneValue.TO_CONFIRM].toString()
            model.saves.confirmed()
            return row.replace(id, "id")
        }

        fun period(
            date: LocalDate,
            onah: Onah,
        ) = kept { model.records.savePastPeriods(listOf(PastPeriod(date, onah)), wentToMikvah = false) }
        assertEquals("""[{"id":null}]""", kept { model.bedikos.checkOff(BedikahSlot.OfDay(1)) })
        assertEquals("""[{"id":{"first":"2026-12-05","second":"usual"}}]""", kept { savedForYesterday() })
        val missed = kept { model.bedikos.answerMissingBedikah(LocalDate(2026, 12, 4), checked = false) }
        assertEquals("""[{"id":{"first":"2026-12-04","second":"midday"}}]""", missed)
        val byDay = """[{"id":{"first":"2026-11-25","second":"period-by-day"}}]"""
        assertEquals(byDay, period(LocalDate(2026, 11, 25), Onah.DAY))
        val atNight = """[{"id":{"first":"2026-11-24","second":"period-at-night"}}]"""
        assertEquals(atNight, period(LocalDate(2026, 11, 24), Onah.NIGHT))
    }

    @Test
    fun aTimeChoiceThisVersionDoesNotKnowKeepsTheEntryWaitingAtItsMoment() {
        val entry = savedForYesterday()
        val row = """[{"${entry.id}":{"first":"2026-12-05","second":"unknown"}}]"""
        store.settings.put(PhoneValue.TO_CONFIRM, Json.parseToJsonElement(row))
        assertEquals(listOf(entry), model.saves.confirming)
        model.saves.correctPlace(jerusalem)
        assertEquals(
            entry.at,
            model.saves.confirming
                .single()
                .at,
        )
    }

    @Test
    fun anEntrySavedThenEditedWaitsOnce() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        model.entry.openEntry(
            model.saves.confirming
                .single()
                .id,
        )
        model.entry.submit()
        model.saves.confirmed()
        assertTrue(model.saves.confirming.isEmpty())
    }

    @Test
    fun aWaitingEntryThatIsGoneIsSkipped() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        store.entries.delete(
            model.saves.confirming
                .single()
                .id,
        )
        assertTrue(model.saves.confirming.isEmpty())
        store.settings.put(PhoneValue.TO_CONFIRM, JsonPrimitive("x"))
        assertTrue(model.saves.confirming.isEmpty())
    }

    @Test
    fun deletingAndRestoringAnEntryAsksNothing() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        val id =
            model.saves.confirming
                .single()
                .id
        model.entry.openEntry(id)
        model.entry.deleteEditing()
        assertTrue(model.saves.confirming.isEmpty())
        model.records.restore(id)
        assertTrue(model.saves.confirming.isEmpty())
    }

    @Test
    fun pastPeriodsSavedTogetherWaitAsOne() {
        val periods = listOf(LocalDate(2026, 10, 25), LocalDate(2026, 9, 27)).map { PastPeriod(it, Onah.DAY) }
        val count = store.entries.active().size
        model.records.savePastPeriods(periods, wentToMikvah = true)
        assertEquals(store.entries.active().size - count, model.saves.confirming.size)
        assertEquals(2, model.saves.confirming.count { it.type == EntryType.SIGHTING })
        drawingApp(model) {
            assertTrue("2 past periods" in texts())
            assertTrue(checkNotNull(brooklyn.label) in texts())
            assertFalse(string(Res.string.saved_edit) in texts())
        }
        model.saves.confirmed()
        assertTrue(model.saves.confirming.isEmpty())
        // Saved already, so there is nothing new to confirm.
        model.records.savePastPeriods(periods, wentToMikvah = true)
        assertTrue(model.saves.confirming.isEmpty())
    }

    @Test
    fun whatWaitsNeverLeavesThePhone() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        assertFalse(PhoneValue.TO_CONFIRM.key in RecordsFile.write(store))
    }

    @Test
    fun theWindowWaitsBehindTheAppLock() {
        model.setFlag(Flag.APP_LOCK, true)
        val locked = reopened()
        locked.bedikos.checkOff(BedikahSlot.OfDay(1))
        drawingApp(locked) {
            assertFalse(title in texts())
            locked.unlock()
            render()
            assertTrue(title in texts())
        }
    }

    @Test
    fun theWindowWaitsBehindTheEntryScreenAndWhereAreYou() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        drawingApp(model) {
            for (open in listOf({ model.entry.press(Action.SIGHTING) }, { model.pages.open(Card(CardKind.WHERE)) })) {
                open()
                render()
                assertFalse(title in texts(), "${model.pages.stack.last()}")
                model.pages.back()
                render()
                assertTrue(title in texts(), "${model.pages.stack.last()}")
            }
        }
    }

    @Test
    fun theWindowWaitsUntilAPlaceIsKnown() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        store.settings.remove(LocationSource.CHOSEN.setting)
        drawingApp(reopened()) {
            assertTrue(string(Res.string.where_title) in texts())
            assertFalse(title in texts())
        }
    }

    @Test
    fun backDoesNotCloseTheWindow() {
        model.pages.selectTab(Tab.Settings)
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        drawingApp(model) {
            pressBack()
            render()
            assertTrue(title in texts())
        }
        assertEquals(1, model.saves.confirming.size)
        assertEquals(Tab.Settings, model.pages.tab)
    }

    @Test
    fun editOpensTheEntryAndDropsTheWindow() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        val id =
            model.saves.confirming
                .single()
                .id
        drawingApp(model) {
            render()
            tap(string(Res.string.saved_edit))
        }
        assertEquals(
            id,
            model.entry.draft
                ?.editing
                ?.id,
        )
        assertTrue(model.saves.confirming.isEmpty())
    }

    @Test
    fun anEntryFromTheDayCardIsConfirmedOverTheCard() {
        model.pages.selectTab(Tab.Calendar)
        val day = LocalDate(2026, 12, 6)
        model.pages.calendarDay = day
        drawingApp(model) {
            model.bedikos.tapBedikah(assertNotNull(model.calendar.today()).ticks.first())
            render()
            tap(string(Res.string.saved_edit))
            assertNull(model.pages.calendarDay, "the card would cover the entry")
            model.entry.cancel()
            model.pages.calendarDay = day
            model.entry.press(Action.SIGHTING)
            render()
            model.entry.submit()
            render()
            tap(confirm)
            assertTrue(model.saves.confirming.isEmpty(), "the tap reached the window, not the card")
            assertEquals(day, model.pages.calendarDay)
        }
    }

    @Test
    fun withLocationOffTheWindowSaysSo() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        val note = string(Res.string.location_off_note)
        drawingApp(model) { assertFalse(note in texts()) }
        platform.locationAllowed = false
        drawingApp(model) { assertTrue(note in texts()) }
    }

    @Test
    fun deleteAsksFirst() {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        val id =
            model.saves.confirming
                .single()
                .id
        model.entry.editConfirming()
        val delete = string(Res.string.entry_delete)
        drawingApp(model) {
            tap(delete)
            assertTrue(string(Res.string.delete_title) in texts())
            assertTrue(store.entries.active().any { it.id == id })
            tap(delete)
        }
        assertEquals(listOf(id), model.records.recentlyDeleted().map { it.id })
        assertTrue(model.saves.confirming.isEmpty())
    }

    @Test
    fun deleteAsksAboutTheEntryAsItWasSaved() {
        savedNow()
        model.entry.editConfirming()
        model.entry.pickType(EntryType.SIGHTING)
        model.entry.pickDate(LocalDate(2026, 12, 4))
        val saved =
            composed { keep ->
                keep(listOf(typeName(EntryType.BEDIKAH), dateTimeText(now, brooklyn.timeZone), placeLabel(brooklyn)))
            }
        drawingApp(model) {
            tap(string(Res.string.entry_delete))
            assertTrue(saved in texts().windowed(3), "${texts()}")
        }
    }

    @Test
    fun deleteAsksAboutAMissedBedikahWithNoTime() {
        model.bedikos.answerMissingBedikah(LocalDate(2026, 12, 4), checked = false)
        val missed = model.saves.confirming.single()
        model.entry.editConfirming()
        val time = composed { keep -> keep(timeText(missed.at, missed.place.timeZone)) }
        val day = composed { keep -> keep(shortDateText(missed.date)) }
        drawingApp(model) {
            val before = texts().count { time in it }
            tap(string(Res.string.entry_delete))
            assertTrue(texts().any { day in it }, "${texts()}")
            assertEquals(before, texts().count { time in it }, "${texts()}")
        }
    }

    /** A bedikah made now in Brooklyn, waiting to be confirmed. */
    private fun savedNow(): StoredEntry {
        model.bedikos.checkOff(BedikahSlot.OfDay(1))
        return model.saves.confirming.single()
    }

    /** The bedikah of the day before, ticked today at a time the app chose, waiting to be confirmed. */
    private fun savedForYesterday(): StoredEntry {
        model.bedikos.checkOff(BedikahSlot.OfDay(1), LocalDate(2026, 12, 5))
        return model.saves.confirming.single()
    }

    @Test
    fun correctingAnEntryMadeNowMovesMikvahNightWithLocationOff() {
        // The hefsek of Thursday Dec 3, pressed at 3 PM in Brooklyn.
        clock.time = Instant.parse("2026-12-03T20:00:00Z")
        val history = freshStore(clock).also { it.add(sampleSighting()) }
        platform.locationAllowed = false
        val model = AppModel(history, platform, clock).pastFirstRun()
        model.entry.press(Action.HEFSEK)
        model.entry.submit()

        fun mikvahNightStart(): Instant =
            assertNotNull(model.calendar.today())
                .view.lines
                .filterIsInstance<StatusLine.MikvahNight>()
                .single()
                .night
        val before = mikvahNightStart()
        model.saves.correctPlace(miami)
        assertEquals(
            miami,
            model.saves.confirming
                .single()
                .place,
        )
        assertEquals(Location(miami, LocationSource.CHOSEN), model.locations.location)
        assertTrue(mikvahNightStart() > before)
    }

    @Test
    fun withLocationOnOnlyTheEntryIsCorrected() {
        model.locations.foundPlace(brooklyn)
        savedNow()
        model.saves.correctPlace(miami)
        assertEquals(
            miami,
            model.saves.confirming
                .single()
                .place,
        )
        assertEquals(Location(brooklyn, LocationSource.PHONE), model.locations.location)
    }

    @Test
    fun correctingAnEarlierDaysEntryChangesOnlyIt() {
        platform.locationAllowed = false
        val entry = savedForYesterday()
        assertFalse(model.saves.confirmingIsForNow)
        val others = store.entries.active().filter { it.id != entry.id }
        model.saves.correctPlace(miami)
        assertEquals(
            miami,
            model.saves.confirming
                .single()
                .place,
        )
        assertEquals(Location(brooklyn, LocationSource.CHOSEN), model.locations.location)
        assertEquals(others, store.entries.active().filter { it.id != entry.id })
    }

    @Test
    fun correctingKeepsTheEntryInItsOneWindow() {
        val entry = savedNow()
        model.bedikos.checkOff(BedikahSlot.OfDay(2))
        model.saves.correctPlace(miami)
        assertEquals(
            entry.id,
            model.saves.confirming
                .single()
                .id,
        )
        model.saves.confirmed()
        assertEquals(
            BedikahSlot.OfDay(2),
            model.saves.confirming
                .single()
                .bedikahSlot,
        )
        model.saves.confirmed()
        assertTrue(model.saves.confirming.isEmpty())
    }

    @Test
    fun correctingAnEntryKeepsItsMoment() {
        model.entry.press(Action.SIGHTING)
        model.entry.submit()
        model.saves.correctPlace(jerusalem)
        assertEquals(
            now,
            model.saves.confirming
                .single()
                .at,
        )
        model.saves.confirmed()
        // A time she set herself on an earlier day is hers too.
        model.entry.pressOn(LocalDate(2026, 11, 25), Action.SIGHTING)
        model.entry.pickClock(LocalTime(12, 0))
        model.entry.submit()
        val at =
            model.saves.confirming
                .single()
                .at
        model.saves.correctPlace(jerusalem)
        assertEquals(
            jerusalem,
            model.saves.confirming
                .single()
                .place,
        )
        assertEquals(
            at,
            model.saves.confirming
                .single()
                .at,
        )
    }

    @Test
    fun correctingAHefsekKeepsItsDay() {
        // 3 PM in Brooklyn is after sunset in Jerusalem, when the same moment would be the next day's.
        val day = LocalDate(2026, 12, 6)
        clock.time = Instant.parse("2026-12-06T20:00:00Z")
        model.entry.press(Action.HEFSEK)
        model.entry.submit()
        assertEquals(LocalDate(2026, 12, 7), model.calendar.entryDay(EntryType.HEFSEK, clock.time, jerusalem))
        model.saves.correctPlace(jerusalem)
        val hefsek = model.saves.confirming.single()
        assertEquals(day, model.calendar.entryDay(EntryType.HEFSEK, hefsek.at, jerusalem))
        assertTrue(hefsek.at < model.calendar.sunset(day, jerusalem))
    }

    /** One day as the engine has it: the sightings filed on it, its onahs and why, and where she stood. */
    private data class DayFacts(
        val hebrewDate: HebrewLocalDate,
        val sightings: List<String>,
        val onahs: List<Pair<Onah, List<WhyLine>>>,
        val standing: StatusLine?,
    )

    /** What the app makes of its entries: every day, the days of the closing entries, and Today. */
    private data class Facts(
        val days: List<DayFacts>,
        val closings: Map<String, LocalDate>,
        val standing: StatusLine?,
        val action: Action,
        val cautions: List<StatusLine.Cautioned>,
    )

    /** [standing] without the time an onah begins today, which is sunset and so differs from city to city. */
    private fun anyStart(standing: StatusLine?): StatusLine? =
        if (standing is StatusLine.NextOnahToday) standing.copy(start = Instant.DISTANT_PAST) else standing

    private fun AppModel.factsFrom(first: LocalDate): Facts {
        val days =
            (0..70).mapNotNull { calendar.day(first.plusDays(it)) }.map { day ->
                val sightings = day.entries.filter { it.type == EntryType.SIGHTING }.map { it.id }
                DayFacts(
                    day.calendarDay.hebrewDate,
                    sightings,
                    day.onahs.map { it.onah to it.why },
                    anyStart(day.status),
                )
            }
        val closings =
            saves.confirming.filter { it.type.isOfADay }.associate {
                it.id to
                    calendar.entryDay(it.type, it.at, it.place)
            }
        val view = assertNotNull(calendar.today()).view
        return Facts(days, closings, view.standing, view.action, view.lines.filterIsInstance<StatusLine.Cautioned>())
    }

    /** Past periods on [days], her only entries, saved in [from], keep their facts in each of [cities], one by one. */
    private fun keepsFacts(
        days: Map<LocalDate, Onah>,
        from: Place,
        cities: List<Place>,
    ) {
        val model = AppModel(freshStore(clock), platform, clock).pastFirstRun()
        model.locations.chooseDefaultPlace(from)
        model.records.savePastPeriods(days.map { (date, onah) -> PastPeriod(date, onah) }, wentToMikvah = true)
        val before = model.factsFrom(days.keys.min())
        assertTrue(before.days.any { it.onahs.isNotEmpty() })
        assertEquals(days.size * 2, before.closings.size)
        for (place in cities) {
            model.saves.correctPlace(place)
            model.locations.chooseDefaultPlace(place)
            assertEquals(
                setOf(place),
                model.saves.confirming
                    .map { it.place }
                    .toSet(),
            )
            assertEquals(before, model.factsFrom(days.keys.min()), "${from.label} to ${place.label}")
            for (closing in model.saves.confirming.filter { it.type.isOfADay }) {
                val day = assertNotNull(model.calendar.day(before.closings.getValue(closing.id))).zmanim
                val inItsPart =
                    if (closing.type == EntryType.MIKVAH) {
                        closing.at >= day.nightfall
                    } else {
                        closing.at > day.sunrise && closing.at < day.sunset
                    }
                assertTrue(inItsPart, "${closing.type} at ${closing.at} in ${place.label}")
            }
        }
    }

    /** Nightfall on [date] where she is. */
    private fun AppModel.nightfall(date: LocalDate): Instant = assertNotNull(calendar.day(date)).zmanim.nightfall

    private val november = mapOf(LocalDate(2026, 11, 1) to Onah.DAY)

    @Test
    fun aMikvahAfterAPastPeriodStaysAtNightWhereNightFallsLater() = keepsFacts(november, brooklyn, listOf(miami))

    @Test
    fun soDoThoseOfTwoPastPeriods() =
        keepsFacts(november + (LocalDate(2026, 10, 4) to Onah.DAY), brooklyn, listOf(miami))

    @Test
    fun theHefsekAndMikvahOfAPastPeriodStayInTheirDaysFarToTheWest() =
        keepsFacts(mapOf(LocalDate(2026, 11, 22) to Onah.DAY), jerusalem, listOf(losAngeles))

    @Test
    fun aMikvahOfAnEarlierNightStaysAtNightWhereverItsCityIsCorrected() {
        val night = LocalDate(2026, 12, 10)
        clock.time = Instant.parse("2026-12-13T15:00:00Z")

        /** Saves the mikvah in Brooklyn, corrects it with [correct], and checks that it is after nightfall in Miami. */
        fun staysAtNight(correct: () -> Unit) {
            model.entry.pressOn(night, Action.MIKVAH)
            model.entry.submit()
            val made = model.saves.confirming.single()
            correct()
            val moved = model.saves.confirming.single()
            assertEquals(made.id to miami, moved.id to moved.place)
            assertEquals(night, model.calendar.entryDay(EntryType.MIKVAH, moved.at, miami))
            assertTrue(made.at < inMiami.nightfall(night), "the moment it had is before nightfall there")
            assertTrue(moved.at >= inMiami.nightfall(night))
            store.entries.delete(made.id)
        }
        staysAtNight { model.saves.correctPlace(miami) }
        staysAtNight {
            model.entry.editConfirming()
            model.entry.pickPlace(miami)
            model.entry.submit()
        }
    }

    /**
     * Synthetic: a hefsek on Nov 24 at 2 PM and a sighting at 3 PM. Naming Miami for the hefsek at [corrected] keeps it
     * before the sighting, and Today as it was.
     */
    private fun staysBeforeTheSighting(corrected: String) {
        val history =
            History().apply {
                sighting("2026-11-19T10:00")
                hefsek("2026-11-24T14:00")
                sighting("2026-11-24T15:00")
            }
        val store = freshStore(clock).also { it.add(history) }
        clock.time = history.at(corrected)
        val model = AppModel(store, platform, clock).pastFirstRun()
        val (hefsek, sighting) = store.entries.active().takeLast(2)
        val before = assertNotNull(model.calendar.today()).view
        model.entry.openEntry(hefsek.id)
        model.entry.pickPlace(miami)
        model.entry.submit()
        val moved = model.saves.confirming.single()
        assertEquals(hefsek.id to miami, moved.id to moved.place)
        assertTrue(moved.at < sighting.at, "$moved")
        assertEquals(before, assertNotNull(model.calendar.today()).view)
    }

    @Test
    fun aHefsekStaysBeforeALaterSightingInAnotherCity() = staysBeforeTheSighting(corrected = "2026-11-25T10:00")

    @Test
    fun soDoesOneOfTodayWhileItsDeadlineIsAhead() = staysBeforeTheSighting(corrected = "2026-11-24T15:30")

    @Test
    fun aHefsekStaysAfterAnEarlierSightingWhereItsDayIsOver() {
        // 1 PM in Brooklyn is after sunset in Jerusalem, so the day's own time there would be before the sighting.
        val sighting = store.entries.add(EntryType.SIGHTING, Instant.parse("2026-12-06T18:00:00Z"), brooklyn)
        clock.time = Instant.parse("2026-12-06T20:00:00Z")
        model.entry.press(Action.HEFSEK)
        model.entry.submit()
        model.saves.correctPlace(jerusalem)
        assertTrue(
            model.saves.confirming
                .single()
                .at > sighting.at,
        )
    }

    @Test
    fun theHefsekAndMikvahOfARecentPastPeriodKeepTheirOrder() {
        val model = AppModel(freshStore(clock), platform, clock).pastFirstRun()
        model.records.savePastPeriods(listOf(PastPeriod(LocalDate(2026, 12, 2), Onah.DAY)), wentToMikvah = true)

        fun types() =
            model.saves.confirming
                .sortedBy { it.at }
                .map { it.type }
        assertTrue(
            model.saves.confirming
                .last()
                .at > now - 5.minutes,
            "held just before now",
        )
        for (place in listOf(miami, jerusalem, losAngeles)) {
            model.saves.correctPlace(place)
            assertEquals(listOf(EntryType.SIGHTING, EntryType.HEFSEK, EntryType.MIKVAH), types(), place.label)
        }
    }

    /** The saved [entry] on the entry screen, after she picks [cities] one by one and does [then]. */
    private fun movedOnScreen(
        entry: StoredEntry,
        vararg cities: Place,
        then: () -> Unit = {},
    ): EntryDraft {
        model.entry.openEntry(entry.id)
        cities.forEach(model.entry::pickPlace)
        then()
        return assertNotNull(model.entry.draft)
    }

    @Test
    fun backInItsOwnCityASavedHefsekOrMikvahHasItsExactTimeAgain() {
        clock.time = Instant.parse("2026-12-13T15:00:00Z")
        val closings =
            listOf(
                store.entries.add(EntryType.HEFSEK, Instant.parse("2026-12-03T18:07:00Z"), brooklyn),
                store.entries.add(EntryType.MIKVAH, Instant.parse("2026-12-11T01:13:00Z"), brooklyn),
            )
        for (entry in closings) {
            assertEquals(entry.at, movedOnScreen(entry, jerusalem, miami, brooklyn).at, "${entry.type}")
            assertTrue(movedOnScreen(entry, miami).at != entry.at, "${entry.type} moves in another city")
        }
    }

    @Test
    fun soDoesAHefsekThatItsOrderMovedToAnotherDayThere() {
        // As in aHefsekStaysAfterAnEarlierSightingWhereItsDayIsOver: in Jerusalem it is of the next day.
        store.entries.add(EntryType.SIGHTING, Instant.parse("2026-12-06T18:00:00Z"), brooklyn)
        clock.time = Instant.parse("2026-12-06T20:00:00Z")
        val hefsek = store.entries.add(EntryType.HEFSEK, Instant.parse("2026-12-06T19:00:00Z"), brooklyn)
        assertEquals(hefsek.at, movedOnScreen(hefsek, jerusalem, brooklyn).at)
    }

    @Test
    fun aDayShePickedOnTheWayIsKeptBackInItsOwnCity() {
        clock.time = Instant.parse("2026-12-13T15:00:00Z")
        val hefsek = store.entries.add(EntryType.HEFSEK, Instant.parse("2026-12-03T18:07:00Z"), brooklyn)
        val picked = LocalDate(2026, 12, 2)
        val draft =
            movedOnScreen(hefsek, miami) {
                model.entry.pickDate(picked)
                model.entry.pickPlace(brooklyn)
            }
        assertEquals(picked, model.calendar.entryDay(EntryType.HEFSEK, draft.at, brooklyn))
    }

    @Test
    fun aMikvahIsNeverHeldBeforeNightfallByWhatFollowedIt() {
        val night = LocalDate(2026, 12, 10)
        // Nightfall is later in Miami than both of these.
        val mikvah = store.entries.add(EntryType.MIKVAH, inBrooklyn.nightfall(night) + 1.minutes, brooklyn)
        val next = store.entries.add(EntryType.SIGHTING, mikvah.at + 1.minutes, brooklyn)
        clock.time = Instant.parse("2026-12-11T15:00:00Z")
        model.entry.openEntry(mikvah.id)
        model.entry.pickPlace(miami)
        assertTrue(next.at < inMiami.nightfall(night))
        assertTrue(assertNotNull(model.entry.draft).at >= inMiami.nightfall(night))
    }

    /** The mikvah of tonight, Dec 10, saved by [save] in the city of [there], counts once night has come there. */
    private fun countsAfterNightfall(
        there: AppModel,
        save: () -> Unit,
    ) {
        val night = LocalDate(2026, 12, 10)
        save()
        val mikvah = model.saves.confirming.single()
        assertEquals(EntryType.MIKVAH to there.calendar.place(), mikvah.type to mikvah.place)
        model.locations.chooseDefaultPlace(mikvah.place)
        assertTrue(clock.time < there.nightfall(night), "saved before nightfall there")
        clock.advance(4.hours)
        val lines = assertNotNull(model.calendar.today()).view.lines
        assertFalse(StatusLine.MikvahTonight in lines, "$lines")
        clock.advance(24.hours)
        assertEquals(Action.SIGHTING, assertNotNull(model.calendar.today()).view.action)
    }

    /** Dec 10 at 5:50 PM in Brooklyn: after nightfall there, and before it in Miami. */
    private val betweenNightfalls = Instant.parse("2026-12-10T22:50:00Z")

    @Test
    fun aMikvahOfTonightCorrectedBeforeNightfallThereCounts() {
        clock.time = betweenNightfalls
        countsAfterNightfall(inMiami) {
            model.entry.press(Action.MIKVAH)
            model.entry.submit()
            assertTrue(
                model.saves.confirming
                    .single()
                    .at >= inBrooklyn.nightfall(LocalDate(2026, 12, 10)),
            )
            model.saves.correctPlace(miami)
        }
    }

    @Test
    fun soDoesOneCorrectedOnTheEntryScreen() {
        clock.time = betweenNightfalls
        countsAfterNightfall(inMiami) {
            model.entry.press(Action.MIKVAH)
            model.entry.submit()
            model.entry.editConfirming()
            model.entry.pickPlace(miami)
            model.entry.submit()
        }
    }

    @Test
    fun soDoesOneEnteredBeforeNightfallWithNoChangeOfPlace() {
        clock.time = Instant.parse("2026-12-10T22:00:00Z")
        countsAfterNightfall(inBrooklyn) {
            model.entry.press(Action.SIGHTING)
            model.entry.pickType(EntryType.MIKVAH)
            model.entry.submit()
        }
    }

    private val inBrooklyn by lazy { AppModel(freshStore(clock), NoPlatform, clock).pastFirstRun() }

    /** A phone in Miami, for its times. */
    private val inMiami by lazy {
        AppModel(freshStore(clock), NoPlatform, clock).also { it.locations.chooseDefaultPlace(miami) }
    }

    @Test
    fun correctingPastPeriodsKeepsTheirDatesAndOnahs() =
        // A city picked by mistake first: the next one still gets its own time.
        keepsFacts(
            mapOf(LocalDate(2026, 10, 25) to Onah.DAY, LocalDate(2026, 9, 27) to Onah.NIGHT),
            brooklyn,
            listOf(jerusalem, london, jerusalem),
        )

    private val june = mapOf(LocalDate(2026, 6, 22) to Onah.DAY, LocalDate(2026, 5, 25) to Onah.NIGHT)

    @Test
    fun pastPeriodsKeepTheirOnahsWhereTheSummerSunSetsMuchLater() = keepsFacts(june, brooklyn, listOf(london))

    @Test
    fun aNightPeriodStaysAtNightWhereItsClockTimeIsStillDay() = keepsFacts(june, melbourne, listOf(london))

    @Test
    fun aSinglePastPeriodGetsItsOwnTimeInEachCityEvenAfterARestart() {
        val day = LocalDate(2026, 12, 5)
        model.records.savePastPeriods(listOf(PastPeriod(day, Onah.DAY)), wentToMikvah = false)
        for (place in listOf(jerusalem, london)) {
            reopened().saves.correctPlace(place)
            val moved = model.saves.confirming.single()
            assertEquals(place, moved.place)
            val own = Engine.snapshot(emptyList(), model.settings.halachic(), place, now).pastPeriodTime(day, Onah.DAY)
            // The store keeps whole milliseconds.
            assertEquals(own.toEpochMilliseconds(), moved.at.toEpochMilliseconds())
        }
    }

    @Test
    fun aBeforeSunsetBedikahOfAnEarlierDayStaysBeforeSunset() {
        val day = LocalDate(2026, 12, 5)
        model.locations.chooseDefaultPlace(miami)
        model.bedikos.checkOff(BedikahTime.BEFORE_SUNSET.slot, day)
        val old = model.saves.confirming.single()
        assertTrue(
            old.at > model.calendar.sunset(day, brooklyn),
            "its moment, and its clock time, are after sunset there",
        )
        model.saves.correctPlace(brooklyn)
        val moved = model.saves.confirming.single()
        assertEquals(day, moved.date)
        assertTrue(moved.at < model.calendar.sunset(day, brooklyn))
        val filed = model.bedikos.bedikahDays().single { it.date == day }
        assertEquals(listOf(moved.id), filed.ticks.mapNotNull { it.entry?.id })
    }

    @Test
    fun aTimeTheAppChoosesAgainIsNeverStillAhead() {
        // Half past midnight on Dec 6 in Melbourne is 8:30 AM on Dec 5 in Brooklyn: its sunset is still to come.
        clock.time = Instant.parse("2026-12-05T13:30:00Z")
        val day = LocalDate(2026, 12, 5)
        model.locations.chooseDefaultPlace(melbourne)
        model.bedikos.checkOff(BedikahTime.BEFORE_SUNSET.slot, day)
        model.saves.correctPlace(brooklyn)
        assertEquals(
            clock.time,
            model.saves.confirming
                .single()
                .at,
        )
        assertEquals(
            day,
            model.saves.confirming
                .single()
                .date,
        )
    }

    @Test
    fun aMissedBedikahStaysOnItsDay() {
        val day = LocalDate(2026, 12, 4)
        model.bedikos.answerMissingBedikah(day, checked = false)
        val missed = model.saves.confirming.single()
        model.saves.correctPlace(jerusalem)
        val moved = model.saves.confirming.single()
        assertEquals(EntryType.MISSED_BEDIKAH, moved.type)
        assertEquals(day, moved.date)
        assertTrue(moved.at < missed.at, "midday comes sooner there")
        assertTrue(moved.at < model.calendar.sunset(day, jerusalem))
    }

    @Test
    fun aBedikahSheEnteredForAnEarlierDayKeepsItsMoment() {
        model.entry.pressOn(LocalDate(2026, 12, 5), Action.SIGHTING)
        model.entry.pickType(EntryType.BEDIKAH)
        model.entry.pickClock(LocalTime(12, 0))
        model.entry.submit()
        val hers = model.saves.confirming.single()
        assertEquals(EntryType.BEDIKAH, hers.type)
        model.saves.correctPlace(jerusalem)
        assertEquals(
            jerusalem,
            model.saves.confirming
                .single()
                .place,
        )
        assertEquals(
            hers.at,
            model.saves.confirming
                .single()
                .at,
        )
    }

    @Test
    fun aTickedBedikahSheThenEditsKeepsItsMoment() {
        val ticked = savedForYesterday()
        model.entry.openEntry(ticked.id)
        model.entry.submit()
        model.saves.correctPlace(jerusalem)
        assertEquals(
            jerusalem,
            model.saves.confirming
                .single()
                .place,
        )
        assertEquals(
            ticked.at,
            model.saves.confirming
                .single()
                .at,
        )
    }

    @Test
    fun aCityThatArrivesLateReachesTheEntryJustSaved() {
        model.returnToApp()
        val entry = savedNow()
        model.locations.foundPlace(miami)
        assertEquals(
            miami,
            model.saves.confirming
                .single()
                .place,
        )
        assertEquals(
            entry.at,
            model.saves.confirming
                .single()
                .at,
        )
    }

    @Test
    fun andTheOneStillCountingDown() {
        model.entry.press(Action.SIGHTING)
        model.locations.foundPlace(miami)
        val draft = assertNotNull(model.entry.draft)
        assertEquals(miami, draft.place)
        assertTrue(draft.autoSave.running, "the countdown goes on")
    }

    @Test
    fun butNotOneWhoseCitySheChose() {
        model.returnToApp()
        model.entry.press(Action.SIGHTING)
        model.entry.pickPlace(jerusalem)
        model.locations.foundPlace(miami)
        assertEquals(jerusalem, model.entry.draft?.place)
        model.entry.submit()
        model.locations.foundPlace(london)
        assertEquals(
            jerusalem,
            model.saves.confirming
                .single()
                .place,
            "chosen on the entry screen",
        )
        model.saves.confirmed()
        savedNow()
        model.saves.correctPlace(jerusalem)
        model.locations.foundPlace(miami)
        assertEquals(
            jerusalem,
            model.saves.confirming
                .single()
                .place,
            "chosen from the window",
        )
    }

    @Test
    fun aCityThatArrivesLateLeavesEditsAndEarlierDaysAlone() {
        model.returnToApp()
        val id = savedNow().id
        model.entry.editConfirming()
        model.locations.foundPlace(miami)
        assertEquals(brooklyn, model.entry.draft?.place)
        model.entry.submit()
        model.locations.foundPlace(london)
        assertEquals(
            id,
            model.saves.confirming
                .single()
                .id,
        )
        assertEquals(
            brooklyn,
            model.saves.confirming
                .single()
                .place,
        )
        model.saves.confirmed()
        val place = savedForYesterday().place
        model.locations.foundPlace(jerusalem)
        assertEquals(
            place,
            model.saves.confirming
                .single()
                .place,
        )
    }

    @Test
    fun anEntrySavedBeforeTheAppReturnedKeepsItsCity() {
        model.returnToApp()
        savedNow()
        model.leaveApp()
        clock.advance(1.seconds)
        model.returnToApp()
        model.locations.foundPlace(miami)
        assertEquals(
            brooklyn,
            model.saves.confirming
                .single()
                .place,
        )
    }

    @Test
    fun anEntryOpenedBeforeTheAppReturnedKeepsItsCity() {
        model.entry.press(Action.SIGHTING)
        // She paused it, so leaving did not save it.
        model.entry.pause()
        model.leaveApp()
        clock.advance(3.hours)
        model.returnToApp()
        model.locations.foundPlace(miami)
        assertEquals(brooklyn, model.entry.draft?.place)
        model.entry.submit()
        model.locations.foundPlace(london)
        assertEquals(
            brooklyn,
            model.saves.confirming
                .single()
                .place,
            "saved after she returned",
        )
    }

    @Test
    fun aCityThatArrivesLateReachesEveryEntryWaiting() {
        model.returnToApp()
        savedNow()
        model.bedikos.checkOff(BedikahSlot.OfDay(2))
        model.bedikos.checkOff(BedikahSlot.OfDay(1), LocalDate(2026, 12, 5))
        model.entry.press(Action.SIGHTING)
        model.locations.foundPlace(miami)
        assertEquals(miami, model.entry.draft?.place)
        val places = mutableListOf<Place>()
        repeat(3) {
            places +=
                model.saves.confirming
                    .single()
                    .place
            model.saves.confirmed()
        }
        assertEquals(listOf(miami, miami, brooklyn), places, "the last is of the day before")
    }

    @Test
    fun goingBackWithoutPickingChangesNothing() {
        platform.locationAllowed = false
        val entry = savedNow()
        drawingApp(model) {
            tap(string(Res.string.somewhere_else_now))
            assertTrue(string(Res.string.where_title) in texts())
            assertFalse(title in texts())
            pressBack()
            render()
            assertTrue(title in texts())
        }
        assertEquals(listOf(entry), model.saves.confirming)
        assertEquals(Location(brooklyn, LocationSource.CHOSEN), model.locations.location)
    }

    @Test
    fun pickingACityGoesBackToTheWindowWhichShowsIt() {
        // A recent place, to pick with no search.
        store.entries.add(EntryType.BEDIKAH, now - 20.hours, miami)
        savedNow()
        drawingApp(model) {
            tap(string(Res.string.somewhere_else_now))
            tap(checkNotNull(miami.label))
            assertTrue(title in texts())
            assertTrue(checkNotNull(miami.label) in texts())
        }
        assertEquals(
            miami,
            model.saves.confirming
                .single()
                .place,
        )
    }

    @Test
    fun allowingLocationDoesNotPickTheCityForAnEarlierDay() {
        platform.locationAllowed = false
        val entry = savedForYesterday()
        val then = string(Res.string.where_title_then)
        drawingApp(model) {
            tap(string(Res.string.somewhere_else_then))
            assertTrue(then in texts())
            tap(string(ZmanimRes.string.location_allow))
            platform.locationAllowed = true
            model.locations.foundPlace(jerusalem)
            render()
            assertTrue(then in texts(), "she still has to pick")
        }
        assertEquals(listOf(entry), model.saves.confirming)
    }

    @Test
    fun allowingLocationPicksTheCityOfAnEntryMadeNow() {
        platform.locationAllowed = false
        savedNow()
        drawingApp(model) {
            tap(string(Res.string.somewhere_else_now))
            tap(string(ZmanimRes.string.location_allow))
            platform.locationAllowed = true
            model.locations.foundPlace(jerusalem)
            render()
            tap(confirm) // She has moved to another clock: the travel window goes first.
            assertTrue(title in texts())
        }
        assertEquals(
            jerusalem,
            model.saves.confirming
                .single()
                .place,
        )
        assertEquals(Location(jerusalem, LocationSource.PHONE), model.locations.location)
    }

    @Test
    fun theEntryScreensLocationOpensTheSameSearch() {
        store.entries.add(EntryType.BEDIKAH, now - 20.hours, miami)
        val search = string(Res.string.place_search)

        /** Searches from the entry screen, under [asked], and picks Miami from the recent places. */
        fun pickMiami(asked: String) =
            drawingApp(model) {
                tap(string(Res.string.entry_location))
                tap(search)
                assertTrue(asked in texts())
                tap(checkNotNull(miami.label))
                assertFalse(asked in texts())
            }
        model.entry.press(Action.SIGHTING)
        pickMiami(string(Res.string.where_title))
        assertEquals(miami, model.entry.draft?.place)
        assertEquals(true, model.entry.draft?.placeChosen)
        model.entry.cancel()
        model.entry.pressOn(LocalDate(2026, 11, 25), Action.SIGHTING)
        pickMiami(string(Res.string.where_title_then))
        assertEquals(miami, model.entry.draft?.place)
        assertEquals(brooklyn, model.calendar.place())
    }

    /** Where she is once an entry with Miami picked on its screen, opened by [open], is saved. */
    private fun placeAfterSavingInMiami(open: () -> Unit): Place? {
        model.locations.chooseDefaultPlace(brooklyn)
        open()
        model.entry.pickPlace(miami)
        assertEquals(brooklyn, model.calendar.place(), "nothing moves before it is saved")
        model.entry.submit()
        assertEquals(
            miami,
            model.saves.confirming
                .single()
                .place,
        )
        model.saves.confirmed()
        return model.calendar.place()
    }

    @Test
    fun aNewEntrySavedInACityShePickedMovesWhereSheIsWithLocationOff() {
        platform.locationAllowed = false
        assertEquals(miami, placeAfterSavingInMiami { model.entry.press(Action.SIGHTING) })
        assertEquals(LocationSource.CHOSEN, model.locations.location?.source)
        val earlier =
            placeAfterSavingInMiami {
                model.entry.pressOn(LocalDate(2026, 11, 25), Action.SIGHTING)
                model.entry.pickClock(LocalTime(12, 0))
            }
        assertEquals(brooklyn, earlier, "of an earlier day")
        val saved = store.entries.add(EntryType.SIGHTING, now, brooklyn)
        assertEquals(brooklyn, placeAfterSavingInMiami { model.entry.openEntry(saved.id) }, "an edit")
        platform.locationAllowed = true
        assertEquals(brooklyn, placeAfterSavingInMiami { model.entry.press(Action.SIGHTING) }, "with location on")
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
    fun aMissedBedikahShowsItsDayAndNotTheAppsMidday() {
        model.bedikos.answerMissingBedikah(LocalDate(2026, 12, 4), checked = false)
        val missed = model.saves.confirming.single()
        val texts = textsDrawn { Saved(listOf(missed), locationOff = false) }
        val (day, time) =
            composed { keep -> keep(shortDateText(missed.date) to timeText(missed.at, missed.place.timeZone)) }
        assertTrue(day in texts, "$texts")
        assertTrue(texts.none { time in it }, "$texts")
    }

    @Test
    fun aMikvahShowsItsNight() {
        val texts = shownFor(EntryType.MIKVAH, Instant.parse("2026-12-11T02:00:00Z"))
        val night = string(Res.string.entry_night_of)
        val date = composed { keep -> keep(shortDateText(LocalDate(2026, 12, 10))) }
        assertTrue("$night $date" in texts, "$texts")
    }

    @Test
    fun theWindowDrawsInEveryLanguage() {
        val answered = store.entries.answerShailah(openShailah().id, ShailahOutcome.CONTINUE)
        val mikvah = store.entries.add(EntryType.MIKVAH, Instant.parse("2026-12-11T02:00:00Z"), brooklyn)
        inEveryLanguage { suffix, rtl ->
            mapOf(
                "shailah" to listOf(answered),
                "mikvah" to listOf(mikvah),
                "periods" to store.entries.active(),
            ).forEach { (name, entries) ->
                // Drawn once the window has faded in.
                lightAndDark("saved-$name-$suffix", rtl, frames = SETTLING_FRAMES) { Saved(entries) }
            }
            lightAndDark("where-then-$suffix", rtl) { EntryPlacePage(model, onBack = {}) }
            assertTrue(string(Res.string.answer_ok) in textsDrawn { Saved(listOf(answered)) }, "the answer in $suffix")
            themed("saved-large-text-$suffix", rtl, fontScale = LARGEST_FONT, frames = SETTLING_FRAMES) {
                Saved(listOf(answered))
            }
        }
    }

    @Test
    fun theWindowIsWholeOrAScrollAwayInEveryWindow() {
        val answered = store.entries.answerShailah(openShailah().id, ShailahOutcome.CONTINUE)
        wholeInEveryWindow("saved", mapOf("shailah" to { Saved(listOf(answered)) }))
    }

    @Composable
    private fun Saved(
        entries: List<StoredEntry>,
        locationOff: Boolean = true,
        onAnswer: () -> Unit = {},
    ) = SavedDialog(
        entries,
        model.calendar::entryDay,
        forNow = entries.size == 1,
        locationOff,
        onConfirm = onAnswer,
        onElsewhere = onAnswer,
        onEdit = onAnswer,
    )
}
