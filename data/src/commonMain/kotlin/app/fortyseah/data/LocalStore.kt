package app.fortyseah.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.data.db.FortyseahDatabase
import app.fortyseah.data.sync.ShareState
import app.fortyseah.data.sync.Showing
import app.fortyseah.engine.time.validOrNull
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.plusAssign
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * Only what the user entered is stored; the engine calculates the rest. Open the driver with `openDriver`, which
 * migrates. Writes are not thread-safe.
 */
class LocalStore(
    private val driver: SqlDriver,
    private val wallClock: Clock = Clock.System,
) {
    internal val db = FortyseahDatabase(driver)

    /** This phone's random id, made once on first open. It names no person and never changes. */
    val deviceId: String

    internal val clock: HybridLogicalClock

    val entries = EntryRepository(this)
    val settings = SettingsRepository(this)
    val changeLog = ChangeLog(this)

    private var state: ShareState

    /** Called for each change to the calendar made on this phone, once it is saved. Not for the records of a file. */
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
        state = storedState()
        cleanUpIfDue()
        deviceId = checkNotNull(id)
        clock = HybridLogicalClock({ wallClock.now().toEpochMilliseconds() }, last)
    }

    internal val schemaVersion: Int get() = checkNotNull(meta(SCHEMA_VERSION_KEY)).toInt()

    internal val syncFormatVersion: Int get() = checkNotNull(meta(SYNC_FORMAT_VERSION_KEY)).toInt()

    internal fun newId(): String = Uuid.random().toString()

    /** What sharing keeps between runs, one row of `meta` kept in memory. It never goes among the settings. */
    internal var shareState: ShareState
        get() = state
        set(value) =
            transaction {
                db.metaQueries.put(SHARING_KEY, recordJson.encodeToString(value))
                state = value
            }

    private fun storedState(): ShareState {
        val stored = meta(SHARING_KEY) ?: return ShareState()
        // The decoder's own error quotes the state, with its boxes' names.
        return checkNotNull(validOrNull { recordJson.decodeFromString<ShareState>(stored) }) {
            "The sharing state cannot be read"
        }
    }

    /** Whether this phone shows another phone's calendar. */
    val viewing: Boolean get() = state.pairing is Showing

    /** Whether this phone may change the calendar it holds: the one place that decides it. */
    val canEdit: Boolean get() = !viewing

    internal fun checkCanEdit() = check(canEdit) { "Another phone's calendar is shown here, and only it changes it" }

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
            // Undone, however it failed, or still inside another transaction: the row says what holds.
            if (!committed) state = storedState()
        }
    }

    @OptIn(ExperimentalAtomicApi::class)
    private val version = AtomicLong(0)

    /**
     * Moves on after every transaction, committed or rolled back, so what was read from the database before it is
     * read again. Only writes run in transactions.
     */
    @OptIn(ExperimentalAtomicApi::class)
    internal val dataVersion: Long get() = version.load()

    /**
     * Runs [body] in a transaction with a new clock value for this change, and saves the clock with it. A [shared]
     * change, one to the calendar, is refused while this phone may not make it.
     */
    internal fun <T> write(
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
    internal fun log(record: ChangeRecord) =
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
    internal fun cleanUpOnceCommitted() =
        db.transaction {
            db.metaQueries.put(CLEAN_UP_KEY, "due")
            afterCommit { cleanUp() }
        }

    /** Tries again a clean-up that did not get done, as when the file was in use or the phone full. */
    internal fun cleanUpIfDue() {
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
        internal const val SHARING_KEY = "sharing"

        /** Set from a removal until its clean-up is done. */
        internal const val CLEAN_UP_KEY = "clean_up"
    }
}
