package app.fortyseah.data.sync

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.data.LocalStore
import app.fortyseah.data.openDriver
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestKeyLock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.add
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleCycle
import kotlinx.coroutines.test.runTest
import java.io.File
import java.sql.DriverManager
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What is removed is in none of the bytes of the database's files. */
class RemovedForGoodTest {
    private val now = TestClock()

    /** A phone's database in a folder of its own, in one of the journal modes phones use. */
    private inner class Phone(
        mode: String,
    ) : AutoCloseable {
        private val folder = createTempDirectory("phone").toFile()

        // A database in use says so at once: no test waits in real time.
        private val url = File(folder, "synthetic.db").path + "?journal_mode=$mode&busy_timeout=0"

        fun driver() = openDriver(url)

        fun open(driver: SqlDriver = driver()) = LocalStore(driver, now)

        /** Kept open once it has read, as a phone's own is: the last one to close would tidy the write-ahead log away. */
        val connection =
            open().let { DriverManager.getConnection("jdbc:sqlite:$url") }.also { reading ->
                reading.createStatement().use { it.executeQuery("SELECT * FROM meta").close() }
            }

        fun holds(text: String) = folder.listFiles()!!.any { text in it.readBytes().toString(Charsets.ISO_8859_1) }

        override fun close() {
            connection.close()
            folder.deleteRecursively()
        }
    }

    /** The iPhone's mode is WAL. Android's is WAL or TRUNCATE, by its version. */
    private fun onEachPhone(check: Phone.() -> Unit) =
        listOf("WAL", "TRUNCATE").forEach { mode -> Phone(mode).use(check) }

    /** Forty synthetic entries with [NOTE], more than a page of the file holds. */
    private fun LocalStore.fill() =
        apply { transaction { repeat(40) { entries.add(EntryType.BEDIKAH, now.time, brooklyn, note = NOTE) } } }

    private fun cleanUpIsDue(store: LocalStore) =
        store.db.metaQueries
            .get(LocalStore.CLEAN_UP_KEY)
            .executeAsOneOrNull() != null

    @Test
    fun whatIsRemovedIsNotInTheFile() =
        onEachPhone {
            val store = open().fill()
            assertTrue(holds(NOTE))
            store.removeCalendar {}
            assertFalse(holds(NOTE), "removed")

            val hers = freshStore(now).apply { add(sampleCycle()) }.currentCalendar()
            store.fill().replaceCalendar(hers, LocalStore.SYNC_FORMAT_VERSION) {}
            assertFalse(holds(NOTE), "replaced")
            store.transaction { store.fill().removeCalendar {} }
            assertFalse(holds(NOTE), "removed inside another transaction")
            store.replaceCalendar(hers, LocalStore.SYNC_FORMAT_VERSION) {}
            assertTrue(holds(hers.first().rowId), "hers is there")
            assertFalse(cleanUpIsDue(store))
        }

    @Test
    fun aCleanUpCutShortIsDoneAtTheNextOpen() =
        onEachPhone {
            open(StoppedBeforeCleanUp(driver())).fill().removeCalendar {}
            assertTrue(holds(NOTE), "removed, but its bytes are still in the file")
            val again = open()
            assertFalse(holds(NOTE))
            assertEquals(emptyList(), again.entries.active())
            assertFalse(cleanUpIsDue(again))
        }

    /** A store whose calendar was removed while its file was being read, so that the clean-up is still due. */
    private fun Phone.removedWhileRead(): LocalStore {
        val store = open().fill()
        connection.createStatement().use { reader ->
            reader.executeQuery("SELECT * FROM entries").use { rows ->
                assertTrue(rows.next())
                store.removeCalendar {}
                assertTrue(holds(NOTE) && cleanUpIsDue(store))
            }
        }
        return store
    }

    @Test
    fun aCleanUpWhileTheFileIsReadIsDoneAtTheNextOpen() =
        Phone("WAL").use { phone ->
            phone.removedWhileRead()
            phone.open()
            assertFalse(phone.holds(NOTE))
        }

    @Test
    fun aCleanUpStillDueIsDoneAtTheNextSync() =
        runTest {
            Phone("WAL").use { phone ->
                val store = phone.removedWhileRead()
                val sharing = SharingPhone(JcaPhoneCrypto, TestKeyLock(), { error("This phone does not share") })
                assertFalse(Sharing(store, sharing, now).sync())
                assertFalse(phone.holds(NOTE) || cleanUpIsDue(store))
            }
        }

    /** The app is stopped once the removal is saved, before its clean-up. */
    private class StoppedBeforeCleanUp(
        private val driver: SqlDriver,
    ) : SqlDriver by driver {
        override fun execute(
            identifier: Int?,
            sql: String,
            parameters: Int,
            binders: (SqlPreparedStatement.() -> Unit)?,
        ): QueryResult<Long> {
            check(sql != "VACUUM") { "Synthetic: the app was stopped" }
            return driver.execute(identifier, sql, parameters, binders)
        }
    }

    private companion object {
        const val NOTE = "a-synthetic-note-that-must-go"
    }
}
