package app.fortyseah.luach.ui

import app.fortyseah.luach.ui.model.ZmanChoice
import app.fortyseah.places.Place
import app.fortyseah.store.PhoneSetting
import app.fortyseah.store.Store
import app.fortyseah.store.StoredSettings
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.ZmanimTable
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Instant

/** Tzeis or candle lighting, on this phone alone. */
private class TimeSetting(
    override val key: String,
) : PhoneSetting

/** The shitos he goes by: his preset's, but for the zmanim he changed (ADR 0135). Only what he chose is stored. */
class ShitosKeeper(
    private val store: Store,
) {
    /** The app's settings: a luach time that has none stored goes by his preset. */
    internal val settings = StoredSettings(store) { preset.shitos.mapValues { (_, shita) -> listOf(shita) } }

    val preset: ZmanimPreset by store.kept { ZmanimPreset.of(settings.text(LuachSetting.PRESET)) }

    /** Tzeis and candle lighting. */
    val rules: TimeRules get() = clock.rules

    /** The clock that goes by his tzeis and candle lighting. */
    val clock: HalachicClock by store.kept {
        HalachicClock(ZmanimTable.timeRules(preset.rules) { settings.text(TimeSetting(it)) })
    }

    /** The shita each luach time is by; none where it is off. */
    val shitos: Map<LuachZman, List<Shita>> by store.kept { settings.shitos() }

    /** The zmanim table's keys of what he changed from his preset. */
    fun changed(): List<String> {
        val luach = shitos.filter { (zman, on) -> on != listOfNotNull(preset.shitos[zman]) }.keys
        val times = ZmanimTable.rows(rules, preset.rules).filterValues { it != null }.keys
        return luach.map(ZmanimTable::key) + times
    }

    /** Goes by [picked] in every zman, in place of whatever he changed; his own preset again undoes his changes. */
    fun pick(picked: ZmanimPreset) =
        store.transaction {
            settings.put(LuachSetting.PRESET, JsonPrimitive(picked.authority.key))
            settings.resetShitos()
            saveRules(picked.rules)
        }

    fun saveRules(rules: TimeRules) = settings.saveRows(ZmanimTable.rows(rules, preset.rules), ::TimeSetting)

    /** The choice of the zman with this zmanim table [key], as it stands. */
    internal fun choice(key: String): ZmanChoice =
        if (key == CalendarTime.NIGHTFALL.key) {
            ZmanChoice.ofTzeis(rules)
        } else {
            val zman = ZmanimTable.zmanOf(key)
            ZmanChoice.of(zman, shitos.getValue(zman).firstOrNull(), canBeOff = zman !in preset.shitos)
        }

    /** Whether the zman with this [key] is on and comes every day. */
    internal fun isDaily(key: String): Boolean =
        key != CalendarTime.CANDLE_LIGHTING.key && choice(key).run { isDaily && chosen != null }

    /** When the zman with this [key] is on [date] at [place] by his shita; null for one that is off or has none. */
    internal fun timeOf(
        key: String,
        date: LocalDate,
        place: Place,
    ): Instant? =
        when (key) {
            // Not every day has candle lighting.
            CalendarTime.CANDLE_LIGHTING.key -> null

            CalendarTime.NIGHTFALL.key -> Zman.NIGHTFALL.on(clock.sunDay(date, place).times)

            else -> choice(key).run { times(listOfNotNull(chosen), date, place, clock).values.firstOrNull() }
        }

    /** Goes by [shita] in the zman of [choice]; null turns it off. */
    internal fun choose(
        choice: ZmanChoice,
        shita: Shita?,
    ) = when (val zman = choice.zman) {
        null -> saveRules(rules.copy(nightfall = TwilightRule.ByShita(checkNotNull(shita))))
        else -> settings.saveShitos(zman, listOfNotNull(shita))
    }

    /** When he lights Chanukah candles on a weekday. */
    var chanukah: ChanukahLighting
        get() =
            settings.text(LuachSetting.CHANUKAH_LIGHTING).let { key ->
                ChanukahLighting.entries.firstOrNull { it.key == key } ?: ChanukahLighting.NIGHTFALL
            }
        set(value) = settings.put(LuachSetting.CHANUKAH_LIGHTING, JsonPrimitive(value.key))
}
