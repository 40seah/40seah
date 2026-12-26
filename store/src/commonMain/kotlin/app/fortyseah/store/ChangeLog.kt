package app.fortyseah.store

import app.fortyseah.store.db.Change_log

/**
 * The change log: one record per change to an entry or a shared setting, in the order they were made here.
 * Backup, restore, sync and moving phones copy these records and replay them on the other side.
 */
class ChangeLog internal constructor(
    private val store: Store,
) {
    private val queries get() = store.db.changeLogQueries

    /** Every record, oldest first. */
    fun all(): List<ChangeRecord> = queries.all().executeAsList().map { it.toRecord() }

    /**
     * What is kept as it is now, each row as the text it was stored as: entries, then shared settings, each by row id.
     * No deleted entry, earlier version or setting of the phone is in it.
     */
    fun current(): List<ChangeRecord> = queries.current().executeAsList().map { it.toRecord() }

    @StoreParts
    fun size(): Long = queries.count().executeAsOne()

    @StoreParts
    fun append(record: ChangeRecord) =
        queries.append(record.table, record.rowId, record.hlc.encode(), record.deviceId, record.contents)
}

private fun Change_log.toRecord() = ChangeRecord(table_name, row_id, Hlc.parse(hlc), device_id, contents)
