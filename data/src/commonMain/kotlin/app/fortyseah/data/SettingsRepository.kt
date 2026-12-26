package app.fortyseah.data

import app.fortyseah.data.db.Settings
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.KavuaDecision
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.time.CalendarTime
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.Shita
import app.fortyseah.engine.time.ZmanimTable
import app.fortyseah.engine.time.validOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement

/** Where a setting may go. */
enum class SettingScope(
    val key: String,
) {
    /** The custom and its rule values: backed up, and sent to a phone she shares with. */
    SHARED("shared"),

    /** Notifications, Shabbos mode, app lock, location, role: never leave the phone. */
    DEVICE("device"),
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
    operator fun get(key: String): JsonElement? = row(key)?.let { recordJson.parseToJsonElement(it.value_) }

    /** The row in force for [key]. One that came from outside for a setting of the phone is as if it were not there. */
    private fun row(key: String): Settings? =
        queries.byKey(key).executeAsOneOrNull()?.takeIf { !it.deleted && it.scope == scopeOf(key).key }

    /** Whether [key] is, or was, set on this phone as one of its own: nothing from outside may take its place. */
    internal fun isThisPhones(key: String): Boolean =
        queries.byKey(key).executeAsOneOrNull()?.scope == SettingScope.DEVICE.key

    /** The text stored for [key], or null when there is none or it holds something else. */
    fun text(key: String): String? = get(key).textOrNull()

    /** Every setting kept, by key, for a problem report: this phone's own, and with [shared] the calendar's too. */
    fun all(shared: Boolean = true): Map<String, JsonElement> =
        queries
            .active()
            .executeAsList()
            // By the scope a row came with: a newer version may share a key that this one does not know.
            .filter { shared || it.scope == SettingScope.DEVICE.key }
            .associate { it.key to recordJson.parseToJsonElement(it.value_) }

    /** Saves [value] for [key]. Writing the value already stored changes nothing and logs nothing. */
    fun put(
        key: String,
        value: JsonElement,
    ) {
        val scope = scopeOf(key)
        store.write(shared = scope == SettingScope.SHARED) { version, _ ->
            if (get(key) == value) return@write
            save(SettingRecord(key, value, scope.key, version.hlc.encode(), version.deviceId))
        }
    }

    /** Removes [key], so its default applies again. The row stays, flagged, so the removal can sync. */
    fun remove(key: String) {
        store.write(shared = scopeOf(key) == SettingScope.SHARED) { version, _ ->
            val old = row(key) ?: return@write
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

    /** Saves [value] for [key], or removes the row when it is null, so the starting value applies. */
    private fun putOrRemove(
        key: String,
        value: JsonElement?,
    ) = if (value == null) remove(key) else put(key, value)

    /** Her minhag alone: a named preset as it is, or Custom with the rules she edited and the zmanim table's times. */
    fun minhagRules(): HalachicSettings {
        val settings = SettingsCodec.decode(storedRules())
        return if (settings.isEditable) settings.copy(time = ZmanimTable.timeRules(settings.time, ::text)) else settings
    }

    /** The halachic settings the engine uses: her minhag, with her kavua decisions, bedikos and rav's answers. */
    fun halachic(): HalachicSettings =
        SettingsCodec.withRavAnswers(
            minhagRules().copy(kavuaDecisions = kavuaDecisions(), bedikos = bedikahPlan()),
            ravAnswers(),
        )

    /**
     * The bedikos of the seven days she keeps (ADR 0088), a shared row. With none stored, every one, as before it,
     * unless this phone [startsWithNone]; with one this version cannot read, every one, the cautious reading.
     */
    fun bedikahPlan(): BedikahPlan {
        val stored = get(BEDIKOS_KEY) ?: return if (get(START_NONE_KEY) == null) BedikahPlan.EVERY else BedikahPlan.NONE
        return stored.readAs<Map<Int, List<Int>>, BedikahPlan> { days ->
            BedikahPlan.of(days.mapValues { (_, numbers) -> numbers.mapNotNull(BedikahTime::of).toSet() })
        } ?: BedikahPlan.EVERY
    }

    fun saveBedikahPlan(plan: BedikahPlan) =
        put(
            BEDIKOS_KEY,
            recordJson.encodeToJsonElement(
                plan.times.mapValues { (_, t) ->
                    t.sorted().map { it.number }
                },
            ),
        )

    /**
     * Marks this phone, and only it, as keeping no bedikah until she ticks one: a new phone. With [on] false, as after
     * a backup is restored, no plan stored means every one again.
     */
    fun startsWithNone(on: Boolean) = if (on) put(START_NONE_KEY, JsonPrimitive(true)) else remove(START_NONE_KEY)

    /** Her rav's answers, one shared row each (ADR 0087), so they back up, sync and stay whatever the preset. */
    fun ravAnswers(): Map<RavQuestion, String> =
        RavQuestion.entries.mapNotNull { q -> text(ravKey(q))?.let { q to it } }.toMap()

    /**
     * Saves her rav's [answer] to [question], and clears a Custom value of its rule, so taking the answer back leaves the
     * preset; null clears the answer, so the preset's way is kept again.
     */
    fun answerRav(
        question: RavQuestion,
        answer: String?,
    ) {
        store.transaction {
            putOrRemove(ravKey(question), answer?.let(::JsonPrimitive))
            SettingsCodec.ruleFor(question)?.let { remove(it.key) }
        }
    }

    private fun ravKey(question: RavQuestion): String = RAV_PREFIX + SettingsCodec.optionKey(question)

    /** The stored rule values by key, Custom's included while another preset is chosen. */
    fun storedRules(): Map<String, String> =
        SettingsCodec.names.mapNotNull { key -> text(key)?.let { key to it } }.toMap()

    /**
     * Saves [settings] in one transaction: their rule rows ([SettingsCodec.rows]) and their times in the zmanim table,
     * writing only the rows whose value changed.
     */
    fun saveHalachic(settings: HalachicSettings) {
        // Her rav's answers as stored and as read, whatever [settings] carry, so no rule he set is written as Custom's.
        val rows = SettingsCodec.rows(settings.copy(ravAnswers = SettingsCodec.fitting(ravAnswers())))
        store.transaction {
            (rows + ZmanimTable.rows(settings.time)).forEach { (key, value) ->
                putOrRemove(key, value?.let(::JsonPrimitive))
            }
        }
    }

    /** The shitos on for each luach time on the Zmanim page; a row that is not a list is the starting list. */
    fun shitos(): Map<LuachZman, List<Shita>> =
        LuachZman.entries.associateWith { zman ->
            val keys = (get(ZmanimTable.key(zman)) as? JsonArray)?.mapNotNull { it.textOrNull() }
            ZmanimTable.shitos(zman, keys)
        }

    fun saveShitos(
        zman: LuachZman,
        shitos: List<Shita>,
    ) = putOrRemove(ZmanimTable.key(zman), ZmanimTable.row(zman, shitos)?.let { JsonArray(it.map(::JsonPrimitive)) })

    fun resetShitos() {
        store.transaction { LuachZman.entries.forEach { remove(ZmanimTable.key(it)) } }
    }

    /** The user's answers to suggested kavua patterns, one shared row each, so they back up and sync. */
    fun kavuaDecisions(): List<KavuaDecision> =
        queries
            .everything()
            .executeAsList()
            .filter { !it.deleted && it.key.startsWith(KAVUA_PREFIX) }
            .mapNotNull { row ->
                recordJson.parseToJsonElement(row.value_).readAs<StoredKavuaDecision, KavuaDecision> { stored ->
                    KavuaChoice.entries.firstOrNull { it.name.lowercase() == stored.choice }?.let {
                        KavuaDecision(row.key.removePrefix(KAVUA_PREFIX), it, stored.cancelsOnahBeinonis)
                    }
                }
            }

    /** Saves the user's answer to a pattern; null clears it, so the pattern is offered again. */
    fun decideKavua(
        key: String,
        decision: KavuaDecision?,
    ) {
        if (decision == null) return remove(KAVUA_PREFIX + key)
        val stored = StoredKavuaDecision(decision.choice.name.lowercase(), decision.cancelsOnahBeinonis)
        put(KAVUA_PREFIX + key, recordJson.encodeToJsonElement(stored))
    }

    /** The place stored under [key]; null when there is none or it is not a place this version can read. */
    fun place(key: String): Place? = get(key)?.readAs<StoredPlace, Place> { Place(it.lat, it.lng, it.tz, it.label) }

    /** Keeps [place] under [key], removing [replacing] in the same transaction. */
    fun putPlace(
        key: String,
        place: Place,
        replacing: String? = null,
    ) {
        val stored = StoredPlace(place.latitude, place.longitude, place.tzId, place.label)
        store.transaction {
            put(key, recordJson.encodeToJsonElement(stored))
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

    internal fun upsert(r: SettingRecord) {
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
                    it.deleted,
                )
            }

    companion object {
        /** Each kavua decision is stored under this prefix and the pattern's key. */
        const val KAVUA_PREFIX = "kavua."

        /** Each answer of her rav is stored under this prefix and the question's key. */
        const val RAV_PREFIX = "rav."

        /** The bedikos she keeps: each day's number to its times' numbers. */
        const val BEDIKOS_KEY = "bedikos"

        /** This phone keeps no bedikah while no plan is stored ([startsWithNone]); never leaves the phone. */
        private const val START_NONE_KEY = "bedikos-start-none"

        /**
         * Halachic rule keys, the calendar's times, kavua decisions and rav answers are shared; the rest stay here. A
         * released key never changes its scope, or a row a phone already has would win over what is sent: use a new key.
         */
        fun scopeOf(key: String): SettingScope {
            val shared =
                key in SettingsCodec.names || CalendarTime.of(key) != null || key.startsWith(KAVUA_PREFIX) ||
                    key.startsWith(RAV_PREFIX) || key == BEDIKOS_KEY
            return if (shared) SettingScope.SHARED else SettingScope.DEVICE
        }
    }
}

/** A kavua decision as its row's value. Null is left out, so the starting value still applies. */
@Serializable
private class StoredKavuaDecision(
    val choice: String,
    @SerialName("cancels-onah-beinonis") val cancelsOnahBeinonis: Boolean? = null,
)

@Serializable
private class StoredPlace(
    val lat: Double,
    val lng: Double,
    val tz: String,
    val label: String? = null,
)

/** This value read as a [T] and built into an [R]; null when it is not one this version can read. */
private inline fun <reified T, R> JsonElement.readAs(build: (T) -> R?): R? =
    validOrNull { build(recordJson.decodeFromJsonElement<T>(this)) }

/** The text this stored value holds, or null when it has none or holds something else. */
private fun JsonElement?.textOrNull(): String? = (this as? JsonPrimitive)?.contentOrNull
