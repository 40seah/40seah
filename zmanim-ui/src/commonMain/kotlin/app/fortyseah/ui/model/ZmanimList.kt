package app.fortyseah.ui.model

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.CalendarTime
import app.fortyseah.engine.time.DayBoundaries
import app.fortyseah.engine.time.DayZmanim
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.LuachTime
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.Measure
import app.fortyseah.engine.time.Shita
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.ZmanimTable
import app.fortyseah.engine.time.measure
import app.fortyseah.engine.time.plusDays
import app.fortyseah.ui.text.named
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.allStringResources
import app.fortyseah.zmanim.ui.res.zman_candle_lighting
import app.fortyseah.zmanim.ui.res.zman_havdalah
import app.fortyseah.zmanim.ui.res.zman_nightfall
import app.fortyseah.zmanim.ui.res.zman_sunrise
import app.fortyseah.zmanim.ui.res.zman_sunset
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Instant

/** The times the calendar counts by, each with its name; the others are [LuachZman]s. */
enum class Zman(
    val title: StringResource,
) {
    SUNRISE(Res.string.zman_sunrise),
    CANDLE_LIGHTING(Res.string.zman_candle_lighting),
    SUNSET(Res.string.zman_sunset),
    NIGHTFALL(Res.string.zman_nightfall),
    HAVDALAH(Res.string.zman_havdalah),
}

/** A luach time's name, named by its zmanim table row (`zman_dawn`), so a new one needs only its strings. */
val LuachZman.title: StringResource
    get() = Res.allStringResources.named(ZmanimTable.key(this))

/** A calendar time's name, named by its zmanim table row (`zman_nightfall`). */
val CalendarTime.title: StringResource
    get() = Res.allStringResources.named(key)

/** How a row's time is found, for the quiet line under it. */
sealed interface How {
    /** Sunrise and sunset, at sea level as printed calendars give them. */
    data object SeaLevel : How

    data class AfterSunset(
        val measure: Measure,
    ) : How

    data class BeforeSunset(
        val minutes: Int,
    ) : How

    data class ByShita(
        val measure: Measure,
    ) : How
}

/** One row of the Zmanim tab: a time, or null where the sun does not reach that position that day. */
data class ZmanRow(
    val title: StringResource,
    val at: Instant?,
    val how: How? = null,
)

/** One day of the Zmanim tab, as the page shows it. */
data class ZmanimDay(
    val date: LocalDate,
    val hebrewDate: HebrewLocalDate,
    val calendarDay: CalendarDay,
    val rows: List<ZmanRow>,
    val place: Place,
)

/**
 * [date]'s page at [place] by [clock]'s rules, with the days' Shabbos and Yom Tov, and the luach's times by [shitos];
 * none when the page shows only the calendar's times.
 */
fun zmanimDay(
    date: LocalDate,
    place: Place,
    clock: HalachicClock,
    shitos: Map<LuachZman, List<Shita>>,
): ZmanimDay {
    val today = clock.calendarDay(date, place)
    val tomorrow = clock.calendarDay(date.plusDays(1), place)
    val zmanim = KosherZmanim(clock.rules)
    val luach = if (shitos.isEmpty()) emptyList() else zmanim.luach(date, place, shitos)
    val rows = zmanimRows(zmanim.day(date, place), clock.rules, luach, today, tomorrow)
    return ZmanimDay(date, today.hebrewDate, today, rows, place)
}

/**
 * The calendar's times by [rules] and each [luach] time, in the order of the clock; a time the sun does not reach
 * that day comes last. Candle lighting is listed only when candles are lit before sunset.
 */
private fun zmanimRows(
    times: DayZmanim,
    rules: TimeRules,
    luach: List<LuachTime>,
    today: CalendarDay,
    tomorrow: CalendarDay,
): List<ZmanRow> {
    val candles = today.lightsCandlesBefore(tomorrow)
    val havdalah = today.endsBefore(tomorrow)
    val night = if (havdalah) Zman.HAVDALAH else Zman.NIGHTFALL
    return buildList {
        addAll(keyRows(times.sunrise, times.sunset, times.nightfall, night, rules))
        val lit = How.BeforeSunset(rules.candleLightingMinutes)
        if (candles) add(ZmanRow(Zman.CANDLE_LIGHTING.title, times.candleLighting, lit))
        luach.forEach { add(ZmanRow(it.zman.title, it.at, it.shita.measure?.let(How::ByShita))) }
    }.sortedWith(compareBy(nullsLast()) { it.at })
}

/** Sunrise, sunset and nightfall, the times on a day's card. */
fun DayBoundaries.keyRows(): List<ZmanRow> = keyRows(sunrise, sunset, nightfall)

/** The times every list shows; nightfall is named [night], and each says how it is found when [rules] are given. */
private fun keyRows(
    sunrise: Instant?,
    sunset: Instant?,
    nightfall: Instant?,
    night: Zman = Zman.NIGHTFALL,
    rules: TimeRules? = null,
): List<ZmanRow> {
    val seaLevel = How.SeaLevel.takeIf { rules != null }
    return listOf(
        ZmanRow(Zman.SUNRISE.title, sunrise, seaLevel),
        ZmanRow(Zman.SUNSET.title, sunset, seaLevel),
        ZmanRow(night.title, nightfall, rules?.let { How.AfterSunset(it.nightfall.measure) }),
    )
}

/** The first row still to come at [now], for the gentle highlight; null when the day is over. */
fun nextZman(
    rows: List<ZmanRow>,
    now: Instant,
): ZmanRow? = rows.firstOrNull { it.at != null && it.at > now }
