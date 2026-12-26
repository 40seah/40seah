package app.fortyseah.ui.model

import app.fortyseah.data.StoredEntry
import kotlinx.datetime.LocalDate
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.PairSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/** A way the app chooses the time of an entry of an earlier day, when she gave none. */
internal enum class TimeChoice(
    /** Its name in the stored row, which stays when the constant is renamed. */
    val key: String,
) {
    /** A bedikah's usual time, by its slot. */
    USUAL("usual"),

    /** A bedikah she says she did or missed. */
    MIDDAY("midday"),
    PERIOD_BY_DAY("period-by-day"),
    PERIOD_AT_NIGHT("period-at-night"),
}

/** The app's own time for an entry of [date], kept so another city gets its own time for the same day and onah. */
internal data class AppTime(
    val date: LocalDate,
    val choice: TimeChoice,
)

/** The [entries] of one save, waiting to be confirmed, with the [appTimes] of those whose time the app chose. */
internal data class Waiting(
    val entries: List<StoredEntry>,
    val appTimes: Map<String, AppTime>,
) {
    /** One [entry] saved alone, with its [appTime] if the app chose it. */
    constructor(entry: StoredEntry, appTime: AppTime? = null) :
        this(listOf(entry), listOfNotNull(appTime).associateBy { entry.id })
}

/** The stored row of the saves waiting: each its entries' ids, with the day and choice of a time the app chose. */
internal object ToConfirmCodec {
    private val row =
        ListSerializer(
            MapSerializer(
                String.serializer(),
                PairSerializer(LocalDate.serializer(), String.serializer()).nullable,
            ),
        )

    fun encode(saves: List<Waiting>): JsonElement =
        Json.encodeToJsonElement(
            row,
            saves.map { save ->
                save.entries.associate { e -> e.id to save.appTimes[e.id]?.let { it.date to it.choice.key } }
            },
        )

    /** The saves in [json], with the entries [standing] finds; one whose choice is not known keeps its moment. */
    fun decode(
        json: JsonElement,
        standing: (String) -> StoredEntry?,
    ): List<Waiting> =
        Json.decodeFromJsonElement(row, json).map { save ->
            val appTimes = mutableMapOf<String, AppTime>()
            for ((id, time) in save) {
                val (day, key) = time ?: continue
                TimeChoice.entries.firstOrNull { it.key == key }?.let { appTimes[id] = AppTime(day, it) }
            }
            Waiting(save.keys.mapNotNull(standing), appTimes)
        }
}
