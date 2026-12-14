package app.fortyseah.ui.model

import kotlinx.datetime.LocalTime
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
                put(kind.leadKey, JsonPrimitive(p.lead(kind).inWholeMinutes))
            }
            put(BEDIKAH_TIME, JsonPrimitive(p.bedikahTime.toString()))
            put(DISCREET, JsonPrimitive(p.discreet))
            put(DISCREET_TEXT, JsonPrimitive(p.discreetText))
        }

    /** Missing or unreadable values keep their defaults, so an older or newer phone's row still reads. */
    fun decode(json: JsonElement): NotificationPrefs {
        val d = NotificationPrefs()
        val o = json as? JsonObject ?: return d

        fun value(key: String) = o[key] as? JsonPrimitive

        fun bool(key: String) = value(key)?.booleanOrNull

        fun text(key: String) = value(key)?.contentOrNull

        fun minutes(key: String) = value(key)?.longOrNull?.takeIf { it in 0..MAX_LEAD_MINUTES }?.minutes

        return NotificationPrefs(
            off = ReminderKind.entries.filter { bool(it.key) == false }.toSet(),
            leads = d.leads + ReminderKind.entries.mapNotNull { k -> minutes(k.leadKey)?.let { k to it } },
            bedikahTime = text(BEDIKAH_TIME)?.let { LocalTime.Formats.ISO.parseOrNull(it) } ?: d.bedikahTime,
            discreet = bool(DISCREET) ?: d.discreet,
            discreetText = text(DISCREET_TEXT) ?: d.discreetText,
        )
    }

    private const val BEDIKAH_TIME = "bedikah-time"
    private const val DISCREET = "discreet"
    private const val DISCREET_TEXT = "discreet-text"
    private const val MAX_LEAD_MINUTES = 24 * 60L
}
