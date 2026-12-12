package app.fortyseah.ui.model

import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** The stored form of [NotificationPrefs]: one JSON object in one per-phone settings row. */
object NotificationPrefsCodec {
    fun encode(p: NotificationPrefs): JsonObject =
        buildJsonObject {
            put("hefsek", JsonPrimitive(p.hefsek))
            put("hefsek-lead", JsonPrimitive(p.hefsekLead.inWholeMinutes))
            put("onah", JsonPrimitive(p.onah))
            put("onah-lead", JsonPrimitive(p.onahLead.inWholeMinutes))
            put("bedikos", JsonPrimitive(p.bedikos))
            put("bedikah-times", JsonArray(p.bedikahTimes.map { JsonPrimitive(it.toString()) }))
            put("mikvah", JsonPrimitive(p.mikvah))
            put("mikvah-lead", JsonPrimitive(p.mikvahLead.inWholeMinutes))
            put("rest-status", JsonPrimitive(p.restStatus))
            put("rest-lead", JsonPrimitive(p.restLead.inWholeMinutes))
            put("discreet", JsonPrimitive(p.discreet))
            put("discreet-text", JsonPrimitive(p.discreetText))
        }

    /** Missing or unreadable values keep their defaults, so an older or newer phone's row still reads. */
    fun decode(json: JsonElement): NotificationPrefs {
        val d = NotificationPrefs()
        val o = json as? JsonObject ?: return d

        fun bool(
            key: String,
            default: Boolean,
        ) = (o[key] as? JsonPrimitive)?.booleanOrNull ?: default

        fun minutes(
            key: String,
            default: Duration,
        ) = (o[key] as? JsonPrimitive)?.longOrNull?.takeIf { it in 0..MAX_LEAD_MINUTES }?.minutes ?: default

        val times =
            (o["bedikah-times"] as? JsonArray)
                ?.mapNotNull {
                    (it as? JsonPrimitive)?.contentOrNull?.let { t ->
                        runCatching { LocalTime.parse(t) }.getOrNull()
                    }
                }?.takeIf { it.isNotEmpty() }
                ?: d.bedikahTimes
        return NotificationPrefs(
            hefsek = bool("hefsek", d.hefsek),
            hefsekLead = minutes("hefsek-lead", d.hefsekLead),
            onah = bool("onah", d.onah),
            onahLead = minutes("onah-lead", d.onahLead),
            bedikos = bool("bedikos", d.bedikos),
            bedikahTimes = times,
            mikvah = bool("mikvah", d.mikvah),
            mikvahLead = minutes("mikvah-lead", d.mikvahLead),
            restStatus = bool("rest-status", d.restStatus),
            restLead = minutes("rest-lead", d.restLead),
            discreet = bool("discreet", d.discreet),
            discreetText = (o["discreet-text"] as? JsonPrimitive)?.contentOrNull ?: d.discreetText,
        )
    }

    private const val MAX_LEAD_MINUTES = 24 * 60L
}
