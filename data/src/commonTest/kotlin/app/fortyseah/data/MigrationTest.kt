package app.fortyseah.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.store.Store
import app.fortyseah.store.db.FortyseahDatabase
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.emptyDriver
import app.fortyseah.testing.freshStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * With each new migration file, freeze the schema it migrates from here as the next `SchemaVn` and add it to
 * [released].
 */
class MigrationTest {
    private val released: Map<Int, List<String>> = mapOf(1 to SchemaV1.statements, 2 to SchemaV2.statements)

    @Test
    fun theCurrentSchemaIsTheLastReleasedOneOrOneAfterIt() {
        assertEquals(3, Store.SCHEMA_VERSION)
        assertTrue(Store.SCHEMA_VERSION - released.keys.max() in 0..1)
    }

    @Test
    fun everyReleasedSchemaMigratesWithItsData() {
        for ((version, statements) in released) {
            val driver = emptyDriver()
            statements.forEach { driver.execute(null, it, 0) }
            driver.execute(null, SAMPLE_ENTRY, 0)
            driver.execute(null, OLD_TICKS_SWITCH, 0)
            driver.execute(
                null,
                "INSERT INTO meta(key, value) VALUES ('schema_version', '$version'), ('device_id', 'old-phone')",
                0,
            )

            FortyseahDatabase.Schema.migrate(driver, version.toLong(), FortyseahDatabase.Schema.version)

            assertEquals(freshObjects(), objects(driver), "schema after migrating from version $version")
            val store = LocalStore(driver, TestClock())
            assertEquals(Store.SCHEMA_VERSION, store.schemaVersion)
            assertEquals("old-phone", store.deviceId)
            val entry = store.entries.active().single()
            assertEquals(EntryType.SIGHTING, entry.type)
            assertEquals("Brooklyn, NY", entry.place.label)
            assertEquals("America/New_York", entry.place.tzId)
            // The switch that hid Today's check-offs is gone (ADR 0088).
            assertEquals(null, store.settings.all()["bedikah-ticks-hidden"])
            // The migrated database takes new writes.
            store.entries.delete(entry.id)
            assertEquals(1, store.entries.recentlyDeleted().size)
        }
    }

    @Test
    fun aDatabaseFromANewerAppIsRefused() {
        val driver = emptyDriver()
        FortyseahDatabase.Schema.create(driver)
        driver.execute(null, "INSERT INTO meta(key, value) VALUES ('schema_version', '99')", 0)
        assertFailsWith<IllegalStateException> { LocalStore(driver) }
    }

    @Test
    fun aNewDatabaseRecordsItsVersionsAndAPhoneId() {
        val store = freshStore()
        assertEquals(Store.SCHEMA_VERSION, store.schemaVersion)
        assertEquals(Store.SYNC_FORMAT_VERSION, store.syncFormatVersion)
        assertEquals(36, store.deviceId.length)
    }

    private fun freshObjects(): List<String> =
        emptyDriver()
            .also {
                FortyseahDatabase.Schema.create(it)
            }.let { objects(it) }

    /** Tables and indexes, with their SQL, whitespace-normalized. */
    private fun objects(driver: SqlDriver): List<String> =
        driver
            .executeQuery(
                null,
                "SELECT type, name, sql FROM sqlite_master WHERE name NOT LIKE 'sqlite_%' ORDER BY type, name",
                { cursor ->
                    val rows = mutableListOf<String>()
                    while (cursor.next().value) {
                        val sql = cursor.getString(2).orEmpty().replace(Regex("\\s+"), " ")
                        rows += "${cursor.getString(0)} ${cursor.getString(1)}: $sql"
                    }
                    QueryResult.Value(rows)
                },
                0,
            ).value

    private companion object {
        const val OLD_TICKS_SWITCH =
            "INSERT INTO settings(key, value, scope, hlc, device_id) " +
                "VALUES ('bedikah-ticks-hidden', 'true', 'device', '001761926400000:00000', 'old-phone')"

        const val SAMPLE_ENTRY =
            "INSERT INTO entries(id, type, effective_epoch, lat, lng, place_label, tz_id, " +
                "created_epoch, updated_epoch, hlc, device_id, author_role) " +
                "VALUES ('8c1f3d2e-0000-4000-8000-000000000001', 'sighting', 1761926400000, " +
                "40.6782, -73.9442, 'Brooklyn, NY', 'America/New_York', 1761926400000, 1761926400000, " +
                "'001761926400000:00000', 'old-phone', 'wife')"
    }
}
