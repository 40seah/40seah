package app.fortyseah.data.sync

import app.fortyseah.data.ChangeRecord
import app.fortyseah.data.LocalStore
import app.fortyseah.data.PhoneCrypto
import app.fortyseah.data.bigEndian
import app.fortyseah.data.toRecord

/**
 * The calendar as it is now, each row as the text it was stored as: entries, then shared settings, each by row id. No
 * deleted entry, earlier version or setting of the phone is in it.
 */
fun LocalStore.currentCalendar(): List<ChangeRecord> =
    db.changeLogQueries
        .current()
        .executeAsList()
        .map { it.toRecord() }

/** Tells whether two phones hold the same calendar. Its form is in docs/FILE-FORMATS.md. */
fun checksum(
    records: List<ChangeRecord>,
    crypto: PhoneCrypto,
): String {
    val pieces =
        records
            .sortedWith(compareBy({ it.table }, { it.rowId }))
            .flatMap { listOf(it.table, it.rowId, it.contents) }
            .map { it.encodeToByteArray() }
            .flatMap { listOf(it.size.bigEndian(), it) }
    val all = ByteArray(pieces.sumOf { it.size })
    var at = 0
    pieces.forEach {
        it.copyInto(all, at)
        at += it.size
    }
    return base64Url.encode(crypto.sha256(all))
}

/**
 * Puts another phone's [records] in place of the whole calendar here and runs [also], all in one transaction. Throws,
 * and changes nothing, for records this version cannot read.
 */
internal fun LocalStore.replaceCalendar(
    records: List<ChangeRecord>,
    syncFormatVersion: Int,
    also: () -> Unit,
) = removeCalendar {
    changeLog.apply(records, syncFormatVersion)
    also()
}

/** Removes every entry, shared setting and change record, from the bytes of the file too, and runs [also] with it. */
internal fun LocalStore.removeCalendar(also: () -> Unit) =
    transaction {
        // One of its own, so that [also] no longer reads what was kept in memory before it.
        transaction {
            cleanUpOnceCommitted()
            db.entriesQueries.removeAll()
            db.settingsQueries.removeShared()
            db.changeLogQueries.removeAll()
        }
        also()
    }
