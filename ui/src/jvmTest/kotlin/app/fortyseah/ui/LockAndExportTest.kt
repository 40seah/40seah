package app.fortyseah.ui

import app.fortyseah.data.LocalStore
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.add
import app.fortyseah.testing.days147
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSighting
import app.fortyseah.ui.model.Flag
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class LockAndExportTest {
    private val clock = TestClock(Instant.parse("2026-12-09T17:00:00Z"))
    private var now: Instant by clock::time
    private val platform =
        object : Platform {
            override val canPickFiles: Boolean get() = true
        }

    private fun store(): LocalStore = freshStore(clock)

    private fun pass(time: Duration) {
        now += time
    }

    @Test
    fun theLockComesBackAfterAMinuteAway() {
        val store = store()
        val model = AppModel(store, platform, clock)
        assertFalse(model.locked)
        model.setFlag(Flag.APP_LOCK, true)
        model.leaveApp()
        pass(30.seconds)
        model.returnToApp()
        assertFalse(model.locked, "a quick look away stays open")
        model.leaveApp()
        pass(AppModel.LOCK_GRACE)
        model.returnToApp()
        assertTrue(model.locked)
        model.unlock()
        assertFalse(model.locked)
        // A cold start with the lock on opens locked.
        assertTrue(AppModel(store, platform, clock).locked)
        model.setFlag(Flag.APP_LOCK, false)
        model.leaveApp()
        pass(AppModel.LOCK_GRACE * 10)
        model.returnToApp()
        assertFalse(model.locked)
    }

    @Test
    fun backBehindTheLockIsLeftToThePhone() {
        val store = store()
        // Past the first run, so without the lock the tabs would show and Back would go to Today.
        AppModel(store, platform, clock).pastFirstRun().setFlag(Flag.APP_LOCK, true)
        val model = AppModel(store, platform, clock)
        model.pages.selectTab(Tab.Settings)
        assertTrue(model.locked)
        assertTrue(pressBack(model))
        assertEquals(Tab.Settings, model.pages.tab)
    }

    @Test
    fun anExportOpensOnAnotherPhoneWithTheSamePassphrase() =
        runBlocking {
            val store = store()
            val model = AppModel(store, platform, clock)
            assertTrue(model.records.canExport())
            store.entries.add(EntryType.SIGHTING, now, brooklyn)
            val file = model.records.exportFile("correct horse")
            // With days 1, 4 and 7 kept, a backup carries them to a new phone.
            store.settings.saveBedikahPlan(days147())
            val planned = model.records.exportFile("correct horse")
            val fresh = AppModel(store(), platform, clock).pastFirstRun()
            assertEquals(ImportResult.DONE, fresh.records.importFile(planned, "correct horse"))
            assertEquals(days147(), fresh.settings.halachic().bedikos)
            assertTrue(model.records.exportName().matches(Regex("""40seah-\d{4}-\d{2}-\d{2}\.40seah""")))

            val other = AppModel(store(), platform, clock).pastFirstRun()
            assertEquals(ImportResult.WRONG_PASSPHRASE, other.records.importFile(file, "correct house"))
            assertEquals(
                ImportResult.NOT_A_FILE,
                other.records.importFile("hello".encodeToByteArray(), "correct horse"),
            )
            assertEquals(0, other.records.sightingCount())
            assertEquals(ImportResult.DONE, other.records.importFile(file, "correct horse"))
            assertEquals(1, other.records.sightingCount())
            // Restoring twice adds nothing.
            assertEquals(ImportResult.DONE, other.records.importFile(file, "correct horse"))
            assertEquals(1, other.records.sightingCount())
        }

    @Test
    fun aRestoreThatChangesTheMinhagSaysSo() =
        runBlocking {
            // A phone in use before the General Ashkenazi preset, which stored none and is counted as Chassidish.
            val old = AppModel(store().apply { add(sampleSighting()) }, platform, clock)
            val file = old.records.exportFile("correct horse")
            val fresh = AppModel(store(), platform, clock).pastFirstRun()
            // As Continue in setup keeps it.
            fresh.settings.pickMarkedPreset()
            assertEquals(PresetId.NEW_PHONE, fresh.settings.halachic().preset)
            assertEquals(ImportResult.DONE_WITH_ANOTHER_MINHAG, fresh.records.importFile(file, "correct horse"))
            assertEquals(PresetId.CHASSIDISH, fresh.settings.halachic().preset)
            assertEquals(ImportResult.DONE, fresh.records.importFile(file, "correct horse"))
            // One that stays another than the file's is named too.
            fresh.settings.choosePreset(PresetId.CHABAD)
            assertEquals(ImportResult.DONE_WITH_ANOTHER_MINHAG, fresh.records.importFile(file, "correct horse"))
            assertEquals(PresetId.CHABAD, fresh.settings.halachic().preset)
        }
}
