package app.fortyseah.data

import app.fortyseah.data.sync.replaceCalendar
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.store.ChangeRecord
import app.fortyseah.store.Hlc
import app.fortyseah.store.SettingRecord
import app.fortyseah.store.Store
import app.fortyseah.store.recordJson
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.jsonPrimitive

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
     * Restores a document into [store], and gives the preset it was counted by, if known. A phone with no entry takes it
     * whole, in place of what was set there; on any other the newer rows win, so twice is safe (ADR 0143).
     */
    fun apply(
        store: LocalStore,
        text: String,
    ): PresetId? {
        store.checkCanEdit()
        val (format, records) = read(text)
        val (presets, others) = records.partition { it.rowId == SettingsCodec.PRESET }
        return store.transaction {
            val (herPresets, herOthers) = store.changeLog.all().partition { it.rowId == SettingsCodec.PRESET }
            if (herOthers.none { it.table == ChangeRecord.ENTRIES }) {
                store.replaceCalendar(records, format) {}
            } else {
                // A calendar with no preset stored is counted as it always was, the one here and the one that comes.
                val stays = herPresets.isEmpty()
                if (presets.isEmpty() && store.settings.isStartingPreset()) {
                    store.replaceCalendar(herOthers, Store.SYNC_FORMAT_VERSION) {}
                }
                store.replay(others + presets.filterNot { stays && it.hlc == Hlc.ZERO }, format)
            }
            val latest = presets.maxByOrNull { it.version } ?: return@transaction PresetId.UNSTORED
            val row = recordJson.decodeFromString<SettingRecord>(latest.contents)
            if (row.deleted) PresetId.UNSTORED else PresetId.ofOrNull(row.value.jsonPrimitive.content)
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
