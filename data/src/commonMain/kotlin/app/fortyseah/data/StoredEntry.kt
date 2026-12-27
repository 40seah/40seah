package app.fortyseah.data

import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.store.Version
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.time.Instant

/** Who made a change. Only the wife: a phone that shows her calendar changes nothing in it. */
enum class AuthorRole(
    val key: String,
) {
    WIFE("wife"),
    ;

    companion object {
        fun of(key: String): AuthorRole =
            entries.firstOrNull { it.key == key } ?: throw IllegalArgumentException("Unknown role: $key")
    }
}

/**
 * One row of the entries table, typed. [payload] holds type-specific extras without a schema change: a shailah's
 * answer, what it is about, a bedikah's slot and an optional note. Keys it does not know are kept as they are.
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
    /** The civil date it happened on, in its own place's time zone. */
    val date: LocalDate get() = place.dateOf(at)

    /** A note the user typed, if any. */
    val note: String? get() = text(NOTE)

    /** What a shailah is about, if the user said. A name this version does not know reads as none. */
    val shailahKind: ShailahKind? get() = text(KIND)?.let { key -> ShailahKind.entries.firstOrNull { it.key == key } }

    /** Which bedikah a check-off, or a shailah about one, is. A name this version does not know reads as none. */
    val bedikahSlot: BedikahSlot? get() = text(SLOT)?.let { BedikahSlot.of(it) }

    /** A note on a shailah's answer, such as which rav answered and what was said. */
    val answerNote: String? get() = text(ANSWER_NOTE)

    /**
     * A shailah's answer. Pending is stored as no answer at all, so it is also what other types have. An answer
     * this version does not know (from a newer one) reads as pending, the cautious reading.
     */
    val shailahOutcome: ShailahOutcome
        get() =
            text(OUTCOME)?.let { key -> ShailahOutcome.entries.firstOrNull { it.key == key } }
                ?: ShailahOutcome.PENDING

    /** False for a sighting a rav said sets no vestos. Stored only when false. */
    val countsForVestos: Boolean get() = !flag(IGNORE_VESTOS)

    /** False for a sighting left out when looking for a vest kavua. Stored only when false. */
    val countsForKavua: Boolean get() = !flag(IGNORE_KAVUA)

    private fun flag(key: String): Boolean = text(key) == "true"

    private fun text(key: String): String? = (payload[key] as? JsonPrimitive)?.contentOrNull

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
            aboutBedikah = shailahKind == ShailahKind.BEDIKAH,
        )

    internal fun toRecord(): EntryRecord =
        EntryRecord(
            id = id,
            type = type.key,
            effectiveEpoch = at.toEpochMilliseconds(),
            lat = place.latitude,
            lng = place.longitude,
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
        internal const val SLOT = "slot"

        /** Keys that belong to a shailah alone: they go when an entry stops being one. */
        internal val SHAILAH_KEYS = listOf(OUTCOME, KIND, ANSWER_NOTE)
        internal const val IGNORE_VESTOS = "ignore-vestos"
        internal const val IGNORE_KAVUA = "ignore-kavua"

        internal fun fromRecord(r: EntryRecord): StoredEntry =
            StoredEntry(
                id = r.id,
                type = entryTypeOf(r.type),
                at = Instant.fromEpochMilliseconds(r.effectiveEpoch),
                place = Place(r.lat, r.lng, r.tzId, r.placeLabel),
                createdAt = Instant.fromEpochMilliseconds(r.createdEpoch),
                updatedAt = Instant.fromEpochMilliseconds(r.updatedEpoch),
                version = Version.parse(r.hlc, r.deviceId),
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

/** Saved with the entry, so a check-off filled in later lands in its place. Stored names never change meaning. */
sealed interface BedikahSlot {
    val key: String

    data class OfDay(
        val number: Int,
    ) : BedikahSlot {
        override val key: String get() = number.toString()
    }

    data object AfterOnah : BedikahSlot {
        override val key: String = "after-onah"
    }

    companion object {
        fun of(key: String): BedikahSlot? =
            if (key == AfterOnah.key) AfterOnah else key.toIntOrNull()?.takeIf { it > 0 }?.let(::OfDay)
    }
}

/** The slot a bedikah of the seven days is checked off in. */
val BedikahTime.slot: BedikahSlot.OfDay get() = BedikahSlot.OfDay(number)

/** The time of the day this slot is for; null for one this version does not know. */
val BedikahSlot.OfDay.time: BedikahTime? get() = BedikahTime.of(number)

/** When in the day the bedikah of this slot is; null for the one after an onah. */
val BedikahSlot.ofDay: BedikahTime? get() = (this as? BedikahSlot.OfDay)?.time

/** Stored names of a shailah's answer. */
val ShailahOutcome.key: String get() = name.lowercase()

internal fun entryTypeOf(key: String): EntryType =
    EntryType.entries.firstOrNull { it.key == key } ?: throw IllegalArgumentException("Unknown entry type: $key")
