package app.fortyseah.ui.model

import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.DayZmanim
import kotlin.time.Instant

/** The times the Zmanim tab can show. */
enum class Zman {
    DAWN,
    SUNRISE,
    MIDDAY,
    CANDLE_LIGHTING,
    SUNSET,
    NIGHTFALL,
    HAVDALAH,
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

/** The first row still to come at [now], for the gentle highlight; null when the day is over. */
fun nextZman(
    rows: List<ZmanRow>,
    now: Instant,
): Zman? = rows.firstOrNull { it.at != null && it.at > now }?.zman
