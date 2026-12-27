package app.fortyseah.data

import app.fortyseah.store.ChangeRecord
import app.fortyseah.store.Hlc
import app.fortyseah.store.SettingRecord
import app.fortyseah.store.SettingScope
import app.fortyseah.store.Store
import app.fortyseah.store.recordJson
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * A row is written only if newer (higher hlc, ties by device id), so any order gives the same result. A different
 * [syncFormatVersion], or a row this version cannot read, is refused with [NewerDataException] and nothing changes.
 */
internal fun LocalStore.replay(
    records: List<ChangeRecord>,
    syncFormatVersion: Int = Store.SYNC_FORMAT_VERSION,
) {
    if (syncFormatVersion != Store.SYNC_FORMAT_VERSION) {
        throw SyncFormatMismatchException(syncFormatVersion, Store.SYNC_FORMAT_VERSION)
    }
    transaction {
        for (record in records) {
            readable { require(record.hlc.wallMillis in TIMES) }
            clock.observe(minOf(record.hlc, LATEST_CLOCK))
            changeLog.append(record)
            when (record.table) {
                ChangeRecord.ENTRIES -> {
                    val row = recordJson.decodeFromString(EntryRecord.serializer(), record.contents)
                    record.checkRow(row.id, row.hlc, row.deviceId)
                    readable {
                        StoredEntry.fromRecord(row)
                        require(row.run { listOf(effectiveEpoch, createdEpoch, updatedEpoch) }.all { it in TIMES })
                    }
                    val current = entries.currentVersion(row.id)
                    if (current == null || record.version > current) entries.upsert(row)
                }

                ChangeRecord.SETTINGS -> {
                    val row = recordJson.decodeFromString(SettingRecord.serializer(), record.contents)
                    record.checkRow(row.key, row.hlc, row.deviceId)
                    check(row.scope == SettingScope.SHARED.key) { "Per-phone settings are never replayed" }
                    val current = settings.currentVersion(row.key)
                    // Left out, not refused: her own backup may hold such a row, from a false file taken before.
                    if (!settings.isThisPhones(row.key) && (current == null || record.version > current)) {
                        settings.upsert(row)
                    }
                }

                else -> {
                    throw IllegalArgumentException("Unknown table: ${record.table}")
                }
            }
        }
        readable { settings.halachic() }
        saveClock()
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

/**
 * The times that records from elsewhere may give, in epoch milliseconds. The date picker begins at 1900, and between
 * these the engine stays quick; a false record's could hang it.
 */
internal val TIMES: LongRange = millis("1899-01-01T00:00:00Z")..millis("2200-01-01T00:00:00Z")

private fun millis(time: String): Long = Instant.parse(time).toEpochMilliseconds()

/**
 * As far as a record moves this phone's clock: a day before the end of [TIMES]. A false record with a later one could
 * otherwise push the phone's own changes past that end, and its own backup would be refused.
 */
private val LATEST_CLOCK = Hlc(TIMES.last - 1.days.inWholeMilliseconds, Hlc.MAX_COUNTER)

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
