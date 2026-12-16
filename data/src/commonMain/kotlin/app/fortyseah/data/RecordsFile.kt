package app.fortyseah.data

import app.fortyseah.engine.place.Place
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Never holds a per-phone setting. Names its sync format, so an older app refuses a newer file. */
object RecordsFile {
    fun write(store: LocalStore): String = write(store.changeLog.all(), LocalStore.SYNC_FORMAT_VERSION)

    /** [store]'s records with each entry's place passed through [move], such as to its nearest city for a report. */
    fun write(
        store: LocalStore,
        move: (Place) -> Place,
    ): String = write(store.changeLog.all().map { it.movedBy(move) }, LocalStore.SYNC_FORMAT_VERSION)

    private fun ChangeRecord.movedBy(move: (Place) -> Place): ChangeRecord {
        if (table != ChangeRecord.ENTRIES) return this
        val entry = recordJson.decodeFromString(EntryRecord.serializer(), contents)
        val moved = move(Place(entry.lat, entry.lng, entry.tzId, entry.placeLabel))
        val row = entry.copy(lat = moved.latitude, lng = moved.longitude, placeLabel = moved.label)
        return copy(contents = recordJson.encodeToString(EntryRecord.serializer(), row))
    }

    fun write(
        records: List<ChangeRecord>,
        syncFormatVersion: Int,
    ): String =
        recordJson.encodeToString(
            Document.serializer(),
            Document(
                syncFormatVersion,
                records.map { Line(it.table, it.rowId, it.hlc.encode(), it.deviceId, it.contents) },
            ),
        )

    /** Reads a document; throws [IllegalArgumentException] for one that is not a records file. */
    fun read(text: String): Pair<Int, List<ChangeRecord>> {
        val doc =
            try {
                recordJson.decodeFromString(Document.serializer(), text)
            } catch (e: kotlinx.serialization.SerializationException) {
                throw IllegalArgumentException("Not a records file", e)
            }
        return doc.syncFormatVersion to
            doc.records.map { ChangeRecord(it.table, it.rowId, Hlc.parse(it.hlc), it.deviceId, it.contents) }
    }

    /** Replays a document into [store]: newer rows win, so restoring twice or onto a used phone is safe. */
    fun apply(
        store: LocalStore,
        text: String,
    ) {
        val (format, records) = read(text)
        store.changeLog.apply(records, format)
    }

    @Serializable
    private class Document(
        @SerialName("sync_format_version") val syncFormatVersion: Int,
        val records: List<Line>,
    )

    @Serializable
    private class Line(
        val table: String,
        @SerialName("row_id") val rowId: String,
        val hlc: String,
        @SerialName("device_id") val deviceId: String,
        val contents: String,
    )
}
