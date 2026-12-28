package app.fortyseah.store

import app.fortyseah.places.Place
import app.fortyseah.store.db.Settings
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.validOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty
import kotlin.time.Instant

/** Where a setting may go. */
enum class SettingScope(
    val key: String,
) {
    /** Logged like an entry: backed up, and sent to a phone that shares the calendar. */
    @StoreParts
    SHARED("shared"),

    /** Never leaves the phone. */
    DEVICE("device"),
}

/**
 * One setting: the key of its row, and where it may go. A released key never changes its scope, or a row a phone
 * already has would win over what is sent: use a new key.
 */
interface Setting {
    val key: String
    val scope: SettingScope
}

/** A setting this phone keeps for itself. Each app, and each shared module that keeps any, lists its own in one place. */
interface PhoneSetting : Setting {
    override val scope: SettingScope get() = SettingScope.DEVICE
}

/** A setting as a property, which reads and writes the stored one each time. */
private class SettingProperty<T>(
    private val read: () -> T,
    private val write: (T) -> Unit,
) : ReadWriteProperty<Any?, T> {
    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>,
    ): T = read()

    override fun setValue(
        thisRef: Any?,
        property: KProperty<*>,
        value: T,
    ) = write(value)
}

/** Which shitos of [zman] the Zmanim page shows. */
private class LuachRow(
    zman: LuachZman,
) : PhoneSetting {
    override val key = ZmanimTable.key(zman)
}

/**
 * Settings, one row per setting. Shared settings are logged like entries; per-phone settings are not, so they
 * never reach a backup record or the other phone.
 */
