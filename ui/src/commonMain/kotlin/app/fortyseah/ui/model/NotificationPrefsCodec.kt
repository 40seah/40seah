package app.fortyseah.ui.model

import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.time.Duration.Companion.minutes

/**
 * The stored form of [NotificationPrefs]: one JSON object in one per-phone settings row. Read field by field rather
 * than through a `@Serializable` class, so that one unreadable field falls back to its own default and the others
 * are kept.
 */
object NotificationPrefsCodec {
    fun encode(p: NotificationPrefs): JsonObject =
        buildJsonObject {
            ReminderKind.entries.forEach { kind ->
                put(kind.key, JsonPrimitive(p.on(kind)))
                kind.leadKey?.let { put(it, JsonPrimitive(p.lead(kind).inWholeMinutes)) }
            }
            put(BEDIKAH_TIMES, JsonArray(p.bedikahTimes.map { JsonPrimitive(it.toString()) }))
            put(DISCREET, JsonPrimitive(p.discreet))
            put(DISCREET_TEXT, JsonPrimitive(p.discreetText))
        }

    /** Missing or unreadable values keep their defaults, so an older or newer phone's row still reads. */
    fun decode(json: JsonElement): NotificationPrefs {
        val d = NotificationPrefs()
        val o = json as? JsonObject ?: return d

        fun bool(key: String) = (o[key] as? JsonPrimitive)?.booleanOrNull

        fun minutes(key: String) = (o[key] as? JsonPrimitive)?.longOrNull?.takeIf { it in 0..MAX_LEAD_MINUTES }?.minutes

        val times =
            (o[BEDIKAH_TIMES] as? JsonArray)
                ?.mapNotNull {
                    (it as? JsonPrimitive)?.contentOrNull?.let { t ->
                        runCatching { LocalTime.parse(t) }.getOrNull()
                    }
                }?.takeIf { it.isNotEmpty() }
                ?: d.bedikahTimes
        return NotificationPrefs(
            off = ReminderKind.entries.filter { bool(it.key) == false }.toSet(),
            leads = d.leads + ReminderKind.entries.mapNotNull { k -> k.leadKey?.let(::minutes)?.let { k to it } },
            bedikahTimes = times,
            discreet = bool(DISCREET) ?: d.discreet,
            discreetText = (o[DISCREET_TEXT] as? JsonPrimitive)?.contentOrNull ?: d.discreetText,
        )
    }

    private const val BEDIKAH_TIMES = "bedikah-times"
    private const val DISCREET = "discreet"
    private const val DISCREET_TEXT = "discreet-text"
    private const val MAX_LEAD_MINUTES = 24 * 60L
}
