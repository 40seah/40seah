package app.fortyseah.data

import app.fortyseah.data.db.Change_log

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

    /** Records after position [seq] here, for sending only what is new. Positions are local to this phone. */
    fun since(seq: Long): List<Pair<Long, ChangeRecord>> =
        queries.since(seq).executeAsList().map {
            it.seq to
                it.toRecord()
        }

    fun size(): Long = queries.count().executeAsOne()

    /**
     * Replays records from a backup or another phone, in one transaction. Each record is kept in this log, and
     * its row is written only if it is newer than the row here (higher hlc, ties broken by device id). The
     * result is the same in any order, and a record already seen changes nothing.
     *
     * [syncFormatVersion] is the format the records were written in; a different one is refused, so the user
     * can be told to update instead of mixing formats.
     */
    fun apply(
        records: List<ChangeRecord>,
        syncFormatVersion: Int = LocalStore.SYNC_FORMAT_VERSION,
    ) {
        if (syncFormatVersion != LocalStore.SYNC_FORMAT_VERSION) {
            throw SyncFormatMismatchException(syncFormatVersion, LocalStore.SYNC_FORMAT_VERSION)
        }
        store.transaction {
            for (record in records) {
                store.clock.observe(record.hlc)
                store.log(record)
                when (record.table) {
                    ChangeRecord.ENTRIES -> {
                        val row = recordJson.decodeFromString(EntryRecord.serializer(), record.contents)
                        check(
                            row.id == record.rowId && row.hlc == record.hlc.encode(),
                        ) { "Record does not match its row" }
                        val current = store.entries.currentVersion(row.id)
                        if (current == null || record.version > current) store.entries.upsert(row)
                    }

                    ChangeRecord.SETTINGS -> {
                        val row = recordJson.decodeFromString(SettingRecord.serializer(), record.contents)
                        check(
                            row.key == record.rowId && row.hlc == record.hlc.encode(),
                        ) { "Record does not match its row" }
                        check(row.scope == SettingScope.SHARED.key) { "Per-phone settings are never replayed" }
                        val current = store.settings.currentVersion(row.key)
                        if (current == null || record.version > current) store.settings.upsert(row)
                    }

                    else -> {
                        throw IllegalArgumentException("Unknown table: ${record.table}")
                    }
                }
            }
            store.saveClock()
        }
    }
}

/** Records were written in another data format; the app with the older format needs an update. */
class SyncFormatMismatchException(
    val theirs: Int,
    val ours: Int,
) : IllegalStateException("Data format $theirs cannot be read by this app (format $ours). Update the app.")

private fun Change_log.toRecord() = ChangeRecord(table_name, row_id, Hlc.parse(hlc), device_id, contents)
