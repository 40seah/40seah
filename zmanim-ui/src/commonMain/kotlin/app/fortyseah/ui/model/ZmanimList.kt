package app.fortyseah.ui.model

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.DayBoundaries
import app.fortyseah.engine.time.DayZmanim
import app.fortyseah.engine.time.LuachTime
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.Measure
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.TwilightRule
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

/** A luach time's name, `zman_<key>`, so a new one needs only its strings. */
val LuachZman.title: StringResource
    get() = Res.allStringResources.named("zman_$key")

/** How a row's time is found, for the quiet line under it. */
sealed interface How {
    /** Sunrise and sunset, at sea level as printed calendars give them. */
    data object SeaLevel : How

    data class AfterSunset(
        val rule: TwilightRule,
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
 * The calendar's times by [rules], then each [luach] time, in the order of the clock. On a rest day followed by
 * another, candles are lit from the earlier ones after nightfall, so neither time is listed.
 */
fun zmanimRows(
    times: DayZmanim,
    rules: TimeRules,
    luach: List<LuachTime>,
    today: CalendarDay,
    tomorrow: CalendarDay,
): List<ZmanRow> {
    val candles = !today.isRestDay && tomorrow.isRestDay
    val havdalah = today.isRestDay && !tomorrow.isRestDay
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
        ZmanRow(night.title, nightfall, rules?.let { How.AfterSunset(it.nightfall) }),
    )
}

/** The first row still to come at [now], for the gentle highlight; null when the day is over. */
fun nextZman(
    rows: List<ZmanRow>,
    now: Instant,
): ZmanRow? = rows.firstOrNull { it.at != null && it.at > now }
