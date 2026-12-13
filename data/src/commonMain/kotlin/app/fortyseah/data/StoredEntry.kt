package app.fortyseah.data

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Instant

/** Who made a change. The husband view and its permissions read this after the MVP. */
enum class AuthorRole(
    val key: String,
) {
    WIFE("wife"),
    HUSBAND("husband"),
    ;

    companion object {
        fun of(key: String): AuthorRole =
            entries.firstOrNull { it.key == key } ?: throw IllegalArgumentException("Unknown role: $key")
    }
}

/**
 * One row of the entries table, typed. [payload] holds type-specific extras without a schema change: today the
 * shailah's answer and an optional note. Keys it does not know are kept as they are.
 */
data class StoredEntry(
    val id: String,
    val type: EntryType,
    val at: Instant,
    val place: Place,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Version,
    val authorRole: AuthorRole,
    val payload: JsonObject = JsonObject(emptyMap()),
    val deleted: Boolean = false,
) {
    /** A note the user typed, if any. */
    val note: String? get() = payload[NOTE]?.jsonPrimitive?.contentOrNull

    /** What a shailah is about, if the user said. */
    val shailahKind: ShailahKind?
        get() =
            payload[KIND]?.jsonPrimitive?.contentOrNull?.let { key ->
                ShailahKind.entries.firstOrNull {
                    it.key ==
                        key
                }
            }

    /** A note on a shailah's answer, such as which rav answered and what was said. */
    val answerNote: String? get() = payload[ANSWER_NOTE]?.jsonPrimitive?.contentOrNull

    /** A shailah's answer. Pending is stored as no answer at all, so it is also what other types have. */
    val shailahOutcome: ShailahOutcome
        get() =
            payload[OUTCOME]?.jsonPrimitive?.contentOrNull?.let { key ->
                ShailahOutcome.entries.first { it.key == key }
            } ?: ShailahOutcome.PENDING

    /** False for a sighting a rav said sets no vestos. Stored only when false. */
    val countsForVestos: Boolean get() = !flag(IGNORE_VESTOS)

    /** False for a sighting left out when looking for a veses kavua. Stored only when false. */
    val countsForKavua: Boolean get() = !flag(IGNORE_KAVUA)

    private fun flag(key: String): Boolean = payload[key]?.jsonPrimitive?.contentOrNull == "true"

    /** The entry as the engine sees it. */
    fun toEngineEntry(): Entry =
        Entry(
            id = id,
            type = type,
            at = at,
            place = place,
            deleted = deleted,
            outcome = shailahOutcome,
            countsForVestos = countsForVestos,
            countsForKavua = countsForKavua,
        )

    internal fun toRecord(): EntryRecord =
        EntryRecord(
            id = id,
            type = type.key,
            effectiveEpoch = at.toEpochMilliseconds(),
            lat = place.latitude,
            lng = place.longitude,
            elevationM = place.elevationMeters,
            placeLabel = place.label,
            tzId = place.tzId,
            createdEpoch = createdAt.toEpochMilliseconds(),
            updatedEpoch = updatedAt.toEpochMilliseconds(),
            hlc = version.hlc.encode(),
            deviceId = version.deviceId,
            authorRole = authorRole.key,
            payload = payload,
            deleted = deleted,
        )

    companion object {
        internal const val NOTE = "note"
        internal const val OUTCOME = "outcome"
        internal const val KIND = "kind"
        internal const val ANSWER_NOTE = "answer-note"

        /** Keys that belong to a shailah alone: they go when an entry stops being one. */
        internal val SHAILAH_KEYS = listOf(OUTCOME, KIND, ANSWER_NOTE)
        internal const val IGNORE_VESTOS = "ignore-vestos"
        internal const val IGNORE_KAVUA = "ignore-kavua"

        internal fun fromRecord(r: EntryRecord): StoredEntry =
            StoredEntry(
                id = r.id,
                type = entryTypeOf(r.type),
                at = Instant.fromEpochMilliseconds(r.effectiveEpoch),
                place = Place(r.lat, r.lng, r.tzId, r.elevationM, r.placeLabel),
                createdAt = Instant.fromEpochMilliseconds(r.createdEpoch),
                updatedAt = Instant.fromEpochMilliseconds(r.updatedEpoch),
                version = Version(Hlc.parse(r.hlc), r.deviceId),
                authorRole = AuthorRole.of(r.authorRole),
                payload = r.payload,
                deleted = r.deleted,
            )

        internal fun payloadWith(
            payload: JsonObject,
            key: String,
            value: String?,
        ): JsonObject = JsonObject(if (value == null) payload - key else payload + (key to JsonPrimitive(value)))
    }
}

/** Stored names never change meaning once released. */
val EntryType.key: String get() = name.lowercase()

/**
 * What a shailah is about, chosen on the entry screen. Only a label for the user: the engine treats every shailah
 * alike. Stored names never change meaning once released.
 */
enum class ShailahKind {
    STAIN,
    BEDIKAH,
    OTHER,
    ;

    val key: String get() = name.lowercase()
}

/** Stored names of a shailah's answer. */
val ShailahOutcome.key: String get() = name.lowercase()

internal fun entryTypeOf(key: String): EntryType =
    EntryType.entries.firstOrNull { it.key == key } ?: throw IllegalArgumentException("Unknown entry type: $key")
