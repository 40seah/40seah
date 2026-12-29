package app.fortyseah.luach.ui

import app.fortyseah.store.Store
import app.fortyseah.store.StoredSettings
import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.allShitos
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

/** The alerts he set, on this phone alone, in the order he made them. */
class AlertsKeeper(
    store: Store,
    private val settings: StoredSettings,
) {
    /** One that a later version put here, and this one cannot read, is passed over and stays stored. */
    val alerts: List<Alert> by store.kept { stored().mapNotNull(::alertOf) }

    private fun stored(): List<JsonElement> = (settings[LuachSetting.ALERTS] as? JsonArray).orEmpty()

    /** Puts [alert] in place of the one with its id, and of any other at the same time for the same; else last. */
    fun save(alert: Alert) {
        val replaced = alerts.filter { it.id == alert.id || it.copy(id = alert.id, isOn = alert.isOn) == alert }
        val stored = stored()
        val place = stored.indexOfFirst { alertOf(it) in replaced }.takeIf { it >= 0 } ?: stored.size
        put(stored.take(place) + json(alert) + stored.drop(place).filter { alertOf(it) !in replaced })
    }

    fun remove(alert: Alert) = put(stored().filter { alertOf(it)?.id != alert.id })

    private fun put(alerts: List<JsonElement>) = settings.put(LuachSetting.ALERTS, JsonArray(alerts))

    /** His alerts of [zman], by any shita. */
    fun of(zman: DayZman): List<Alert> = alerts.filter { (it.of as? AlertOf.OfZman)?.zman == zman }
}

private const val OF_OMER = "omer"

/** Written by hand: the store's own JSON and `readAs` are `StoreParts`, which no app's screens may use. */
private fun json(alert: Alert): JsonObject =
    buildJsonObject {
        put("id", alert.id)
        when (val of = alert.of) {
            is AlertOf.OfZman -> {
                put("of", of.zman.key)
                of.shita?.let { put("shita", it.key) }
            }

            AlertOf.OfOmer -> {
                put("of", OF_OMER)
            }
        }
        put("minutes", alert.minutes)
        put("on", alert.isOn)
    }

/** The alert [stored] so; null for one that this version cannot read. */
private fun alertOf(stored: JsonElement): Alert? {
    fun value(name: String) = (stored as? JsonObject)?.get(name) as? JsonPrimitive

    val key = value("of")?.contentOrNull
    val of =
        if (key == OF_OMER) {
            AlertOf.OfOmer
        } else {
            val zman = AlertOf.ZMANIM.firstOrNull { it.key == key } ?: return null
            val shita = value("shita")?.contentOrNull
            AlertOf.OfZman(zman, shita?.let { by -> zman.allShitos.firstOrNull { it.key == by } ?: return null })
        }
    return Alert(
        id = value("id")?.contentOrNull ?: return null,
        of = of,
        minutes = value("minutes")?.intOrNull ?: return null,
        isOn = value("on")?.booleanOrNull ?: return null,
    )
}
