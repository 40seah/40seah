package app.fortyseah.data

import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.store.ChangeRecord
import app.fortyseah.store.Hlc
import app.fortyseah.store.Store
import app.fortyseah.store.recordJson
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Never holds a per-phone setting. Names its sync format, so an older app refuses a newer file. */
object RecordsFile {
    fun write(store: LocalStore): String = write(store.changeLog.all(), Store.SYNC_FORMAT_VERSION)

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

    /**
     * Replays a document into [store]: newer rows win, so restoring twice or onto a used phone is safe. A calendar with
     * no preset stored is counted as it always was, the one that comes and the one already here (ADR 0143).
     */
    fun apply(
        store: LocalStore,
        text: String,
    ) {
        store.checkCanEdit()
        val (format, records) = read(text)
        store.transaction {
            val stays = store.settings.isUnstoredPreset() && store.entries.active().isNotEmpty()
            val kept = records.filterNot { stays && it.rowId == SettingsCodec.PRESET && it.hlc == Hlc.ZERO }
            store.replay(kept, format)
            if (records.none { it.rowId == SettingsCodec.PRESET }) store.settings.cameWithoutPreset()
        }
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
