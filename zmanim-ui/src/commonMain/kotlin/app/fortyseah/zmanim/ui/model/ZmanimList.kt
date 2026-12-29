package app.fortyseah.zmanim.ui.model

import app.fortyseah.design.res.zman_candle_lighting
import app.fortyseah.design.res.zman_havdalah
import app.fortyseah.design.res.zman_nightfall
import app.fortyseah.design.text.named
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.DayBoundaries
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.DayZmanim
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.KosherZmanim
import app.fortyseah.zmanim.LuachTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.SunDay
import app.fortyseah.zmanim.SunKind
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.has
import app.fortyseah.zmanim.luachBySun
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

/** The name of either. */
val DayZman.title: StringResource
    get() =
        when (this) {
            is Zman -> title
            is LuachZman -> title
        }

/** How a row's time is found, for the quiet line under it. */
sealed interface How {
    /** Sunrise and sunset, at sea level as printed calendars give them. */
    data object SeaLevel : How

    /** Sunrise and sunset as seen from that high above the sea. */
    data class FromHeight(
        val meters: Int,
    ) : How

    /** [bySeaLevel] when the shkiah told beside it is another, from a height. */
    data class AfterSunset(
        val rule: TwilightRule,
        val bySeaLevel: Boolean = false,
    ) : How

    /** As [AfterSunset]. */
    data class BeforeSunset(
        val minutes: Int,
        val bySeaLevel: Boolean = false,
    ) : How

    data class ByShita(
        val shita: Shita,
    ) : How

    /** In an app's own words, for a row only it has. */
    data class InWords(
        val text: StringResource,
    ) : How
}

/** How [zman] is found at [place], by the [clock]'s rules or by the [shita] it is given by; null where its name says it. */
fun howOf(
    zman: DayZman,
    shita: Shita?,
    clock: HalachicClock,
    place: Place,
): How? {
    val height = clock.heightOf(place)
    return when (zman) {
        Zman.SUNRISE, Zman.SUNSET -> height?.let(How::FromHeight) ?: How.SeaLevel
        Zman.CANDLE_LIGHTING -> How.BeforeSunset(clock.rules.candleLightingMinutes, bySeaLevel = height != null)
        Zman.NIGHTFALL -> How.AfterSunset(clock.rules.nightfall, bySeaLevel = height != null)
        Zman.HAVDALAH -> How.AfterSunset(clock.rules.havdalahRule, bySeaLevel = height != null)
        is LuachZman -> shita?.takeIf { zman.only == null }?.let(How::ByShita)
    }
}

/** One row of the Zmanim tab: a time to the minute, or null where the sun does not reach that position that day. */
data class ZmanRow(
    val title: StringResource,
    val at: Instant?,
    val how: How? = null,
    /** Null for a row that is no zman of the table's. */
    val zman: DayZman? = null,
)

/** The row of [zman], which is [at] a moment, on its strict side. */
private fun zmanRow(
    zman: Zman,
    at: Instant?,
    how: How?,
) = ZmanRow(zman.title, at?.let(zman.rounded), how, zman)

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
 * [date]'s page at [place] by [clock]'s rules, with any luach times by [shitos] and any rows of the app's [own]. With
 * the day's [sun], far north and south go by it (ADR 0127), and a time the day does not have is null.
 */
fun zmanimDay(
    date: LocalDate,
    place: Place,
    clock: HalachicClock,
    shitos: Map<LuachZman, List<Shita>>,
    sun: SunDay? = null,
    own: List<ZmanRow> = emptyList(),
): ZmanimDay {
    val today = clock.calendarDay(date, place)
    val luach =
        when {
            shitos.isEmpty() -> emptyList()
            sun == null -> clock.luach(date, place, shitos)
            else -> clock.luachBySun(sun, place, shitos)
        }
    val rows =
        zmanimRows(
            sun?.times ?: KosherZmanim(clock.rules).day(date, place),
            sun,
            clock,
            place,
            luach,
            candles = clock.has(Zman.CANDLE_LIGHTING, date, place),
            havdalah = clock.has(Zman.HAVDALAH, date, place),
        )
    return ZmanimDay(date, today.hebrewDate, today, (own + rows).byTheClock(), place, sun?.kind)
}

/**
 * The calendar's [times] at [place] by [clock], as measured or by the [sun], and each [luach] time. Candle lighting is
 * listed only when candles are lit before sunset.
 */
private fun zmanimRows(
    times: DayZmanim,
    sun: SunDay?,
    clock: HalachicClock,
    place: Place,
    luach: List<LuachTime>,
    candles: Boolean,
    havdalah: Boolean,
): List<ZmanRow> {
    fun Instant?.givenFor(zman: Zman) = takeIf { sun == null || sun.gives(zman) }

    // A time that stands in place of one the sun does not reach is not found by its measure.
    fun measure(zman: Zman) = howOf(zman, null, clock, place).takeIf { sun == null || sun.reaches(zman) }

    // One row for both where they are the same time; where the sun reaches neither, each keeps its own.
    val ownEnd =
        clock.rules.havdalah?.takeIf {
            havdalah &&
                (times.havdalah == null || times.havdalah != times.nightfall)
        }
    val night = if (havdalah && ownEnd == null) Zman.HAVDALAH else Zman.NIGHTFALL
    return buildList {
        addAll(
            keyRows(
                times.seenSunrise,
                times.seenSunset.givenFor(Zman.SUNSET),
                times.nightfall.givenFor(night),
                night,
                measure(Zman.NIGHTFALL),
                measure(Zman.SUNRISE),
            ),
        )
        if (ownEnd != null) add(zmanRow(Zman.HAVDALAH, times.havdalah, measure(Zman.HAVDALAH)))
        if (candles) add(zmanRow(Zman.CANDLE_LIGHTING, times.candleLighting, measure(Zman.CANDLE_LIGHTING)))
        luach.forEach { time ->
            add(ZmanRow(time.zman.title, time.at, howOf(time.zman, time.shita, clock, place), time.zman))
        }
    }
}

/** In the order of the clock; one the sun does not reach that day comes last. */
private fun List<ZmanRow>.byTheClock() = sortedWith(compareBy(nullsLast()) { it.at })

/**
 * The rows of today's page, [today]'s, at [now]. A night's last times can come after 12 AM: until they do, those of the
 * [yesterday] page are here too. Once none of today's is left, the first of [tomorrow]'s is, so one is always next.
 */
fun rowsNow(
    now: Instant,
    yesterday: ZmanimDay,
    today: ZmanimDay,
    tomorrow: ZmanimDay,
): List<ZmanRow> {
    val rows = (yesterday.rows.filter { it.isAhead(now) } + today.rows).byTheClock()
    return if (rows.any { it.isAhead(now) }) rows else rows + tomorrow.rows.take(1)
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
): ZmanRow? = rows.firstOrNull { it.isAhead(now) }

private fun ZmanRow.isAhead(now: Instant): Boolean = at != null && at > now

/** How long this row's time is from [now], by the minutes of the clock; null once it has come. */
fun ZmanRow.timeLeft(now: Instant): Duration? = at?.minus(now.roundedEarlier())?.takeIf { it.isPositive() }
