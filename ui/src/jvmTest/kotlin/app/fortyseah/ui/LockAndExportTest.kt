package app.fortyseah.ui

import app.fortyseah.data.LocalStore
import app.fortyseah.data.openDriver
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class LockAndExportTest {
    private val brooklyn = Place(40.6501, -73.9496, "America/New_York", label = "Brooklyn, NY")
    private val files = mutableListOf<File>()
    private var now = Instant.parse("2026-12-09T17:00:00Z")
    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }
    private val platform =
        object : Platform {
            override val canPickFiles: Boolean get() = true
        }

    private fun store(): LocalStore {
        val file = File.createTempFile("fortyseah-test", ".db").also { it.delete() }
        files += file
        return LocalStore(openDriver(file.absolutePath), clock)
    }

    private fun pass(time: Duration) {
        now += time
    }

    @AfterTest
    fun cleanUp() {
        files.forEach { it.delete() }
    }

    @Test
    fun theLockComesBackAfterAMinuteAway() {
        val store = store()
        val model = AppModel(store, platform, clock)
        assertFalse(model.locked)
        model.setAppLock(true)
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
        model.setAppLock(false)
        model.leaveApp()
        pass(10 * AppModel.LOCK_GRACE)
        model.returnToApp()
        assertFalse(model.locked)
    }

    @Test
    fun anExportOpensOnAnotherPhoneWithTheSamePassphrase() =
        runBlocking {
            val store = store()
            val model = AppModel(store, platform, clock)
            assertTrue(model.canExport())
            store.entries.add(EntryType.SIGHTING, now, brooklyn)
            val file = model.exportFile("correct horse")
            assertTrue(model.exportName().matches(Regex("""40seah-\d{4}-\d{2}-\d{2}\.40seah""")))

            val other = AppModel(store(), platform, clock)
            assertEquals(ImportResult.WRONG_PASSPHRASE, other.importFile(file, "correct house"))
            assertEquals(ImportResult.NOT_A_FILE, other.importFile("hello".encodeToByteArray(), "correct horse"))
            assertEquals(0, other.sightingCount())
            assertEquals(ImportResult.DONE, other.importFile(file, "correct horse"))
            assertEquals(1, other.sightingCount())
            // Restoring twice adds nothing.
            assertEquals(ImportResult.DONE, other.importFile(file, "correct horse"))
            assertEquals(1, other.sightingCount())
        }
}
