package app.fortyseah.ui.model

import app.fortyseah.engine.rules.EntryDay
import app.fortyseah.zmanim.Onah
import kotlinx.datetime.LocalDate
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.PairSerializer
import kotlinx.serialization.builtins.TripleSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * What each entry counts for by the answers of [rulesNumber], by id and null where it does not count, and what the
 * [changed] ones that wait for her counted for before an update.
 */
internal data class KeptDays(
    val rulesNumber: Int,
    val days: Map<String, EntryDay?>,
    val changed: Map<String, EntryDay?>,
)

/** The stored row of [KeptDays]. */
internal object KeptDaysCodec {
    private val days =
        MapSerializer(
            String.serializer(),
            PairSerializer(LocalDate.serializer(), String.serializer().nullable).nullable,
        )
    private val row = TripleSerializer(Int.serializer(), days, days)

    fun encode(kept: KeptDays): JsonElement =
        Json.encodeToJsonElement(row, Triple(kept.rulesNumber, stored(kept.days), stored(kept.changed)))

    fun decode(json: JsonElement): KeptDays {
        val (rulesNumber, days, changed) = Json.decodeFromJsonElement(row, json)
        return KeptDays(rulesNumber, read(days), read(changed))
    }

    private fun stored(days: Map<String, EntryDay?>) =
        days.mapValues { (_, day) -> day?.let { it.date to it.onah?.name } }

    private fun read(days: Map<String, Pair<LocalDate, String?>?>) =
        days.mapValues { (_, day) -> day?.let { (date, onah) -> EntryDay(date, onah?.let(Onah::valueOf)) } }
}
