package app.fortyseah.data.sync

import app.fortyseah.data.CalendarSetting
import app.fortyseah.data.LocalStore
import app.fortyseah.data.NewerDataException
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.SettingsRepository
import app.fortyseah.data.SyncFormatMismatchException
import app.fortyseah.data.TIMES
import app.fortyseah.data.replay
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.store.ChangeRecord
import app.fortyseah.store.Hlc
import app.fortyseah.store.Store
import app.fortyseah.store.db.FortyseahDatabase
import app.fortyseah.testing.SAMPLE_KAVUA
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestSetting
import app.fortyseah.testing.add
import app.fortyseah.testing.addEveryKind
import app.fortyseah.testing.emptyDriver
import app.fortyseah.testing.fileThatSets
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.homePlace
import app.fortyseah.testing.sampleSighting
import app.fortyseah.testing.withUnknownField
import app.fortyseah.testing.withUnknownType
import app.fortyseah.testing.workings
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Two synthetic phones: hers has a calendar with every kind of change in it, and his is given it. */
class SharedCalendarTest {
    private val clock = TestClock(Instant.parse("2026-12-14T12:00:00Z"))
    private val hers =
        freshStore(clock).also {
            it.addEveryKind(clock)
            it.settings.put(reminder, JsonPrimitive(false))
        }
    private val his = freshStore(clock)

    private fun LocalStore.take(records: List<ChangeRecord>) =
        replaceCalendar(records, Store.SYNC_FORMAT_VERSION) { shareState = ShareState(pairing = showing) }

    /** All that a store holds, deleted rows and the phone's own settings too. */
    private fun everything(store: LocalStore) =
        listOf(store.entries.allRecords(), store.settings.all(), store.changeLog.all(), store.shareState)

    @Test
    fun aStateThatCannotBeReadIsNotQuoted() {
        val driver = emptyDriver().also { FortyseahDatabase.Schema.create(it) }
        FortyseahDatabase(driver).metaQueries.put(LocalStore.SHARING_KEY, """{"pairing": "a synthetic secret"}""")
        val error = assertFailsWith<IllegalStateException> { LocalStore(driver, clock) }
        assertFalse("secret" in error.stackTraceToString(), error.stackTraceToString())
    }

