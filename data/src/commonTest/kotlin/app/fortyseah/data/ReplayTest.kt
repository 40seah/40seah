package app.fortyseah.data

import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.MikvahNightAfterRestDay
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.store.ChangeRecord
import app.fortyseah.store.Hlc
import app.fortyseah.store.Store
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestSetting
import app.fortyseah.testing.add
import app.fortyseah.testing.days147
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.restoreFrom
import app.fortyseah.testing.sampleSighting
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ReplayTest {
    private val clock = TestClock()

    /** A store with every kind of change: add, edit, delete, restore, a shailah and its answer, settings. */
    private fun busyStore(): LocalStore {
        val store = freshStore(clock)
        val e = store.entries
        val sighting = e.add(EntryType.SIGHTING, Instant.parse("2026-11-01T16:00:00Z"), brooklyn)
        clock.advance(10.seconds)
        e.edit(sighting.id, at = Instant.parse("2026-11-01T15:30:00Z"), note = "moved")
        val hefsek = e.add(EntryType.HEFSEK, Instant.parse("2026-11-05T20:00:00Z"), brooklyn)
        val wrong = e.add(EntryType.MIKVAH, Instant.parse("2026-11-06T23:00:00Z"), brooklyn)
        clock.advance(1.minutes)
        e.delete(wrong.id)
        e.delete(hefsek.id)
        e.restore(hefsek.id)
        val shailah = e.add(EntryType.SHAILAH, Instant.parse("2026-11-08T17:00:00Z"), jerusalem)
        e.edit(shailah.id, outcome = ShailahOutcome.NIDDAH)
        e.edit(shailah.id, outcome = ShailahOutcome.CONTINUE)
        store.settings.saveHalachic(
            Presets.custom().copy(
                separation =
                    Presets.custom().separation.copy(
                        mikvahNightAfterRestDay = MikvahNightAfterRestDay.NEXT_NIGHT,
                    ),
            ),
        )
        store.settings.put(TestSetting("notifications.enabled"), JsonPrimitive(false))
        store.settings.put(TestSetting("discreet-wording"), JsonPrimitive(true))
        store.settings.remove(TestSetting("discreet-wording"))
        return store
    }

    /** A phone at its first run, before she picks a minhag. */
    private fun newPhone(clock: TestClock = this.clock) = freshStore(clock).apply { settings.startOnNewPhonesPreset() }

    private fun LocalStore.snapshot() = entries.allRecords() to settings.sharedRecords()

    @Test
    fun theChangeLogReplaysIntoAnEmptyDatabaseWithAnIdenticalResult() {
        val source = busyStore()
        val target = freshStore(TestClock(Instant.parse("2020-01-01T00:00:00Z")))
        target.replay(source.changeLog.all())

        assertEquals(source.snapshot(), target.snapshot())
        assertEquals(source.entries.active(), target.entries.active())
        assertEquals(source.entries.recentlyDeleted(), target.entries.recentlyDeleted())
        assertEquals(source.entries.forEngine(), target.entries.forEngine())
        assertEquals(source.settings.halachic(), target.settings.halachic())
        assertEquals(
            MikvahNightAfterRestDay.NEXT_NIGHT,
            target.settings
                .halachic()
                .separation.mikvahNightAfterRestDay,
        )
        assertEquals(source.changeLog.all(), target.changeLog.all())
    }

    @Test
    fun aRecordsFileRestoresTheSameData() {
        val source = busyStore()
        val text = RecordsFile.write(source)
        val target = freshStore(TestClock(Instant.parse("2020-01-01T00:00:00Z")))
        RecordsFile.apply(target, text)
        assertEquals(source.snapshot(), target.snapshot())
        assertTrue("notifications.enabled" !in text)
        // Restoring the same file again changes nothing.
        RecordsFile.apply(target, text)
        assertEquals(source.snapshot(), target.snapshot())
        assertFailsWith<IllegalArgumentException> { RecordsFile.read("{\"hello\": 1}") }
        assertFailsWith<SyncFormatMismatchException> {
            RecordsFile.apply(target, RecordsFile.write(source.changeLog.all(), Store.SYNC_FORMAT_VERSION + 1))
        }
    }

    @Test
    fun aCalendarThatComesToANewPhoneKeepsItsOwnPreset() {
        // An earlier version stored no preset for a phone that never picked one, and counted it as Chassidish.
        val sources =
            listOf(null, PresetId.CHASSIDISH, PresetId.CHABAD, PresetId.GENERAL_ASHKENAZI).associateWith { picked ->
                freshStore(clock).apply {
                    entries.add(EntryType.SIGHTING, Instant.parse("2026-11-01T16:00:00Z"), brooklyn)
                    picked?.let { settings.saveHalachic(Presets.of(it)) }
                }
            }
        // The new phone's clock is ahead, so only the start's own time lets the older pick win.
        val later = TestClock(Instant.parse("2027-01-01T00:00:00Z"))
        sources.forEach { (picked, source) ->
            val target = newPhone(later)
            target.restoreFrom(source)
            assertEquals(picked ?: PresetId.CHASSIDISH, target.settings.halachic().preset)
            // From there on to a third phone, as it was.
            val third = newPhone(later)
            third.restoreFrom(target)
            assertEquals(target.settings.halachic(), third.settings.halachic(), "$picked")
        }
    }

    @Test
    fun aNewPhonesCalendarKeepsWhatItStartedOnAndGivesWayToAPick() {
        val source = newPhone()
        val unset = freshStore()
        unset.restoreFrom(source)
        assertEquals(PresetId.NEW_PHONE, unset.settings.halachic().preset)
        val picked = freshStore().apply { settings.saveHalachic(Presets.of(PresetId.CHABAD)) }
        picked.add(sampleSighting())
        picked.restoreFrom(source)
        assertEquals(PresetId.CHABAD, picked.settings.halachic().preset)
    }

    @Test
    fun aPhoneWithEntriesKeepsTheMinhagPickedThere() {
        val none = freshStore(clock).apply { add(sampleSighting()) }
        val older = freshStore(clock).apply { settings.saveHalachic(Presets.of(PresetId.CHABAD)) }
        val later = TestClock(clock.time + 60.minutes)
        for (source in listOf(none, older)) {
            // The one a new phone marks is a pick too, once she picks it.
            val target = newPhone(later).apply { settings.saveHalachic(Presets.of(PresetId.NEW_PHONE)) }
            target.entries.add(EntryType.SIGHTING, later.now(), brooklyn)
            target.restoreFrom(source)
            assertEquals(PresetId.NEW_PHONE, target.settings.halachic().preset)
        }
    }

    @Test
    fun aPhoneWithNoEntriesTakesTheCalendarInAFileWhole() {
        val later = TestClock(clock.time + 60.minutes)
        val chabad = Presets.of(PresetId.CHABAD)
        val custom = chabad.copy(preset = PresetId.CUSTOM)
        for (kept in listOf(Presets.of(PresetId.UNSTORED), chabad, custom)) {
            val source = freshStore(clock).apply { add(sampleSighting()) }
            if (kept.preset != PresetId.UNSTORED) source.settings.saveHalachic(kept)
            // Set up a minute ago, with a Custom of its own.
            val target = newPhone(later).apply { settings.saveHalachic(Presets.custom(PresetId.NEW_PHONE)) }
            target.restoreFrom(source)
            assertEquals(source.snapshot(), target.snapshot())
            assertEquals(kept, target.settings.halachic())
        }
    }

    @Test
    fun aFileWithNoPresetLeavesNoTraceOfTheNewPhonesPreset() {
        val chabad = freshStore(clock).apply { settings.saveHalachic(Presets.of(PresetId.CHABAD)) }
        chabad.add(sampleSighting())
        val used = newPhone(TestClock(clock.time + 60.minutes)).apply { add(sampleSighting()) }
        used.restoreFrom(freshStore(clock).apply { add(sampleSighting()) })
        assertEquals(PresetId.CHASSIDISH, used.settings.halachic().preset)
        // So a pick of hers applies wherever the two meet, though it was made before.
        val picked = freshStore(clock).apply { restoreFrom(chabad) }
        picked.restoreFrom(used)
        used.restoreFrom(chabad)
        for (store in listOf(picked, used)) assertEquals(PresetId.CHABAD, store.settings.halachic().preset)
    }

    @Test
    fun aNewPhonesCalendarDoesNotChangeAPhoneInUseThatNeverPicked() {
        val used = freshStore(clock).apply { add(sampleSighting()) }
        used.restoreFrom(newPhone())
        assertEquals(PresetId.CHASSIDISH, used.settings.halachic().preset)
        // One she picked there does come with the file.
        val picked = newPhone().apply { settings.saveHalachic(Presets.of(PresetId.CHABAD)) }
        used.restoreFrom(picked)
        assertEquals(PresetId.CHABAD, used.settings.halachic().preset)
    }

    @Test
    fun perPhoneSettingsNeverLeaveThePhone() {
        val source = busyStore()
        val target = freshStore()
        target.replay(source.changeLog.all())
        assertEquals(JsonPrimitive(false), source.settings[TestSetting("notifications.enabled")])
        assertNull(target.settings[TestSetting("notifications.enabled")])
        source.changeLog.all().forEach { assertNotEquals("notifications.enabled", it.rowId) }
    }

    @Test
    fun replayIsTheSameInAnyOrderAndTwice() {
        val source = busyStore()
        val records = source.changeLog.all()
        val reversed = freshStore().apply { replay(records.reversed()) }
        val twice = freshStore().apply { repeat(2) { replay(records) } }
        assertEquals(source.snapshot(), reversed.snapshot())
        assertEquals(source.snapshot(), twice.snapshot())
        assertEquals(records.size, twice.changeLog.all().size)
    }

    @Test
    fun twoPhonesConverge() {
        val wifeClock = TestClock()
        val wife = freshStore(wifeClock)
        val e = wife.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-01T16:00:00Z"), brooklyn)
        // The second phone's clock is an hour behind, but it edits after seeing the first phone's change.
        val otherClock = TestClock(wifeClock.time - 60.minutes)
        val other = freshStore(otherClock)
        other.replay(wife.changeLog.all())
        other.entries.edit(e.id, at = Instant.parse("2026-11-01T17:00:00Z"))
        wifeClock.advance(1.seconds)
        wife.entries.add(EntryType.HEFSEK, Instant.parse("2026-11-05T20:00:00Z"), brooklyn)

        wife.replay(other.changeLog.all())
        other.replay(wife.changeLog.all())
        assertEquals(wife.snapshot(), other.snapshot())
        // The later edit wins although its phone's clock was behind.
        assertEquals(Instant.parse("2026-11-01T17:00:00Z"), wife.entries.get(e.id)!!.at)
    }

    @Test
    fun anOlderRecordDoesNotOverwriteANewerRow() {
        val store = freshStore(clock)
        val e = store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-01T16:00:00Z"), brooklyn)
        val first = store.changeLog.all().single()
        clock.advance(1.minutes)
        store.entries.edit(e.id, at = Instant.parse("2026-11-01T18:00:00Z"))
        store.replay(listOf(first))
        assertEquals(Instant.parse("2026-11-01T18:00:00Z"), store.entries.get(e.id)!!.at)
    }

    @Test
    fun theClockMovesPastReplayedRecords() {
        val source = busyStore()
        val target = freshStore(TestClock(Instant.parse("2020-01-01T00:00:00Z")))
        target.replay(source.changeLog.all())
        val newest = source.changeLog.all().maxOf { it.hlc }
        val added = target.entries.add(EntryType.BEDIKAH, Instant.parse("2026-11-09T12:00:00Z"), brooklyn)
        assertTrue(added.version.hlc > newest)
    }

    @Test
    fun anotherDataFormatIsRefused() {
        val source = busyStore()
        val target = freshStore()
        assertFailsWith<SyncFormatMismatchException> {
            target.replay(
                source.changeLog.all(),
                syncFormatVersion = 2,
            )
        }
        assertEquals(0, target.changeLog.size())
    }

    @Test
    fun aRecordWhoseRowDoesNotMatchIsRefusedAndNothingIsWritten() {
        val source = busyStore()
        val good = source.changeLog.all()
        val bad = good.first().copy(rowId = "someone-else")
        val target = freshStore()
        assertFailsWith<IllegalStateException> { target.replay(good.drop(1) + bad) }
        assertEquals(0, target.changeLog.size())
        assertEquals(emptyList(), target.entries.active())
    }

    @Test
    fun aRecordFromANewerVersionIsRefusedAndNothingIsWritten() {
        val records = busyStore().changeLog.all()

        /** The records with [from] changed to [to] in the first one that holds it. */
        fun newer(
            from: String,
            to: String,
        ): List<ChangeRecord> {
            val i = records.indexOfFirst { from in it.contents }
            return records.toMutableList().also { it[i] = it[i].copy(contents = it[i].contents.replace(from, to)) }
        }
        // A new entry type, a time zone this phone does not know, a new preset and a new option of a rule.
        for (changed in listOf(
            newer("\"sighting\"", "\"future\""),
            newer("America/New_York", "Mars/Olympus"),
            newer("\"custom\"", "\"future\""),
            newer("\"next-night\"", "\"future\""),
        )) {
            val target = freshStore()
            // Read before, as an open app has: what is kept in memory must not hide the bad row.
            val rules = target.settings.halachic()
            assertFailsWith<NewerDataException> { target.replay(changed) }
            assertEquals(rules, target.settings.halachic())
            assertEquals(0, target.changeLog.size())
            assertEquals(emptyList(), target.entries.active())
        }
    }

    /** A false calendar may hold any; an engine or a clock given them would stop the app for good. */
    @Test
    fun aTimeOrAPlaceThatNoPhoneGivesIsRefusedAndNothingIsWritten() {
        val good = busyStore().changeLog.all().first()

        fun with(
            field: String,
            value: String,
        ) = good.copy(contents = good.contents.replace(Regex("\"$field\":[^,]+"), "\"$field\":$value"))

        fun at(hlc: Hlc) = good.copy(hlc = hlc, contents = good.contents.replace(good.hlc.encode(), hlc.encode()))
        val ends =
            listOf(
                "1898-12-31T23:59:59Z",
                "2200-01-01T00:00:01Z",
            ).map { Instant.parse(it).toEpochMilliseconds() }
        val times =
            listOf("effective_epoch", "created_epoch", "updated_epoch").flatMap { field ->
                (ends + Long.MIN_VALUE + Long.MAX_VALUE).map { with(field, "$it") }
            }
        val clocks = listOf(Hlc(ends.last(), 0), Hlc(Hlc.MAX_WALL_MILLIS, Hlc.MAX_COUNTER)).map(::at)
        val places = listOf(with("lat", "90.1"), with("lng", "-180.1"), with("tz_id", "\"+02:00\""))
        for (bad in times + clocks + places) {
            val target = freshStore(clock)
            assertFailsWith<NewerDataException>(bad.contents) { target.replay(listOf(bad)) }
            assertEquals(0, target.changeLog.size())
            // Its own clock is as it was.
            val added = target.entries.add(EntryType.BEDIKAH, clock.now(), brooklyn)
            assertEquals(clock.now().toEpochMilliseconds(), added.version.hlc.wallMillis)
        }
        freshStore().replay(
            listOf(with("effective_epoch", "${ends.first() + 1000}"), at(Hlc(ends.last() - 1000, 0))),
        )
    }

    @Test
    fun aRestoreBringsTheBedikosSheIsRemindedOf() {
        val old = freshStore(clock).also { it.settings.saveBedikahPlan(days147()) }
        val newPhone = freshStore(clock)
        newPhone.restoreFrom(old)
        assertEquals(days147(), newPhone.settings.bedikahPlan())
    }
}
