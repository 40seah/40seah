package app.fortyseah.data

import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.data.db.FortyseahDatabase
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.plusAssign
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * The phone's database: the user's entries and settings, the change log, and meta. Only what the user entered
 * is stored; the engine calculates everything else.
 *
 * Open the driver with the platform's `openDriver` function, which creates the schema or migrates it. Writes
 * are not thread-safe on their own; the app makes them from one place.
 */
class LocalStore(
    driver: SqlDriver,
    private val wallClock: Clock = Clock.System,
) {
    internal val db = FortyseahDatabase(driver)

    /** This phone's random id, made once on first open. It names no person and never changes. */
    val deviceId: String

    internal val clock: HybridLogicalClock

    val entries = EntryRepository(this)
    val settings = SettingsRepository(this)
    val changeLog = ChangeLog(this)

    init {
        var id: String? = null
        var last = Hlc.ZERO
        db.transaction {
            val schema = meta(SCHEMA_VERSION_KEY)?.toInt()
            check(
                schema == null || schema <= SCHEMA_VERSION,
            ) { "Database schema $schema is newer than this app ($SCHEMA_VERSION)" }
            db.metaQueries.put(SCHEMA_VERSION_KEY, SCHEMA_VERSION.toString())
            db.metaQueries.put(SYNC_FORMAT_VERSION_KEY, SYNC_FORMAT_VERSION.toString())
            id = meta(DEVICE_ID_KEY) ?: Uuid.random().toString().also { db.metaQueries.put(DEVICE_ID_KEY, it) }
            last = meta(HLC_KEY)?.let { Hlc.parse(it) } ?: Hlc.ZERO
        }
        deviceId = checkNotNull(id)
        clock = HybridLogicalClock({ wallClock.now().toEpochMilliseconds() }, last)
    }

    /** The schema version recorded in meta. */
    internal val schemaVersion: Int get() = checkNotNull(meta(SCHEMA_VERSION_KEY)).toInt()

    /** The sync format version recorded in meta. */
    internal val syncFormatVersion: Int get() = checkNotNull(meta(SYNC_FORMAT_VERSION_KEY)).toInt()

    internal fun newId(): String = Uuid.random().toString()

    @OptIn(ExperimentalAtomicApi::class)
    internal fun <T> transaction(body: () -> T): T =
        try {
            db.transactionWithResult { body() }
        } finally {
            version += 1
        }

    @OptIn(ExperimentalAtomicApi::class)
    private val version = AtomicLong(0)

    /**
     * Moves on after every transaction, committed or rolled back, so what was read from the database before it is
     * read again. Only writes run in transactions.
     */
    @OptIn(ExperimentalAtomicApi::class)
    internal val dataVersion: Long get() = version.load()

    /** Runs [body] in a transaction with a new clock value for this change, and saves the clock with it. */
    internal fun <T> write(body: (Version, Instant) -> T): T =
        transaction {
            val result = body(Version(clock.next(), deviceId), wallClock.now())
            saveClock()
            result
        }

    internal fun log(record: ChangeRecord) {
        db.changeLogQueries.append(record.table, record.rowId, record.hlc.encode(), record.deviceId, record.contents)
    }

    internal fun saveClock() {
        db.metaQueries.put(HLC_KEY, clock.last.encode())
    }

    private fun meta(key: String): String? = db.metaQueries.get(key).executeAsOneOrNull()

    companion object {
        /** The schema this app writes. SQLDelight's schema version: 1 plus the number of migration files. */
        val SCHEMA_VERSION: Int = FortyseahDatabase.Schema.version.toInt()

        /** The format of change records and backups. Raised only when a row's JSON changes meaning. */
        const val SYNC_FORMAT_VERSION: Int = 1

        const val SCHEMA_VERSION_KEY = "schema_version"
        const val SYNC_FORMAT_VERSION_KEY = "sync_format_version"
        const val DEVICE_ID_KEY = "device_id"
        const val HLC_KEY = "hlc"
    }
}
