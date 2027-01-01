package app.fortyseah.luach.ui

import app.fortyseah.luach.ui.model.ZmanChoice
import app.fortyseah.places.Place
import app.fortyseah.store.PhoneSetting
import app.fortyseah.store.Store
import app.fortyseah.store.StoredSettings
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.FacingChoice
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Line
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Mark
import app.fortyseah.zmanim.PlaceHeight
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.timesOf
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Instant

/** Tzeis or candle lighting, on this phone alone. */
private class TimeSetting(
    override val key: String,
) : PhoneSetting

/** The shitos he goes by: his preset's, but for the zmanim he changed. Only what he chose is stored. */
class ShitosKeeper(
    private val store: Store,
) {
    /** The app's settings: a luach time that has none stored goes by his preset. */
    internal val settings = StoredSettings(store) { preset.chosen }

    val preset: ZmanimPreset by store.kept { ZmanimPreset.of(settings.text(LuachSetting.PRESET)) }

    /** Tzeis and candle lighting. */
    val rules: TimeRules get() = clock.rules

    /** The clock that goes by his tzeis and candle lighting, and by his place's height if he chose that. */
    val clock: HalachicClock by store.kept { clock(byHeight) }

    /** His clock, with netz and shkiah as they are seen from the height kept, or as at sea level. */
    internal fun clock(byHeight: Boolean) =
        HalachicClock(
            ZmanimTable.timeRules(preset.rules) { settings.text(TimeSetting(it)) },
            seenFrom = height.takeIf { byHeight },
        )

    /** Whether netz and shkiah go by the height of his town, wherever it has one to go by. */
    var byHeight: Boolean by settings.switch(LuachSetting.BY_HEIGHT, atFirst = false)

    /** Whether [place] has a height that netz and shkiah can go by, once it was read for it. */
    internal fun canGoByHeight(place: Place): Boolean = clock(byHeight = true).heightOf(place) != null

    /** The height of the last place it was read for, so that his alerts need not open the city list. */
    internal val height: PlaceHeight? by store.kept {
        val meters = settings.text(LuachSetting.HEIGHT)?.toIntOrNull()
        settings.place(LuachSetting.PLACE_OF_HEIGHT)?.let { place -> meters?.let { PlaceHeight(place, it) } }
    }

    internal fun keepHeight(height: PlaceHeight) =
        store.transaction {
            settings.putPlace(LuachSetting.PLACE_OF_HEIGHT, height.place)
            settings.put(LuachSetting.HEIGHT, JsonPrimitive(height.meters))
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
    internal fun choice(key: String): ZmanChoice = checkNotNull(choice(ZmanimTable.dayZmanOf(key)))

    /** The choice of [zman]; null for one that has no shitos. */
    internal fun choice(zman: DayZman): ZmanChoice? =
        when (zman) {
            Zman.NIGHTFALL -> {
                ZmanChoice(zman, (rules.nightfall as TwilightRule.ByShita).shita, canBeOff = false)
            }

            is Zman -> {
                null
            }

            is LuachZman -> {
                ZmanChoice(zman, shitos.getValue(zman).firstOrNull(), canBeOff = zman !in preset.shitos)
            }
        }

    /** Whether an alert is [of] a zman by his own shita while that zman is off. */
    internal fun isOff(of: AlertOf): Boolean =
        of is AlertOf.OfZman && of.shita == null && choice(of.zman)?.let { it.chosen == null } == true

    /** Whether the zman with this [key] is on and comes every day. */
    internal fun isDaily(key: String): Boolean =
        key != CalendarTime.CANDLE_LIGHTING.key && choice(key).run { !zman.isOccasional && chosen != null }

    /**
     * When the zman with this [key] is on [date] at [place] by his shita; null for one that is off, or that the sun gives
     * no time by, though the day's list then has midnight for tzeis.
     */
    internal fun timeOf(
        key: String,
        date: LocalDate,
        place: Place,
    ): Instant? {
        // Not every day has candle lighting.
        if (key == CalendarTime.CANDLE_LIGHTING.key) return null
        val choice = choice(key)
        return times(choice, listOfNotNull(choice.chosen), date, place).values.firstOrNull()
    }

    /** When the zman of [choice] is on [date] at [place] by each of [by]; null for one it does not come by. */
    internal fun times(
        choice: ZmanChoice,
        by: List<Shita>,
        date: LocalDate,
        place: Place,
    ): Map<Shita, Instant?> = clock.timesOf(choice.zman, clock.sunDay(date, place), place, by, shitos)

    /** Goes by [shita] in the zman of [choice]; null turns it off. */
    internal fun choose(
        choice: ZmanChoice,
        shita: Shita?,
    ) = when (val zman = choice.zman) {
        is Zman -> saveRules(rules.copy(nightfall = TwilightRule.ByShita(checkNotNull(shita))))
        is LuachZman -> settings.saveShitos(zman, listOfNotNull(shita))
    }

    /** When he lights Chanukah candles on a weekday. */
    var chanukah: ChanukahLighting by
        settings.choice(LuachSetting.CHANUKAH_LIGHTING, ChanukahLighting.entries, ChanukahLighting.NIGHTFALL) { it.key }

    /** What the compass goes by: how Yerushalayim is worked out, and its large mark. */
    val facing: FacingChoice get() = FacingChoice(facingLine, facingLarge)
    var facingLine: Line by settings.choice(LuachSetting.FACING_LINE, Line.entries, FacingChoice().line) { it.key }

    /** Null while it goes by his place, as at first. */
    var facingLarge: Mark? by settings.choice(LuachSetting.FACING_LARGE, Mark.entries, null) { it?.key.orEmpty() }
}