    @Test
    fun onlyTheCurrentRowsAreRead() {
        val read = hers.changeLog.current()
        assertEquals(
            hers.entries
                .active()
                .map { it.id }
                .sorted(),
            read.filter { it.table == ChangeRecord.ENTRIES }.map { it.rowId },
        )
        assertEquals(read.sortedWith(compareBy({ it.table }, { it.rowId })), read, "entries, then settings, by row")
        // An earlier version, and a setting of the phone.
        assertTrue(read.none { "first wording" in it.contents || it.rowId == reminder.key })
        assertEquals(1, read.count { "second wording" in it.contents })

        val rav = SettingsCodec.optionKey(RavQuestion.ONAH_BEFORE_BEINONIS)
        assertEquals(1, read.count { rav in it.rowId })
        hers.settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, null)
        assertTrue(hers.changeLog.current().none { rav in it.rowId }, "an answer taken back")
    }

    @Test
    fun aReplacedCalendarIsTheSameOnBothPhones() {
        // His phone first has a calendar of its own, and a later version of one of her entries.
        his.replay(hers.changeLog.all())
        his.add(sampleSighting())
        clock.advance(1.hours)
        his.entries.edit(
            hers.entries
                .active()
                .first()
                .id,
            note = "his own",
        )
        his.settings.saveHalachic(Presets.custom())

        his.take(hers.changeLog.current())
        assertEquals(hers.changeLog.current(), his.changeLog.current())
        assertEquals(hers.changeLog.current().toSet(), his.changeLog.all().toSet(), "and no other change is kept")
        assertEquals(hers.entries.active(), his.entries.active())
        assertEquals(hers.workings(clock.now()), his.workings(clock.now()))
    }

    @Test
    fun whatSheRemovedIsGoneAfterTheNextFile() {
        his.settings.put(reminder, JsonPrimitive(true))
        his.take(hers.changeLog.current())
        val removed = hers.entries.active().last()
        hers.entries.delete(removed.id)
        hers.settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, null)
        his.take(hers.changeLog.current())

        val kept = hers.entries.active().map { it.id }
        assertEquals(
            kept.toSet(),
            his.entries
                .allRecords()
                .map { it.id }
                .toSet(),
        )
        assertTrue(his.changeLog.all().none { it.rowId == removed.id })
        assertEquals(emptyMap(), his.settings.ravAnswers())
        val shared =
            hers.changeLog
                .current()
                .filter { it.table == ChangeRecord.SETTINGS }
                .map { it.rowId }
        assertEquals(shared, his.settings.sharedRecords().map { it.key })
        assertEquals(JsonPrimitive(true), his.settings[reminder], "a setting of his phone stays")
    }

    @Test
    fun aRecordKeepsItsClockValueAndPhone() {
        // The clock of his phone is years behind hers.
        val his = freshStore(TestClock(Instant.parse("2020-01-01T00:00:00Z")))
        his.take(hers.changeLog.current())
        assertEquals(hers.entries.active().map { it.version }, his.entries.active().map { it.version })
        assertTrue(his.entries.active().all { it.version.deviceId == hers.deviceId })

        // Once hers is gone he may start one of his own, which orders after hers.
        his.removeCalendar { his.shareState = ShareState() }
        assertEquals(emptyList(), his.changeLog.current() + his.changeLog.all())
        assertEquals(emptyList(), his.entries.allRecords())
        val own = his.entries.add(EntryType.SIGHTING, clock.now(), brooklyn)
        assertTrue(own.version.hlc > hers.changeLog.all().maxOf { it.hlc })
        assertEquals(listOf(own.id), his.changeLog.current().map { it.rowId })
    }

    @Test
    fun aRecordThisAppCannotReadChangesNothing() {
        his.take(hers.changeLog.current())
        val before = everything(his)
        hers.entries.add(EntryType.HEFSEK, clock.now(), brooklyn)
        val records = hers.changeLog.current()
        val (settings, entries) = records.partition { it.table == ChangeRecord.SETTINGS }
        val unknown = entries.last().withUnknownType()

        var told = false
        assertFailsWith<NewerDataException> {
            his.replaceCalendar(settings + entries.dropLast(1) + unknown, Store.SYNC_FORMAT_VERSION) {
                told = true
            }
        }
        assertFailsWith<SyncFormatMismatchException> {
            his.replaceCalendar(records, Store.SYNC_FORMAT_VERSION + 1) { told = true }
        }
        assertFalse(told)
        assertFailsWith<UnsupportedOperationException> {
            his.replaceCalendar(records, Store.SYNC_FORMAT_VERSION) {
                his.shareState = ShareState(endedThere = true)
                throw UnsupportedOperationException("Synthetic")
            }
        }
        assertEquals(before, everything(his))
    }

    @Test
    fun aRecordOfAnotherClockValueOrPhoneThanItsTextIsRefused() {
        val before = everything(his)
        // An entry and a setting.
        for (record in hers.changeLog.current().distinctBy { it.table }) {
            listOf(record.copy(hlc = Hlc.ZERO), record.copy(deviceId = "synthetic-other")).forEach {
                assertFailsWith<IllegalStateException>("$it") { his.take(listOf(it)) }
                assertEquals(before, everything(his))
            }
        }
    }

    @Test
    fun ofTwoPhonesChangesAtOneClockValueOnlyTheOneThatHoldsIsRead() {
        val first = hers.changeLog.current()
        // After any random id, so this phone's changes hold.
        val other = "synthetic-other"
        val second =
            first.map { it.copy(deviceId = other, contents = it.contents.replace(hers.deviceId, other)) }
        his.take(first + second)
        assertEquals(second, his.changeLog.current())
    }

    @Test
    fun whatIsRemovedIsGoneForWhatRunsWithIt() {
        assertTrue(hers.entries.active().isNotEmpty() && hers.settings.ravAnswers().isNotEmpty())
        hers.removeCalendar {
            assertEquals(emptyList(), hers.entries.active())
            assertEquals(emptyList(), hers.entries.forEngine())
            assertEquals(emptyMap(), hers.settings.ravAnswers())
        }
    }

    @Test
    fun aStateWrittenInAFailedTransactionIsForgotten() {
        val before = ShareState(server = "https://one.example")
        hers.shareState = before
        assertFailsWith<UnsupportedOperationException> {
            hers.transaction {
                hers.shareState = ShareState(server = "https://two.example")
                hers.shareState = ShareState(server = "https://three.example")
                assertEquals("https://three.example", hers.shareState.server)
                throw UnsupportedOperationException("Synthetic")
            }
        }
        assertEquals(before, hers.shareState)
        // A failure inside that is caught still rolls all of it back.
        hers.transaction {
            hers.shareState = ShareState(server = "https://four.example")
            assertFailsWith<IllegalArgumentException> { hers.entries.delete("none") }
        }
        assertEquals(before, hers.shareState)
    }

    @Test
    fun aFieldOfALaterVersionIsKeptAsItCame() {
        val records = hers.changeLog.current().map { it.withUnknownField() }
        his.take(records)
        assertEquals(records, his.changeLog.current())
        assertEquals(hers.workings(clock.now()), his.workings(clock.now()))
    }

    @Test
    fun aPhoneThatShowsRefusesEveryWrite() {
        his.take(hers.changeLog.current())
        assertTrue(his.viewing)
        assertFalse(his.canEdit)
        val before = everything(his)
        val id =
            his.entries
                .active()
                .first()
                .id
        val file = RecordsFile.write(hers)
        val writes =
            mapOf<String, () -> Unit>(
                "add" to { his.entries.add(EntryType.SIGHTING, clock.now(), brooklyn) },
                "edit" to { his.entries.edit(id, note = "his own") },
                "edit to the same" to { his.entries.edit(id) },
                "answer a shailah" to { his.entries.edit(id, outcome = ShailahOutcome.NIDDAH) },
                "counts for vestos" to { his.entries.edit(id, countsForVestos = false, countsForKavua = false) },
                "delete" to { his.entries.delete(id) },
                "restore" to { his.entries.restore(id) },
                "put" to { his.settings.put(CalendarSetting(SettingsCodec.PRESET), JsonPrimitive("custom")) },
                "remove" to { his.settings.remove(CalendarSetting(SettingsCodec.PRESET)) },
                "remove what is not there" to { his.settings.remove(CalendarSetting("rav.none")) },
                "answerRav" to { his.settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, null) },
                "saveHalachic" to { his.settings.saveHalachic(Presets.custom()) },
                "saveBedikahPlan" to { his.settings.saveBedikahPlan(BedikahPlan.START) },
                "decideKavua" to { his.settings.decideKavua(SAMPLE_KAVUA, null) },
                "a file" to { RecordsFile.apply(his, file) },
            )
        writes.forEach { (name, write) ->
            assertFailsWith<IllegalStateException>(name) { write() }
            assertEquals(before, everything(his), name)
        }
        his.settings.put(lock, JsonPrimitive(true))
        assertEquals(JsonPrimitive(true), his.settings[lock], "a setting of the phone still saves")
        assertTrue(hers.canEdit)
    }

    /** As a false calendar shown on this phone gives it, and as a false file imported here does. */
    private val falseWays =
        mapOf<String, LocalStore.(String) -> Unit>(
            "a calendar" to { take(RecordsFile.read(it).second) },
            "a file" to { RecordsFile.apply(this, it) },
        )

    @Test
    fun aSettingOfThePhoneIsNotSetFromOutside() {
        val on = JsonPrimitive(true)
        val values = listOf(on, JsonPrimitive(false), JsonArray(listOf(on)))
        for ((way, give) in falseWays) {
            for (value in values) {
                val case = "$way, $value"
                val file = fileThatSets(lock.key, value)
                val locked = freshStore(clock).also { it.settings.put(lock, on) }
                locked.give(file)
                assertEquals(on, locked.settings[lock], case)

                val phone = freshStore(clock)
                phone.give(file)
                assertNull(phone.settings[lock], case)
                // It is still this phone's to set and to remove, and no change to the calendar.
                val size = phone.changeLog.size()
                phone.settings.remove(lock)
                phone.settings.put(lock, on)
                assertEquals(on, phone.settings[lock], case)
                assertEquals(size, phone.changeLog.size(), case)
                assertTrue(phone.changeLog.current().none { it.rowId == lock.key }, case)
            }
        }
    }

    @Test
    fun aPlaceIsNotSetFromOutside() {
        for ((way, give) in falseWays) {
            val source = freshStore(clock).also { it.settings.putPlace(homePlace, brooklyn) }
            val place = checkNotNull(source.settings[homePlace])
            val another = freshStore(clock)
            another.give(fileThatSets(homePlace.key, place))
            assertNull(another.settings.place(homePlace), way)
        }
    }

    @Test
    fun aPhoneThatTookAFalseFileStillReadsItsOwnBackup() {
        val phone = freshStore(clock)
        RecordsFile.apply(phone, fileThatSets(lock.key, JsonPrimitive(false)))
        phone.settings.put(lock, JsonPrimitive(true))
        val own = phone.entries.add(EntryType.SIGHTING, clock.now(), brooklyn)
        RecordsFile.apply(phone, RecordsFile.write(phone))
        assertEquals(JsonPrimitive(true), phone.settings[lock])
        assertEquals(listOf(own.id), phone.entries.active().map { it.id })
    }

    @Test
    fun aClockAtTheEndOfTimeStopsNoBackupAndNoSharing() {
        val walls = listOf(TIMES.last, TIMES.last - 1.days.inWholeMilliseconds)
        for (last in walls.flatMap { listOf(Hlc(it, 0), Hlc(it, Hlc.MAX_COUNTER)) }) {
            val record = hers.changeLog.current().first { it.table == ChangeRecord.ENTRIES }
            val atTheEnd =
                record.copy(
                    hlc = last,
                    contents = record.contents.replace(record.hlc.encode(), last.encode()),
                )
            var phone = freshStore(clock)
            phone.take(listOf(atTheEnd))
            phone.removeCalendar { phone.shareState = ShareState() }
            repeat(3) { times ->
                clock.advance(1.hours)
                phone.entries.add(EntryType.BEDIKAH, clock.now(), brooklyn)
                val file = RecordsFile.write(phone)
                phone = freshStore(clock)
                RecordsFile.apply(phone, file)
                assertEquals(times + 1, phone.entries.active().size, "$last")
                freshStore(clock).take(phone.changeLog.current())
            }
            // A file with it, imported, goes on into her own backup.
            RecordsFile.apply(phone, RecordsFile.write(listOf(atTheEnd), Store.SYNC_FORMAT_VERSION))
            phone.entries.add(EntryType.HEFSEK, clock.now(), brooklyn)
            val again = freshStore(clock)
            RecordsFile.apply(again, RecordsFile.write(phone))
            assertEquals(phone.entries.active(), again.entries.active())
        }
    }

    @Test
    fun onlyThePhonesOwnChangesAreToldOnceSaved() {
        var told = 0
        var seen = 0
        hers.entries.active()
        hers.onLogged = {
            told++
            seen = hers.entries.active().size
        }
        val size = hers.entries.active().size
        val added = hers.entries.add(EntryType.HEFSEK, clock.now(), brooklyn)
        assertEquals(1 to size + 1, told to seen, "told once it is saved, so it is there to read")
        hers.entries.edit(added.id)
        hers.settings.put(reminder, JsonPrimitive(true))
        assertEquals(1, told, "nothing changed, and a setting of the phone")
        assertFailsWith<UnsupportedOperationException> {
            hers.transaction {
                hers.entries.delete(added.id)
                throw UnsupportedOperationException("Synthetic")
            }
        }
        assertEquals(1, told, "undone before it was saved")
        hers.settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, null)
        assertEquals(2, told)

        his.onLogged = { told++ }
        his.take(hers.changeLog.current())
        his.removeCalendar { his.shareState = ShareState() }
        RecordsFile.apply(his, RecordsFile.write(hers))
        assertEquals(2, told, "changes of another phone")
    }

    @Test
    fun whatWaitsForACommitRunsAfterItAndNeverForAnUndoneOne() {
        val size = hers.entries.active().size
        val seen = mutableListOf<Int>()
        hers.transaction {
            hers.onceCommitted { seen += hers.entries.active().size }
            hers.entries.add(EntryType.HEFSEK, clock.now(), brooklyn)
            assertEquals(emptyList(), seen, "not saved yet")
        }
        assertEquals(listOf(size + 1), seen)
        assertFailsWith<UnsupportedOperationException> {
            hers.transaction {
                hers.onceCommitted { seen += 0 }
                throw UnsupportedOperationException("Synthetic")
            }
        }
        assertEquals(listOf(size + 1), seen)
    }

    @Test
    fun aPhonesOwnSettingsAreToldApartFromTheCalendars() {
        hers.settings.saveBedikahPlan(BedikahPlan.NONE)
        his.settings.put(reminder, JsonPrimitive(true))
        // A setting of the calendar that this version does not know.
        val plan = hers.changeLog.current().single { it.rowId == SettingsRepository.BEDIKOS }
        val later = plan.copy(rowId = "later", contents = plan.contents.replace(plan.rowId, "later"))
        his.take(hers.changeLog.current() + later)
        assertTrue(setOf("later", plan.rowId, reminder.key).all { it in his.settings.all() })
        assertEquals(setOf(reminder.key), his.settings.all(shared = false).keys)
    }

    @Test
    fun theStateIsKeptBetweenRuns() {
        val driver = emptyDriver().also { FortyseahDatabase.Schema.create(it) }
        val note = WaitingNote("", "box", "sealed", Note.STOPPED, CountedDays(days = 2, counted = 3))
        for (pairing in listOf(sending, sending.copy(silentSince = 2), showing, null)) {
            val state = ShareState(pairing, listOf(note), "https://sync.example", 15, endedThere = true, "status 503")
            LocalStore(driver, clock).shareState = state
            val reopened = LocalStore(driver, clock)
            assertEquals(state, reopened.shareState)
            assertEquals(pairing is Showing, reopened.viewing)
        }
    }

    @Test
    fun theStateIsNeverAmongTheSettings() {
        for (state in listOf(sending, showing)) {
            hers.shareState = ShareState(pairing = state)
            val all = hers.settings.all().toString() + RecordsFile.write(hers) + hers.changeLog.current()
            listOf(LocalStore.SHARING_KEY, link.calendarBox, link.receiptBox, link.lockedRoot).forEach {
                assertFalse(it in all, it)
            }
        }
    }

    private companion object {
        val reminder = TestSetting("notifications.enabled")
        val lock = TestSetting("app-lock")

        val link =
            Link("", lockedRoot = "synthetic-root", calendarBox = "calendar-box", receiptBox = "receipt-box", "note")
        val receipt = Receipt(number = 1, checksum = "sum", takenAt = 2, rules = 1, everyMinutes = 240)
        val first =
            Sending(link, "pairing-box", number = 1, checksum = "sum", sentAt = 1, sentLog = 5, receipt = receipt)
        val sending =
            Sending(
                link,
                "pairing-box",
                "public-key",
                earlier = first,
                number = 2,
                checksum = "sum 2",
                sentAt = 2,
                sentLog = 6,
                sentAgain = true,
                failed = Failure.REFUSED,
                keyBusy = CountedDays(counted = 4),
            )
        val showing =
            Showing(link, number = 1, tag = "\"tag\"", sentAt = 1, theirRules = 1, noFile = CountedDays(counted = 5))
    }
}
