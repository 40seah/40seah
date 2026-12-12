package app.fortyseah.data

import app.fortyseah.data.db.Settings
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.SettingsCodec
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Where a setting may go. */
enum class SettingScope(
    val key: String,
) {
    /** The custom and its rule values: backed up, and synced between spouses after the MVP. */
    SHARED("shared"),

    /** Notifications, discreet wording, Shabbos mode, app lock, role: never leave the phone. */
    DEVICE("device"),
    ;

    companion object {
        fun of(key: String): SettingScope =
            entries.firstOrNull { it.key == key } ?: throw IllegalArgumentException("Unknown scope: $key")
    }
}

/**
 * Settings, one row per setting. Shared settings are logged like entries; per-phone settings are not, so they
 * never reach a backup record or the other phone.
 */
class SettingsRepository internal constructor(
    private val store: LocalStore,
) {
    private val queries get() = store.db.settingsQueries

    /** The stored value of [key], or null when it was never set or was removed. */
    operator fun get(key: String): JsonElement? =
        queries
            .byKey(key)
            .executeAsOneOrNull()
            ?.takeIf { it.deleted == 0L }
            ?.let { recordJson.parseToJsonElement(it.value_) }

    /** Saves [value] for [key]. Writing the value already stored changes nothing and logs nothing. */
    fun put(
        key: String,
        value: JsonElement,
        scope: SettingScope = scopeOf(key),
    ) {
        store.write { version, _ ->
            val old = queries.byKey(key).executeAsOneOrNull()
            if (old != null && old.deleted == 0L && old.scope == scope.key &&
                recordJson.parseToJsonElement(old.value_) == value
            ) {
                return@write
            }
            save(SettingRecord(key, value, scope.key, version.hlc.encode(), version.deviceId))
        }
    }

    /** Removes [key], so its default applies again. The row stays, flagged, so the removal can sync. */
    fun remove(key: String) {
        store.write { version, _ ->
            val old = queries.byKey(key).executeAsOneOrNull() ?: return@write
            if (old.deleted != 0L) return@write
            save(
                SettingRecord(
                    key,
                    recordJson.parseToJsonElement(old.value_),
                    old.scope,
                    version.hlc.encode(),
                    version.deviceId,
                    deleted = true,
                ),
            )
        }
    }

    /** The halachic settings the engine uses: the stored preset and, for Custom, every stored rule value. */
    fun halachic(): HalachicSettings =
        SettingsCodec.decode(
            SettingsCodec.names.mapNotNull { key -> get(key)?.jsonPrimitive?.contentOrNull?.let { key to it } }.toMap(),
        )

    /** Saves [settings] as one row per rule, writing only the rows whose value changed. */
    fun saveHalachic(settings: HalachicSettings) {
        store.transaction {
            SettingsCodec.encode(settings).forEach { (key, value) ->
                put(key, JsonPrimitive(value), SettingScope.SHARED)
            }
        }
    }

    private fun save(record: SettingRecord) {
        upsert(record)
        if (record.scope == SettingScope.SHARED.key) {
            store.log(
                ChangeRecord(
                    ChangeRecord.SETTINGS,
                    record.key,
                    Hlc.parse(record.hlc),
                    record.deviceId,
                    recordJson.encodeToString(SettingRecord.serializer(), record),
                ),
            )
        }
    }

    internal fun upsert(r: SettingRecord) {
        queries.upsert(
            Settings(
                key = r.key,
                value_ = recordJson.encodeToString(JsonElement.serializer(), r.value),
                scope = r.scope,
                hlc = r.hlc,
                device_id = r.deviceId,
                deleted = if (r.deleted) 1L else 0L,
            ),
        )
    }

    internal fun currentVersion(key: String): Version? =
        queries.byKey(key).executeAsOneOrNull()?.let {
            Version(Hlc.parse(it.hlc), it.device_id)
        }

    /** Every shared row, removed ones too, in the sync format. Per-phone rows are left out. */
    internal fun sharedRecords(): List<SettingRecord> =
        queries
            .everything()
            .executeAsList()
            .filter { it.scope == SettingScope.SHARED.key }
            .map {
                SettingRecord(
                    it.key,
                    recordJson.parseToJsonElement(it.value_),
                    it.scope,
                    it.hlc,
                    it.device_id,
                    it.deleted != 0L,
                )
            }

    companion object {
        /** Halachic rule keys are shared; every other key stays on the phone unless saved with another scope. */
        fun scopeOf(key: String): SettingScope =
            if (key in
                SettingsCodec.names
            ) {
                SettingScope.SHARED
            } else {
                SettingScope.DEVICE
            }
    }
}
