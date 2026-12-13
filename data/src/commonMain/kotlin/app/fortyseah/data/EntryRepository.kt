package app.fortyseah.data

import app.fortyseah.data.db.Entries
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

/**
 * The user's entries. Every write saves the row and appends its change record in one transaction, so the
 * change log always matches the table. Rows are never removed: [delete] sets a flag that [restore] clears.
 */
class EntryRepository internal constructor(
    private val store: LocalStore,
) {
    private val queries get() = store.db.entriesQueries

    /** Saves a new entry and returns it. A shailah starts pending. */
    fun add(
        type: EntryType,
        at: Instant,
        place: Place,
        note: String? = null,
        authorRole: AuthorRole = AuthorRole.WIFE,
        id: String = store.newId(),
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
                    payload = StoredEntry.payloadWith(JsonObject(emptyMap()), StoredEntry.NOTE, note),
                )
            save(entry)
        }

    /** Changes the time, place, type or note of an entry; the row is overwritten in place. */
    fun edit(
        id: String,
        type: EntryType? = null,
        at: Instant? = null,
        place: Place? = null,
        note: String? = null,
        clearNote: Boolean = false,
    ): StoredEntry =
        change(id) { old ->
            val payload =
                when {
                    clearNote -> StoredEntry.payloadWith(old.payload, StoredEntry.NOTE, null)
                    note != null -> StoredEntry.payloadWith(old.payload, StoredEntry.NOTE, note)
                    else -> old.payload
                }.let {
                    if ((type ?: old.type) ==
                        EntryType.SHAILAH
                    ) {
                        it
                    } else {
                        StoredEntry.payloadWith(it, StoredEntry.OUTCOME, null)
                    }
                }
            old.copy(type = type ?: old.type, at = at ?: old.at, place = place ?: old.place, payload = payload)
        }

    /**
     * Saves the rav's answer on a shailah, or clears it back to pending with null. The answer can be changed
     * or undone later the same way.
     */
    fun answerShailah(
        id: String,
        outcome: ShailahOutcome?,
    ): StoredEntry =
        change(id) { old ->
            require(old.type == EntryType.SHAILAH) { "Entry $id is not a shailah" }
            val key = outcome?.takeUnless { it == ShailahOutcome.PENDING }?.key
            old.copy(payload = StoredEntry.payloadWith(old.payload, StoredEntry.OUTCOME, key))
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

    /** Entries not deleted, oldest first. */
    fun active(): List<StoredEntry> = queries.active().executeAsList().map { it.toStored() }

    /** Deleted entries, most recently deleted first. Deleted rows are never purged. */
    fun recentlyDeleted(): List<StoredEntry> = queries.recentlyDeleted().executeAsList().map { it.toStored() }

    /** What the engine needs: every entry not deleted. */
    fun forEngine(): List<Entry> = active().map { it.toEngineEntry() }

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
                deleted = if (r.deleted) 1L else 0L,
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
        deleted = deleted != 0L,
    )

private fun Entries.toStored(): StoredEntry = StoredEntry.fromRecord(toRecord())
