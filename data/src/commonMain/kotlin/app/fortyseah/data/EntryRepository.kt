package app.fortyseah.data

import app.fortyseah.data.db.Entries
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.concurrent.Volatile
import kotlin.time.Instant

/**
 * The user's entries. Every write saves the row and appends its change record in one transaction, so the
 * change log always matches the table. Rows are never removed: [delete] sets a flag that [restore] clears.
 */
class EntryRepository internal constructor(
    private val store: LocalStore,
) {
    private val queries get() = store.db.entriesQueries

    /**
     * Saves a new entry and returns it. A shailah starts pending unless its answer is already known, and may say
     * what it is about ([kind]); both are ignored for other types.
     */
    fun add(
        type: EntryType,
        at: Instant,
        place: Place,
        note: String? = null,
        authorRole: AuthorRole = AuthorRole.WIFE,
        id: String = store.newId(),
        kind: ShailahKind? = null,
        outcome: ShailahOutcome = ShailahOutcome.PENDING,
        slot: BedikahSlot? = null,
    ): StoredEntry =
        store.write { version, now ->
            require(queries.byId(id).executeAsOneOrNull() == null) { "An entry with id $id already exists" }
            val entry =
                StoredEntry(
                    id = id,
                    type = type,
                    at = at,
                    place = place,
                    createdAt = now,
                    updatedAt = now,
                    version = version,
                    authorRole = authorRole,
                    payload =
                        JsonObject(emptyMap())
                            .let { StoredEntry.payloadWith(it, StoredEntry.NOTE, typed(note)) }
                            .let { StoredEntry.payloadWith(it, StoredEntry.SLOT, slot?.key) }
                            .let { if (type == EntryType.SHAILAH) withShailah(it, kind, outcome) else it },
                )
            save(entry)
        }

    /** Changes the time, place, type, note or bedikah slot of an entry; the row is overwritten in place. */
    fun edit(
        id: String,
        type: EntryType? = null,
        at: Instant? = null,
        place: Place? = null,
        note: String? = null,
        clearNote: Boolean = false,
        kind: ShailahKind? = null,
        slot: BedikahSlot? = null,
    ): StoredEntry =
        change(id) { old ->
            val slotted = slot?.let { StoredEntry.payloadWith(old.payload, StoredEntry.SLOT, it.key) } ?: old.payload
            val payload =
                when {
                    clearNote -> StoredEntry.payloadWith(slotted, StoredEntry.NOTE, null)
                    note != null -> StoredEntry.payloadWith(slotted, StoredEntry.NOTE, typed(note))
                    else -> slotted
                }.let {
                    val staysShailah = (type ?: old.type) == EntryType.SHAILAH
                    when {
                        !staysShailah -> {
                            StoredEntry.SHAILAH_KEYS.fold(
                                it,
                            ) { p, key -> StoredEntry.payloadWith(p, key, null) }
                        }

                        kind != null -> {
                            StoredEntry.payloadWith(it, StoredEntry.KIND, kind.key)
                        }

                        else -> {
                            it
                        }
                    }
                }
            old.copy(type = type ?: old.type, at = at ?: old.at, place = place ?: old.place, payload = payload)
        }

    /**
     * Saves the rav's answer on a shailah; [ShailahOutcome.PENDING] clears it. The answer can be changed or
     * undone later the same way.
     */
    fun answerShailah(
        id: String,
        outcome: ShailahOutcome,
        note: String? = null,
    ): StoredEntry =
        change(id) { old ->
            require(old.type == EntryType.SHAILAH) { "Entry $id is not a shailah" }
            val withOutcome = withShailah(old.payload, null, outcome)
            old.copy(payload = StoredEntry.payloadWith(withOutcome, StoredEntry.ANSWER_NOTE, typed(note)))
        }

    /** Text the user typed, trimmed; blank is none, so it is removed rather than stored. */
    private fun typed(text: String?): String? = text?.trim()?.ifEmpty { null }

    /** A shailah's [kind] (kept as it was when null) and [outcome]; pending is stored as no answer. */
    private fun withShailah(
        payload: JsonObject,
        kind: ShailahKind?,
        outcome: ShailahOutcome,
    ): JsonObject {
        val withKind = kind?.let { StoredEntry.payloadWith(payload, StoredEntry.KIND, it.key) } ?: payload
        return StoredEntry.payloadWith(
            withKind,
            StoredEntry.OUTCOME,
            outcome.takeUnless { it == ShailahOutcome.PENDING }?.key,
        )
    }

    /**
     * Whether a sighting counts for vestos and for finding a veses kavua, as a rav may rule (for example, a
     * sighting from a medical cause). Both count unless set otherwise; only "does not count" is stored.
     */
    fun setCounts(
        id: String,
        forVestos: Boolean,
        forKavua: Boolean,
    ): StoredEntry =
        change(id) { old ->
            val vestos =
                StoredEntry.payloadWith(
                    old.payload,
                    StoredEntry.IGNORE_VESTOS,
                    "true".takeUnless { forVestos },
                )
            old.copy(
                payload = StoredEntry.payloadWith(vestos, StoredEntry.IGNORE_KAVUA, "true".takeUnless { forKavua }),
            )
        }

    /** Moves an entry to Recently deleted. */
    fun delete(id: String): StoredEntry = change(id) { it.copy(deleted = true) }

    /** Brings an entry back from Recently deleted. */
    fun restore(id: String): StoredEntry = change(id) { it.copy(deleted = false) }

    fun get(id: String): StoredEntry? = queries.byId(id).executeAsOneOrNull()?.toStored()

    /** Entries not deleted, oldest first. Read once and kept until the next transaction. */
    fun active(): List<StoredEntry> = snapshot().active

    /** Deleted entries, most recently deleted first. Deleted rows are never purged. */
    fun recentlyDeleted(): List<StoredEntry> = queries.recentlyDeleted().executeAsList().map { it.toStored() }

    /** What the engine needs: every entry not deleted. Kept with [active]. */
    fun forEngine(): List<Entry> = snapshot().forEngine

    /**
     * The active entries as of the store's [LocalStore.dataVersion]. Every screen reads them, often more than once,
     * and decoding a few years of rows costs milliseconds each time. The version is read before the rows, so a
     * write from another thread meanwhile only makes the next read fetch them again.
     */
    private class Snapshot(
        val version: Long,
        val active: List<StoredEntry>,
    ) {
        val forEngine: List<Entry> by lazy { active.map { it.toEngineEntry() } }
    }

    @Volatile
    private var snapshot: Snapshot? = null

    private fun snapshot(): Snapshot {
        val version = store.dataVersion
        snapshot?.takeIf { it.version == version }?.let { return it }
        return Snapshot(version, queries.active().executeAsList().map { it.toStored() }).also { snapshot = it }
    }

    private fun change(
        id: String,
        transform: (StoredEntry) -> StoredEntry,
    ): StoredEntry =
        store.write { version, now ->
            val old = requireNotNull(get(id)) { "No entry with id $id" }
            val new = transform(old)
            if (new == old) return@write old
            save(new.copy(id = old.id, createdAt = old.createdAt, updatedAt = now, version = version))
        }

    private fun save(entry: StoredEntry): StoredEntry {
        val record = entry.toRecord()
        upsert(record)
        store.log(
            ChangeRecord(
                ChangeRecord.ENTRIES,
                record.id,
                entry.version.hlc,
                entry.version.deviceId,
                recordJson.encodeToString(record),
            ),
        )
        return entry
    }

    internal fun upsert(r: EntryRecord) {
        queries.upsert(
            Entries(
                id = r.id,
                type = r.type,
                effective_epoch = r.effectiveEpoch,
                lat = r.lat,
                lng = r.lng,
                elevation_m = r.elevationM,
                place_label = r.placeLabel,
                tz_id = r.tzId,
                created_epoch = r.createdEpoch,
                updated_epoch = r.updatedEpoch,
                hlc = r.hlc,
                device_id = r.deviceId,
                author_role = r.authorRole,
                payload = Json.encodeToString(JsonObject.serializer(), r.payload),
                deleted = r.deleted,
            ),
        )
    }

    internal fun currentVersion(id: String): Version? =
        queries.byId(id).executeAsOneOrNull()?.let {
            Version(Hlc.parse(it.hlc), it.device_id)
        }

    /** Every row, deleted ones too, in the sync format. */
    internal fun allRecords(): List<EntryRecord> = queries.everything().executeAsList().map { it.toRecord() }
}

internal fun Entries.toRecord(): EntryRecord =
    EntryRecord(
        id = id,
        type = type,
        effectiveEpoch = effective_epoch,
        lat = lat,
        lng = lng,
        elevationM = elevation_m,
        placeLabel = place_label,
        tzId = tz_id,
        createdEpoch = created_epoch,
        updatedEpoch = updated_epoch,
        hlc = hlc,
        deviceId = device_id,
        authorRole = author_role,
        payload = recordJson.decodeFromString(JsonObject.serializer(), payload),
        deleted = deleted,
    )

private fun Entries.toStored(): StoredEntry = StoredEntry.fromRecord(toRecord())
