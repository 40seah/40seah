package app.fortyseah.ui.model

import app.fortyseah.engine.facts.EntryDay
import app.fortyseah.zmanim.Onah
import kotlinx.datetime.LocalDate
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.PairSerializer
import kotlinx.serialization.builtins.TripleSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlin.time.Instant

/** The day an entry [was] counted for before an update, null where it did not count, and when that was [found]. */
internal data class ChangedDay(
    val was: EntryDay?,
    val found: Instant,
)

/** What each entry counts for by the answers of [rulesNumber], and the [changed] ones that wait for her, by id. */
internal data class KeptDays(
    val rulesNumber: Int,
    val days: Map<String, EntryDay?>,
    val changed: Map<String, ChangedDay>,
)

/** The stored row of [KeptDays]. */
internal object KeptDaysCodec {
    private val day = PairSerializer(LocalDate.serializer(), String.serializer().nullable).nullable
    private val row =
        TripleSerializer(
            Int.serializer(),
            MapSerializer(String.serializer(), day),
            MapSerializer(String.serializer(), PairSerializer(day, Instant.serializer())),
        )

    fun encode(kept: KeptDays): JsonElement =
        Json.encodeToJsonElement(
            row,
            Triple(
                kept.rulesNumber,
                kept.days.mapValues { stored(it.value) },
                kept.changed.mapValues { (_, change) -> stored(change.was) to change.found },
            ),
        )

    fun decode(json: JsonElement): KeptDays {
        val (rulesNumber, days, changed) = Json.decodeFromJsonElement(row, json)
        return KeptDays(
            rulesNumber,
            days.mapValues { read(it.value) },
            changed.mapValues { (_, change) -> ChangedDay(read(change.first), change.second) },
        )
    }

    private fun stored(day: EntryDay?) = day?.let { it.date to it.onah?.name }

    private fun read(day: Pair<LocalDate, String?>?) =
        day?.let { (date, onah) -> EntryDay(date, onah?.let(Onah::valueOf)) }
}
