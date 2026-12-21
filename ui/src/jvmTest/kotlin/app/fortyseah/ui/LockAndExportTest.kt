package app.fortyseah.ui

import app.fortyseah.data.LocalStore
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.days147
import app.fortyseah.testing.freshStore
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
        model.selectTab(Tab.Settings)
        assertTrue(model.locked)
        assertTrue(pressBack(model))
        assertEquals(Tab.Settings, model.tab)
    }

    @Test
    fun anExportOpensOnAnotherPhoneWithTheSamePassphrase() =
        runBlocking {
            val store = store()
            val model = AppModel(store, platform, clock)
            assertTrue(model.canExport())
            store.entries.add(EntryType.SIGHTING, now, brooklyn)
            val file = model.exportFile("correct horse")
            // With days 1, 4 and 7 kept, a backup carries them to a new phone, over its empty start.
            store.settings.saveBedikahPlan(days147())
            val planned = model.exportFile("correct horse")
            val fresh = AppModel(store(), platform, clock).pastFirstRun()
            assertEquals(ImportResult.DONE, fresh.importFile(planned, "correct horse"))
            assertEquals(days147(), fresh.halachic().bedikos)
            assertTrue(model.exportName().matches(Regex("""40seah-\d{4}-\d{2}-\d{2}\.40seah""")))

            // A new phone keeps no bedikah; her backup, made before she ticked any, brings back every one (ADR 0088).
            val other = AppModel(store(), platform, clock).pastFirstRun()
            assertEquals(BedikahPlan.NONE, other.halachic().bedikos)
            assertEquals(ImportResult.WRONG_PASSPHRASE, other.importFile(file, "correct house"))
            assertEquals(ImportResult.NOT_A_FILE, other.importFile("hello".encodeToByteArray(), "correct horse"))
            assertEquals(0, other.sightingCount())
            assertEquals(ImportResult.DONE, other.importFile(file, "correct horse"))
            assertEquals(1, other.sightingCount())
            assertEquals(BedikahPlan.EVERY, other.halachic().bedikos)
            // Restoring twice adds nothing.
            assertEquals(ImportResult.DONE, other.importFile(file, "correct horse"))
            assertEquals(1, other.sightingCount())
        }
}
