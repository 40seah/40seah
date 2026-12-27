package app.fortyseah.data

import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.ShailahOutcome.PENDING
import app.fortyseah.places.Place
import app.fortyseah.store.ChangeRecord
import app.fortyseah.store.Version
import app.fortyseah.store.db.Entries
import app.fortyseah.store.recordJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * The user's entries. Every write saves the row and appends its change record in one transaction, so the
 * change log always matches the table. [delete] only sets a flag that [restore] clears.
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
        id: String = Uuid.random().toString(),
        kind: ShailahKind? = null,
        outcome: ShailahOutcome = PENDING,
        slot: BedikahSlot? = null,
    ): StoredEntry =
        store.write(shared = true) { version, now ->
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
                    authorRole = AuthorRole.WIFE,
                    payload = JsonObject(emptyMap()).with(type, note, kind, slot, outcome),
                )
            save(entry)
        }

    /**
     * Changes an entry, all in one record; what is null stays as it was, and a blank [note] clears it. [outcome] is the
     * rav's answer, [PENDING] to take it back; only a shailah keeps it or a [kind], and any other type ignores them.
     */
    fun edit(
        id: String,
        type: EntryType? = null,
        at: Instant? = null,
        place: Place? = null,
        note: String? = null,
        kind: ShailahKind? = null,
        slot: BedikahSlot? = null,
        outcome: ShailahOutcome? = null,
        countsForVestos: Boolean? = null,
        countsForKavua: Boolean? = null,
    ): StoredEntry =
        change(id) { old ->
            val changed = old.copy(type = type ?: old.type, at = at ?: old.at, place = place ?: old.place)
            val payload = old.payload.with(changed.type, note, kind, slot, outcome, countsForVestos, countsForKavua)
            changed.copy(payload = payload)
        }

    /** These extras of an entry of [type] with those given; null leaves one as it is. */
    private fun JsonObject.with(
        type: EntryType,
        note: String?,
        kind: ShailahKind?,
        slot: BedikahSlot?,
        outcome: ShailahOutcome?,
        countsForVestos: Boolean? = null,
        countsForKavua: Boolean? = null,
    ): JsonObject {
        val changes =
            buildMap {
                if (note != null) {
                    put(StoredEntry.NOTE, note.trim().ifEmpty { null })
                    // From before a shailah's two notes were one: the entry screen shows it as part of [note].
                    put(StoredEntry.ANSWER_NOTE, null)
                }
                if (slot != null) put(StoredEntry.SLOT, slot.key)
                // Only "does not count" is stored, and only an answer given.
                if (countsForVestos != null) put(StoredEntry.IGNORE_VESTOS, "true".takeUnless { countsForVestos })
                if (countsForKavua != null) put(StoredEntry.IGNORE_KAVUA, "true".takeUnless { countsForKavua })
                if (type == EntryType.SHAILAH) {
                    if (kind != null) put(StoredEntry.KIND, kind.key)
                    if (outcome != null) put(StoredEntry.OUTCOME, outcome.key.takeIf { outcome != PENDING })
                } else {
                    StoredEntry.SHAILAH_KEYS.forEach { put(it, null) }
                }
            }
        val kept = this - changes.keys
        return JsonObject(kept + changes.mapNotNull { (key, value) -> value?.let { key to JsonPrimitive(it) } })
    }

    /** Moves an entry to Recently deleted. */
    fun delete(id: String): StoredEntry = change(id) { it.copy(deleted = true) }

    /** Brings an entry back from Recently deleted. */
    fun restore(id: String): StoredEntry = change(id) { it.copy(deleted = false) }

    fun get(id: String): StoredEntry? = queries.byId(id).executeAsOneOrNull()?.toStored()

    /** Entries not deleted, oldest first. Read once and kept until the next transaction. */
    fun active(): List<StoredEntry> = snapshot.active

    /** Deleted entries, most recently deleted first. They stay until the whole calendar goes. */
    fun recentlyDeleted(): List<StoredEntry> = queries.recentlyDeleted().executeAsList().map { it.toStored() }

    /** What the engine needs: every entry not deleted. Kept with [active]. */
    fun forEngine(): List<Entry> = snapshot.forEngine

    private class Snapshot(
        val active: List<StoredEntry>,
    ) {
        val forEngine: List<Entry> by lazy { active.map { it.toEngineEntry() } }
    }

    /** Every screen reads these, and decoding years of rows costs milliseconds. */
    private val snapshot by store.kept { Snapshot(queries.active().executeAsList().map { it.toStored() }) }

    private fun change(
        id: String,
        transform: (StoredEntry) -> StoredEntry,
    ): StoredEntry =
        store.write(shared = true) { version, now ->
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
        queries.byId(id).executeAsOneOrNull()?.let { Version.parse(it.hlc, it.device_id) }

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
