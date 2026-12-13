package app.fortyseah.ui.model

import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.DayBoundaries
import app.fortyseah.engine.time.DayZmanim
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.zman_candle_lighting
import app.fortyseah.ui.res.zman_dawn
import app.fortyseah.ui.res.zman_havdalah
import app.fortyseah.ui.res.zman_midday
import app.fortyseah.ui.res.zman_nightfall
import app.fortyseah.ui.res.zman_sunrise
import app.fortyseah.ui.res.zman_sunset
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Instant

/** The times the Zmanim tab can show, each with its name. */
enum class Zman(
    val title: StringResource,
) {
    DAWN(Res.string.zman_dawn),
    SUNRISE(Res.string.zman_sunrise),
    MIDDAY(Res.string.zman_midday),
    CANDLE_LIGHTING(Res.string.zman_candle_lighting),
    SUNSET(Res.string.zman_sunset),
    NIGHTFALL(Res.string.zman_nightfall),
    HAVDALAH(Res.string.zman_havdalah),
}

/** One row of the Zmanim tab: a time, or null where the sun does not reach that position that day. */
data class ZmanRow(
    val zman: Zman,
    val at: Instant?,
)

/**
 * The rows for one day, in the order they happen. The short list is sunrise, sunset and nightfall, with candle
 * lighting before Shabbos or Yom Tov and havdalah at its end; [full] adds dawn and midday.
 *
 * Candle lighting shows on a weekday before a rest day. On a rest day followed by another (Yom Tov next to
 * Shabbos) the candles are lit from the earlier ones after nightfall, so neither time is listed for it.
 */
fun zmanimRows(
    times: DayZmanim,
    today: CalendarDay,
    tomorrow: CalendarDay,
    full: Boolean,
): List<ZmanRow> {
    val candles = !today.isRestDay && tomorrow.isRestDay
    val havdalah = today.isRestDay && !tomorrow.isRestDay
    return buildList {
        if (full) add(ZmanRow(Zman.DAWN, times.dawn))
        add(ZmanRow(Zman.SUNRISE, times.sunrise))
        if (full) add(ZmanRow(Zman.MIDDAY, times.midday))
        if (candles) add(ZmanRow(Zman.CANDLE_LIGHTING, times.candleLighting))
        add(ZmanRow(Zman.SUNSET, times.sunset))
        add(ZmanRow(Zman.NIGHTFALL, times.nightfall))
        if (havdalah) add(ZmanRow(Zman.HAVDALAH, times.havdalah))
    }
}

/** Sunrise, sunset and nightfall, the times on a day's card. */
fun DayBoundaries.keyRows(): List<ZmanRow> =
    listOf(ZmanRow(Zman.SUNRISE, sunrise), ZmanRow(Zman.SUNSET, sunset), ZmanRow(Zman.NIGHTFALL, nightfall))

/** The first row still to come at [now], for the gentle highlight; null when the day is over. */
fun nextZman(
    rows: List<ZmanRow>,
    now: Instant,
): Zman? = rows.firstOrNull { it.at != null && it.at > now }?.zman
