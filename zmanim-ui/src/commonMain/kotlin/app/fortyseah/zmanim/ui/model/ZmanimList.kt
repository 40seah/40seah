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
import app.fortyseah.zmanim.SunDay
import app.fortyseah.zmanim.SunKind
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.measure
import app.fortyseah.zmanim.roundedEarlier
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.allStringResources
import app.fortyseah.zmanim.ui.res.zman_sunrise
import app.fortyseah.zmanim.ui.res.zman_sunset
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Duration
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
    /** What the sun does that day, where the page goes by it. */
    val sun: SunKind? = null,
)

/**
 * [date]'s page at [place] by [clock]'s rules, with the days' Shabbos and Yom Tov, and the luach's times by [shitos];
 * none when the page shows only the calendar's times. With the day's [sun], far north and south go by it (ADR 0127), and
 * a time the day does not have is null.
 */
fun zmanimDay(
    date: LocalDate,
    place: Place,
    clock: HalachicClock,
    shitos: Map<LuachZman, List<Shita>>,
    sun: SunDay? = null,
): ZmanimDay {
    val today = clock.calendarDay(date, place)
    val luach = if (shitos.isEmpty()) emptyList() else clock.luach(date, place, shitos)
    val rows =
        zmanimRows(
            KosherZmanim(clock.rules).day(date, place),
            sun,
            clock.rules,
            luach,
            candles = clock.lightsCandlesBeforeSunsetOn(date, place),
            havdalah = clock.restDayEndingOn(date, place) != null,
        )
    return ZmanimDay(date, today.hebrewDate, today, rows, place, sun?.kind)
}

/**
 * The calendar's times by [rules], as [measured] or by the [sun], and each [luach] time, in the order of the clock; one
 * the sun does not reach that day comes last. Candle lighting is listed only when candles are lit before sunset.
 */
private fun zmanimRows(
    measured: DayZmanim,
    sun: SunDay?,
    rules: TimeRules,
    luach: List<LuachTime>,
    candles: Boolean,
    havdalah: Boolean,
): List<ZmanRow> {
    val times = sun?.times ?: measured

    fun Instant?.givenFor(zman: Zman) = takeIf { sun == null || sun.gives(zman) }

    // Midnight in place of a time the sun does not reach is not found by its measure.
    fun measure(
        rule: TwilightRule,
        reached: Instant?,
    ) = How.AfterSunset(rule.measure).takeIf { sun == null || reached != null || sun.kind == SunKind.NEVER_RISES }

    // One row for both where they are the same time; where the sun reaches neither, each keeps its own.
    val ownEnd = rules.havdalah?.takeIf { havdalah && (times.havdalah == null || times.havdalah != times.nightfall) }
    val night = if (havdalah && ownEnd == null) Zman.HAVDALAH else Zman.NIGHTFALL
    return buildList {
        addAll(
            keyRows(
                times.sunrise,
                times.sunset.givenFor(Zman.SUNSET),
                times.nightfall.givenFor(night),
                night,
                measure(rules.nightfall, measured.nightfall),
                How.SeaLevel,
            ),
        )
        ownEnd?.let { add(zmanRow(Zman.HAVDALAH, times.havdalah, measure(it, measured.havdalah))) }
        val lit = How.BeforeSunset(rules.candleLightingMinutes)
        if (candles) add(zmanRow(Zman.CANDLE_LIGHTING, times.candleLighting, lit))
        luach.forEach { time ->
            val at = time.at.takeIf { sun == null || sun.gives(time.zman) }
            add(ZmanRow(time.zman.title, at, How.ByShita(time.shita).takeIf { time.zman.only == null }))
        }
    }.sortedWith(compareBy(nullsLast()) { it.at })
}

/** Sunrise, sunset and nightfall, the times on a day's card. */
fun DayBoundaries.keyRows(): List<ZmanRow> = keyRows(sunrise, sunset, nightfall)

/** The times every list shows; nightfall is named [night], and each says how it is found when that is given. */
private fun keyRows(
    sunrise: Instant?,
    sunset: Instant?,
    nightfall: Instant?,
    night: Zman = Zman.NIGHTFALL,
    nightfallHow: How? = null,
    sunHow: How? = null,
): List<ZmanRow> =
    listOf(
        zmanRow(Zman.SUNRISE, sunrise, sunHow),
        zmanRow(Zman.SUNSET, sunset, sunHow),
        zmanRow(night, nightfall, nightfallHow),
    )

/** The first row still to come at [now], for the gentle highlight; null when the day is over. */
fun nextZman(
    rows: List<ZmanRow>,
    now: Instant,
): ZmanRow? = rows.firstOrNull { it.at != null && it.at > now }

/** Whether this row's time has come by [now]; one the day does not have never does. */
fun ZmanRow.hasPassed(now: Instant): Boolean = at != null && at <= now

/** How long this row's time is from [now], by the minutes of the clock; null once it has come. */
fun ZmanRow.timeLeft(now: Instant): Duration? = at?.minus(now.roundedEarlier())?.takeIf { it.isPositive() }
