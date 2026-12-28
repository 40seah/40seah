package app.fortyseah.zmanim.ui.model

import app.fortyseah.design.res.zman_candle_lighting
import app.fortyseah.design.res.zman_havdalah
import app.fortyseah.design.res.zman_nightfall
import app.fortyseah.design.text.named
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.DayBoundaries
import app.fortyseah.zmanim.DayZmanim
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.KosherZmanim
import app.fortyseah.zmanim.LuachTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Measure
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.measure
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.allStringResources
import app.fortyseah.zmanim.ui.res.zman_sunrise
import app.fortyseah.zmanim.ui.res.zman_sunset
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** The name of a time the calendar counts by. */
val Zman.title: StringResource
    get() =
        when (this) {
            Zman.SUNRISE -> Res.string.zman_sunrise
            Zman.CANDLE_LIGHTING -> DesignRes.string.zman_candle_lighting
            Zman.SUNSET -> Res.string.zman_sunset
            Zman.NIGHTFALL -> DesignRes.string.zman_nightfall
            Zman.HAVDALAH -> DesignRes.string.zman_havdalah
        }

/** A luach time's name, named by its zmanim table row (`zman_dawn`), so a new one needs only its strings. */
val LuachZman.title: StringResource
    get() = Res.allStringResources.named(ZmanimTable.key(this))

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
        val shita: Shita,
    ) : How
}

/** One row of the Zmanim tab: a time to the minute, or null where the sun does not reach that position that day. */
data class ZmanRow(
    val title: StringResource,
    val at: Instant?,
    val how: How? = null,
)

/** The row of [zman], which is [at] a moment, on its strict side. */
private fun zmanRow(
    zman: Zman,
    at: Instant?,
    how: How?,
) = ZmanRow(zman.title, at?.let(zman.rounded), how)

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
    val zmanim = KosherZmanim(clock.rules)
    val luach = if (shitos.isEmpty()) emptyList() else zmanim.luach(date, place, shitos)
    val rows =
        zmanimRows(
            zmanim.day(date, place),
            clock.rules,
            luach,
            candles = clock.lightsCandlesBeforeSunsetOn(date, place),
            havdalah = clock.restDayEndingOn(date, place) != null,
        )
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
    candles: Boolean,
    havdalah: Boolean,
): List<ZmanRow> {
    // One row for both where they are the same time; where the sun reaches neither, each keeps its own.
    val ownEnd = rules.havdalah?.takeIf { havdalah && (times.havdalah == null || times.havdalah != times.nightfall) }
    val night = if (havdalah && ownEnd == null) Zman.HAVDALAH else Zman.NIGHTFALL
    return buildList {
        addAll(keyRows(times.sunrise, times.sunset, times.nightfall, night, rules))
        ownEnd?.let { add(ZmanRow(Zman.HAVDALAH.title, Zman.HAVDALAH.on(times), How.AfterSunset(it.measure))) }
        val lit = How.BeforeSunset(rules.candleLightingMinutes)
        if (candles) add(ZmanRow(Zman.CANDLE_LIGHTING.title, Zman.CANDLE_LIGHTING.on(times), lit))
        luach.forEach { time ->
            add(ZmanRow(time.zman.title, time.at, How.ByShita(time.shita).takeIf { time.zman.only == null }))
        }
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
        zmanRow(Zman.SUNRISE, sunrise, seaLevel),
        zmanRow(Zman.SUNSET, sunset, seaLevel),
        zmanRow(night, nightfall, rules?.let { How.AfterSunset(it.nightfall.measure) }),
    )
}

/** The first row still to come at [now], for the gentle highlight; null when the day is over. */
fun nextZman(
    rows: List<ZmanRow>,
    now: Instant,
): ZmanRow? = rows.firstOrNull { it.at != null && it.at > now }
