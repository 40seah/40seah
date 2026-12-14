package app.fortyseah.ui.model

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.DayBoundaries
import app.fortyseah.engine.time.DayZmanim
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.zman_candle_lighting
import app.fortyseah.zmanim.ui.res.zman_dawn
import app.fortyseah.zmanim.ui.res.zman_havdalah
import app.fortyseah.zmanim.ui.res.zman_midday
import app.fortyseah.zmanim.ui.res.zman_nightfall
import app.fortyseah.zmanim.ui.res.zman_sunrise
import app.fortyseah.zmanim.ui.res.zman_sunset
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Instant

/** The times the Zmanim tab can show, in the order they happen, each with its name. */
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

/** A day of the Zmanim tab: its dates, its rows, and the place and nightfall they are worked out for. */
data class ZmanimDay(
    val date: LocalDate,
    val hebrewDate: HebrewLocalDate,
    val calendarDay: CalendarDay,
    val rows: List<ZmanRow>,
    val place: Place,
    val nightfall: TwilightRule,
)

/**
 * On a rest day followed by another, candles are lit from the earlier ones after nightfall, so neither time is
 * listed.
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
        addAll(keyRows(times.sunrise, times.sunset, times.nightfall, if (havdalah) Zman.HAVDALAH else Zman.NIGHTFALL))
        if (full) addAll(listOf(ZmanRow(Zman.DAWN, times.dawn), ZmanRow(Zman.MIDDAY, times.midday)))
        if (candles) add(ZmanRow(Zman.CANDLE_LIGHTING, times.candleLighting))
    }.sortedBy { it.zman }
}

/** Sunrise, sunset and nightfall, the times on a day's card. */
fun DayBoundaries.keyRows(): List<ZmanRow> = keyRows(sunrise, sunset, nightfall)

/** The times every list shows; nightfall is named [night]. */
private fun keyRows(
    sunrise: Instant?,
    sunset: Instant?,
    nightfall: Instant?,
    night: Zman = Zman.NIGHTFALL,
) = listOf(ZmanRow(Zman.SUNRISE, sunrise), ZmanRow(Zman.SUNSET, sunset), ZmanRow(night, nightfall))

/** The first row still to come at [now], for the gentle highlight; null when the day is over. */
fun nextZman(
    rows: List<ZmanRow>,
    now: Instant,
): Zman? = rows.firstOrNull { it.at != null && it.at > now }?.zman
