package app.fortyseah.data

import app.fortyseah.data.db.Change_log
import kotlin.time.Instant

/**
 * The change log: one record per change to an entry or a shared setting, in the order they were made here.
 * Backup, restore, spouse sync and moving phones copy these records and [apply] them on the other side.
 */
class ChangeLog internal constructor(
    private val store: LocalStore,
) {
    private val queries get() = store.db.changeLogQueries

    /** Every record, oldest first. */
    fun all(): List<ChangeRecord> = queries.all().executeAsList().map { it.toRecord() }

    internal fun size(): Long = queries.count().executeAsOne()

    internal fun append(record: ChangeRecord) =
        queries.append(record.table, record.rowId, record.hlc.encode(), record.deviceId, record.contents)

    /**
     * A row is written only if newer (higher hlc, ties by device id), so any order gives the same result. A different
     * [syncFormatVersion], or a row this version cannot read, is refused with [NewerDataException] and nothing changes.
     */
    internal fun apply(
        records: List<ChangeRecord>,
        syncFormatVersion: Int = LocalStore.SYNC_FORMAT_VERSION,
    ) {
        if (syncFormatVersion != LocalStore.SYNC_FORMAT_VERSION) {
            throw SyncFormatMismatchException(syncFormatVersion, LocalStore.SYNC_FORMAT_VERSION)
        }
        store.transaction {
            for (record in records) {
                readable { require(record.hlc.wallMillis in TIMES) }
                store.clock.observe(record.hlc)
                append(record)
                when (record.table) {
                    ChangeRecord.ENTRIES -> {
                        val row = recordJson.decodeFromString(EntryRecord.serializer(), record.contents)
                        record.checkRow(row.id, row.hlc, row.deviceId)
                        readable {
                            StoredEntry.fromRecord(row)
                            require(row.run { listOf(effectiveEpoch, createdEpoch, updatedEpoch) }.all { it in TIMES })
                        }
                        val current = store.entries.currentVersion(row.id)
                        if (current == null || record.version > current) store.entries.upsert(row)
                    }

                    ChangeRecord.SETTINGS -> {
                        val row = recordJson.decodeFromString(SettingRecord.serializer(), record.contents)
                        record.checkRow(row.key, row.hlc, row.deviceId)
                        check(row.scope == SettingScope.SHARED.key) { "Per-phone settings are never replayed" }
                        val current = store.settings.currentVersion(row.key)
                        if (current == null || record.version > current) store.settings.upsert(row)
                    }

                    else -> {
                        throw IllegalArgumentException("Unknown table: ${record.table}")
                    }
                }
            }
            readable { store.settings.halachic() }
            store.saveClock()
        }
    }

    private fun ChangeRecord.checkRow(
        id: String,
        hlc: String,
        deviceId: String,
    ) = check(id == rowId && hlc == this.hlc.encode() && deviceId == this.deviceId) { "Record does not match its row" }

    /** An unknown entry type, time zone, preset or rule value, or an absurd time, would break every later read. */
    private fun readable(read: () -> Unit) {
        try {
            read()
        } catch (e: IllegalArgumentException) {
            throw NewerDataException("A record this app version cannot read", e)
        }
    }
}

/**
 * The times that records from elsewhere may give, in epoch milliseconds. The date picker begins at 1900, and between
 * these the engine stays quick; a false record's could hang it, or leave this phone's clock no room.
 */
internal val TIMES: LongRange =
    Instant
        .parse(
            "1899-01-01T00:00:00Z",
        ).toEpochMilliseconds()..Instant.parse("2200-01-01T00:00:00Z").toEpochMilliseconds()

/** Records this app cannot read, most likely written by a newer version: the user is told to update. */
open class NewerDataException(
    message: String,
    cause: Throwable? = null,
) : IllegalStateException(message, cause)

/** Records were written in another data format; the app with the older format needs an update. */
class SyncFormatMismatchException(
    val theirs: Int,
    val ours: Int,
) : NewerDataException("Data format $theirs cannot be read by this app (format $ours). Update the app.")

internal fun Change_log.toRecord() = ChangeRecord(table_name, row_id, Hlc.parse(hlc), device_id, contents)