open class StoredSettings(
    private val store: Store,
    /** The shitos on for each luach time until others are chosen: each app has its own, and one not named is off. */
    private val starting: () -> Map<LuachZman, List<Shita>>,
) {
    private val queries get() = store.db.settingsQueries

    /** The stored value of [setting], or null when it was never set or was removed. */
    operator fun get(setting: Setting): JsonElement? = row(setting)?.let { recordJson.parseToJsonElement(it.value_) }

    /** The row in force. One that came from outside for a setting of the phone is as if it were not there. */
    private fun row(setting: Setting): Settings? =
        queries.byKey(setting.key).executeAsOneOrNull()?.takeIf { !it.deleted && it.scope == setting.scope.key }

    /** Whether [key] is, or was, set on this phone as one of its own: nothing from outside may take its place. */
    @StoreParts
    fun isThisPhones(key: String): Boolean = queries.byKey(key).executeAsOneOrNull()?.scope == SettingScope.DEVICE.key

    /** The text stored for [setting], or null when there is none or it holds something else. */
    fun text(setting: Setting): String? = get(setting).textOrNull()

    /** The one of [choices] whose [key] is stored for [setting], as a property; [atFirst] until one is. */
    fun <T> choice(
        setting: Setting,
        choices: Iterable<T>,
        atFirst: T,
        key: (T) -> String,
    ): ReadWriteProperty<Any?, T> =
        SettingProperty({ text(setting).let { stored -> choices.firstOrNull { key(it) == stored } } ?: atFirst }) {
            put(setting, JsonPrimitive(key(it)))
        }

    /** The switch [setting] as a property; [atFirst] until it is turned. */
    fun switch(
        setting: Setting,
        atFirst: Boolean,
    ): ReadWriteProperty<Any?, Boolean> =
        SettingProperty({ isOn(setting, atFirst) }) { put(setting, JsonPrimitive(it)) }

    /** Whether the switch [setting] is on; [atFirst] until it is turned. */
    fun isOn(
        setting: Setting,
        atFirst: Boolean = false,
    ): Boolean = (get(setting) as? JsonPrimitive)?.booleanOrNull ?: atFirst

    /** The keys stored for [setting], in their order; null when there are none stored or it holds something else. */
    fun keys(setting: Setting): List<String>? = (get(setting) as? JsonArray)?.mapNotNull { it.textOrNull() }

    fun putKeys(
        setting: Setting,
        keys: Iterable<String>,
    ) = put(setting, keysOf(keys))

    private fun keysOf(keys: Iterable<String>) = JsonArray(keys.map(::JsonPrimitive))

    /** What to call once a one-time hint has been shown, which turns [shown] on; null when it was already. */
    fun hint(shown: Setting): (() -> Unit)? = if (isOn(shown)) null else ({ put(shown, JsonPrimitive(true)) })

    /** The moment [putTime] stored for [setting], or null when there is none or it holds something else. */
    fun time(setting: Setting): Instant? = get(setting)?.readAs(Instant::fromEpochMilliseconds)

    /** Saves the moment [at] for [setting], to the millisecond. */
    fun putTime(
        setting: Setting,
        at: Instant,
    ) = put(setting, JsonPrimitive(at.toEpochMilliseconds()))

    /** Every setting kept, by key, for a problem report: this phone's own, and with [shared] the shared ones too. */
    fun all(shared: Boolean = true): Map<String, JsonElement> =
        // By the scope a row came with: a newer version may share a key that this one does not know.
        values { shared || it.scope == SettingScope.DEVICE.key }

    /** Every setting kept whose key starts with [prefix], by the rest of its key. */
    protected fun under(prefix: String): Map<String, JsonElement> =
        values { it.key.startsWith(prefix) }.mapKeys { it.key.removePrefix(prefix) }

    /** The rows in force that are [wanted], and only those read, by key. */
    private fun values(wanted: (Settings) -> Boolean): Map<String, JsonElement> =
        queries
            .active()
            .executeAsList()
            .filter(wanted)
            .associate { it.key to recordJson.parseToJsonElement(it.value_) }

    /**
     * Saves [value] for [setting]. Writing the value already stored changes nothing and logs nothing, unless it is
     * there only as [putStart] gave it: then it becomes a change of now.
     */
    fun put(
        setting: Setting,
        value: JsonElement,
    ) {
        store.write(shared = setting.scope == SettingScope.SHARED) { version, _ ->
            if (get(setting) == value && !isAtStart(setting)) return@write
            save(setting, value, version)
        }
    }

    /** Saves [value] for the shared [setting] if it never had one, older than any change, so any other replaces it. */
    protected fun putStart(
        setting: Setting,
        value: JsonElement,
    ) {
        store.write(shared = true) { version, _ ->
            if (currentVersion(setting.key) != null) return@write
            save(setting, value, version.copy(hlc = Hlc.ZERO))
        }
    }

    /** Whether [setting] still has the value [putStart] gave it. */
    protected fun isAtStart(setting: Setting): Boolean = currentVersion(setting.key)?.hlc == Hlc.ZERO

    private fun save(
        setting: Setting,
        value: JsonElement,
        version: Version,
    ) = save(SettingRecord(setting.key, value, setting.scope.key, version.hlc.encode(), version.deviceId))

    /** Saves every one of [values] in one transaction, as one tap may change several. */
    fun putAll(values: Iterable<Pair<Setting, JsonElement>>) {
        store.transaction { values.forEach { (setting, value) -> put(setting, value) } }
    }

    /**
     * Removes [setting], so its default applies again. The row stays, flagged, so the removal can sync; one of this phone
     * alone stays empty, as its value may be about a calendar no longer here.
     */
    fun remove(setting: Setting) {
        store.write(shared = setting.scope == SettingScope.SHARED) { version, _ ->
            val old = row(setting) ?: return@write
            val record = old.toRecord().copy(hlc = version.hlc.encode(), deviceId = version.deviceId, deleted = true)
            save(if (setting.scope == SettingScope.DEVICE) record.copy(value = JsonNull) else record)
        }
    }

    /** Saves [value] for [setting], or removes the row when it is null, so the starting value applies. */
    protected fun putOrRemove(
        setting: Setting,
        value: JsonElement?,
    ) = if (value == null) remove(setting) else put(setting, value)

    /**
     * Saves each of [rows] under the setting its key names, or removes the row where it has none, in one transaction: a
     * whole table, such as the zmanim's.
     */
    fun saveRows(
        rows: Map<String, String?>,
        setting: (String) -> Setting,
    ) = store.transaction {
        rows.forEach { (key, value) -> putOrRemove(setting(key), value?.let(::JsonPrimitive)) }
    }

    /** The shitos on for each luach time on the Zmanim page; a row that is not a list is the starting list. */
    fun shitos(): Map<LuachZman, List<Shita>> =
        LuachZman.entries.associateWith { zman ->
            keys(LuachRow(zman))?.let { ZmanimTable.shitos(zman, it) } ?: starting(zman)
        }

    private fun starting(zman: LuachZman): List<Shita> = starting()[zman].orEmpty()

    fun saveShitos(
        zman: LuachZman,
        shitos: List<Shita>,
    ) = putOrRemove(
        LuachRow(zman),
        shitos.takeIf { it != starting(zman) }?.let { on -> keysOf(on.map { it.key }) },
    )

    fun resetShitos() {
        store.transaction { LuachZman.entries.forEach { remove(LuachRow(it)) } }
    }

    /** The place stored for [setting]; null when there is none or it is not a place this version can read. */
    fun place(setting: Setting): Place? = get(setting)?.readAs(StoredPlace::toPlace)

    /** The places kept for [setting], in order, without any that this version cannot read. */
    fun places(setting: Setting): List<Place> =
        (get(setting) as? JsonArray).orEmpty().mapNotNull { it.readAs(StoredPlace::toPlace) }

    fun putPlaces(
        setting: Setting,
        places: List<Place>,
    ) = put(setting, recordJson.encodeToJsonElement(places.map(::StoredPlace)))

    /** Keeps [place] for [setting], removing [replacing] in the same transaction. */
    fun putPlace(
        setting: Setting,
        place: Place,
        replacing: Setting? = null,
    ) {
        store.transaction {
            put(setting, recordJson.encodeToJsonElement(StoredPlace(place)))
            replacing?.let(::remove)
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

    @StoreParts
    fun upsert(r: SettingRecord) {
        queries.upsert(
            Settings(
                key = r.key,
                value_ = recordJson.encodeToString(JsonElement.serializer(), r.value),
                scope = r.scope,
                hlc = r.hlc,
                device_id = r.deviceId,
                deleted = r.deleted,
            ),
        )
    }

    @StoreParts
    fun currentVersion(key: String): Version? =
        queries.byKey(key).executeAsOneOrNull()?.let { Version.parse(it.hlc, it.device_id) }

    /** Every shared row, removed ones too, in the sync format. Per-phone rows are left out. */
    @StoreParts
    fun sharedRecords(): List<SettingRecord> =
        queries
            .everything()
            .executeAsList()
            .filter { it.scope == SettingScope.SHARED.key }
            .map { it.toRecord() }
}

private fun Settings.toRecord() =
    SettingRecord(key, recordJson.parseToJsonElement(value_), scope, hlc, device_id, deleted)

@Serializable
private class StoredPlace(
    val lat: Double,
    val lng: Double,
    val tz: String,
    val label: String? = null,
) {
    constructor(place: Place) : this(place.latitude, place.longitude, place.tzId, place.label)

    fun toPlace() = Place(lat, lng, tz, label)
}

/** This value read as a [T] and built into an [R]; null when it is not one this version can read. */
@StoreParts
inline fun <reified T, R> JsonElement.readAs(build: (T) -> R?): R? =
    validOrNull { build(recordJson.decodeFromJsonElement<T>(this)) }

/** The text this stored value holds, or null when it has none or holds something else. */
private fun JsonElement?.textOrNull(): String? = (this as? JsonPrimitive)?.contentOrNull
