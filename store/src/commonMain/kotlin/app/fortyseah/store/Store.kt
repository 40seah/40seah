package app.fortyseah.store

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.store.db.FortyseahDatabase
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.plusAssign
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * The phone's database: only what the user entered, as the rest is worked out. Open the driver with `openDriver`,
 * which migrates. Writes are not thread-safe.
 */
open class Store(
    private val driver: SqlDriver,
    private val wallClock: Clock = Clock.System,
) {
    @StoreParts
    val db = FortyseahDatabase(driver)

    /** This phone's random id, made once on first open. It names no person and never changes. */
    val deviceId: String

    @StoreParts
    val clock: HybridLogicalClock

    val changeLog = ChangeLog(this)

    /** Called for each change to a shared row made on this phone, once it is saved. Not for the records of a file. */
    var onLogged: () -> Unit = {}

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
        cleanUpIfDue()
        deviceId = checkNotNull(id)
        clock = HybridLogicalClock({ wallClock.now().toEpochMilliseconds() }, last)
    }

    @StoreParts
    val schemaVersion: Int get() = checkNotNull(meta(SCHEMA_VERSION_KEY)).toInt()

    @StoreParts
    val syncFormatVersion: Int get() = checkNotNull(meta(SYNC_FORMAT_VERSION_KEY)).toInt()

    /** Fails while this phone may not change what is shared. Any phone may, unless its store says otherwise. */
    @StoreParts
    open fun checkCanEdit() = Unit

    /** Called after a transaction that did not save, or not yet: what is kept in memory is read again. */
    protected open fun notSaved() = Unit

    /** Saves every write made in [body] together: all of them, or none if it fails or the app stops before its end. */
    @OptIn(ExperimentalAtomicApi::class)
    fun <T> transaction(body: () -> T): T {
        var committed = false
        try {
            return db.transactionWithResult {
                afterCommit { committed = true }
                body()
            }
        } finally {
            version += 1
            // Undone, however it failed, or still inside another transaction.
            if (!committed) notSaved()
        }
    }

    @OptIn(ExperimentalAtomicApi::class)
    private val version = AtomicLong(0)

    /**
     * Moves on after every transaction, committed or rolled back, so what was read from the database before it is
     * read again. Only writes run in transactions.
     */
    @StoreParts
    @OptIn(ExperimentalAtomicApi::class)
    val dataVersion: Long get() = version.load()

    /**
     * Runs [body] in a transaction with a new clock value for this change, and saves the clock with it. A [shared]
     * change is refused while this phone may not make it ([checkCanEdit]).
     */
    @StoreParts
    fun <T> write(
        shared: Boolean,
        body: (Version, Instant) -> T,
    ): T {
        if (shared) checkCanEdit()
        return transaction {
            val result = body(Version(clock.next(), deviceId), wallClock.now())
            saveClock()
            result
        }
    }

    /** Logs a change made on this phone, in the transaction that makes it. */
    @StoreParts
    fun log(record: ChangeRecord) =
        db.transaction {
            changeLog.append(record)
            onceCommitted { onLogged() }
        }

    /** Runs [then] once the transaction it is called in is saved, and never if that is undone. */
    @OptIn(ExperimentalAtomicApi::class)
    fun onceCommitted(then: () -> Unit) =
        db.transaction {
            afterCommit {
                // Before [transaction] does it, so that [then] reads this change.
                version += 1
                then()
            }
        }

    /** For a transaction that removes rows: until the clean-up, what they held is still in the file's freed pages. */
    @StoreParts
    fun cleanUpOnceCommitted() =
        db.transaction {
            db.metaQueries.put(CLEAN_UP_KEY, "due")
            afterCommit { cleanUp() }
        }

    /** Tries again a clean-up that did not get done, as when the file was in use or the phone full. */
    @StoreParts
    fun cleanUpIfDue() {
        if (meta(CLEAN_UP_KEY) != null) cleanUp()
    }

    private fun cleanUp() {
        try {
            driver.execute(null, "VACUUM", 0)
            // As a query, since it answers with a row. The first column is 1 when the log is in use and was not emptied.
            val inUse =
                driver.executeQuery(
                    null,
                    "PRAGMA wal_checkpoint(TRUNCATE)",
                    { cursor ->
                        cursor.next()
                        QueryResult.Value(cursor.getLong(0))
                    },
                    0,
                )
            if (inUse.value == 0L) db.metaQueries.remove(CLEAN_UP_KEY)
        } catch (e: Exception) {
            // Each platform throws its own, as when the phone is full. The mark stays, so it is tried again.
        }
    }

    @StoreParts
    fun saveClock() {
        db.metaQueries.put(HLC_KEY, clock.last.encode())
    }

    /** The value of the `meta` row [key]; null when there is none. */
    @StoreParts
    fun meta(key: String): String? = db.metaQueries.get(key).executeAsOneOrNull()

    companion object {
        /** The schema this app writes. SQLDelight's schema version: 1 plus the number of migration files. */
        val SCHEMA_VERSION: Int = FortyseahDatabase.Schema.version.toInt()

        /** The format of records and backups. Raised when a field's meaning changes or a required one goes, only then. */
        const val SYNC_FORMAT_VERSION: Int = 1

        private const val SCHEMA_VERSION_KEY = "schema_version"
        private const val SYNC_FORMAT_VERSION_KEY = "sync_format_version"
        private const val DEVICE_ID_KEY = "device_id"
        private const val HLC_KEY = "hlc"

        /** Set from a removal until its clean-up is done. */
        @StoreParts
        const val CLEAN_UP_KEY = "clean_up"
    }
}
