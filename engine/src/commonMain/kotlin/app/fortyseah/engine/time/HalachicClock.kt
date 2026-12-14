package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The two onahs of a Hebrew day. */
enum class Onah {
    NIGHT,
    DAY,
}

/** What an instant at a place is, halachically. */
data class HalachicMoment(
    val instant: Instant,
    val place: Place,
    /** The Hebrew date, which changes at sunset. */
    val hebrewDate: HebrewLocalDate,
    /**
     * The civil date whose daytime belongs to [hebrewDate]. Each Hebrew day has exactly one such date, so the
     * engine counts Hebrew days by counting these dates.
     */
    val dayDate: LocalDate,
    /** Which onah; [HalachicClock.onahWindow] gives when it begins and ends. */
    val onah: Onah,
    /** Between sunset and nightfall, when it is unclear whether it is day or night. */
    val isBeinHashmashos: Boolean,
    /**
     * True when the sun does not reach a needed position on this date at this place (far north or south),
     * so a fallback time was used. The user sees a flag rather than a silent guess.
     */
    val isApproximate: Boolean,
)

/** A stretch of Shabbos and Yom Tov days in a row, from candle lighting to nightfall after the last. */
data class RestWindow(
    val start: Instant,
    val end: Instant,
    /** The civil dates whose daytime is Shabbos or Yom Tov, in order. */
    val days: List<CalendarDay>,
    val isApproximate: Boolean,
) {
    val span: OpenEndRange<Instant> get() = start..<end

    operator fun contains(instant: Instant): Boolean = instant in span
}

/**
 * Classifies instants at a place: day or night onah, Hebrew date, bein hashmashos; and finds Shabbos and
 * Yom Tov windows. Built on [Zmanim]; all rules come from [TimeRules]. The default constructor caches zmanim,
 * so an instance is not thread-safe: use one per calculation or per thread.
 *
 * Fallbacks, used only where the sun never reaches the position on that date and always flagged:
 * - no sunrise or sunset (polar day or night): 06:00 and 18:00 local clock time;
 * - sun never reaches nightfall's depression (summer far north): solar midnight, halfway between sunset and
 *   the next sunrise, as KosherJava defines it;
 * - no candle lighting: the fallback sunset less the candle-lighting minutes.
 */
class HalachicClock(
    private val zmanim: Zmanim,
    private val rules: TimeRules = TimeRules(),
) {
    /** Uses KosherKotlin with the same [rules], cached. */
    constructor(rules: TimeRules = TimeRules()) : this(CachedZmanim(KosherZmanim(rules)), rules)

    /** Whether [place] keeps one-day Yom Tov: when its time zone is Israel's. */
    fun inIsrael(place: Place): Boolean = place.tzId in Place.ISRAEL_TIME_ZONE_IDS

    /** The times of [date] at [place], with fallbacks filled in. */
    fun boundaries(
        date: LocalDate,
        place: Place,
    ): DayBoundaries {
        val z = zmanim.day(date, place)
        val tz = place.timeZone
        var approximate = false

        fun orClock(
            value: Instant?,
            time: LocalTime,
        ): Instant =
            value ?: run {
                approximate = true
                date.atTime(time).toInstant(tz)
            }
        val sunrise = orClock(z.sunrise, FALLBACK_SUNRISE)
        val sunset = orClock(z.sunset, FALLBACK_SUNSET)

        fun afterSunset(
            value: Instant?,
            rule: TwilightRule,
        ): Instant {
            if (value != null && z.sunset != null) return value
            approximate = true
            return when (rule) {
                is TwilightRule.MinutesAfterSunset -> {
                    sunset + rule.minutes.minutes
                }

                is TwilightRule.DegreesBelowHorizon -> {
                    solarMidnightAfter(sunset, date, place)
                }
            }
        }
        val nightfall = afterSunset(z.nightfall, rules.nightfall)
        val candleLighting =
            z.candleLighting ?: run {
                approximate = true
                sunset - rules.candleLightingMinutes.minutes
            }
        return DayBoundaries(
            date,
            sunrise,
            sunset,
            nightfall,
            candleLighting,
            approximate,
        )
    }

    /** Day or night onah, Hebrew date and bein hashmashos for [instant] at [place]. */
    fun classify(
        instant: Instant,
        place: Place,
    ): HalachicMoment {
        val tz = place.timeZone
        val date = instant.toLocalDateTime(tz).date
        val today = boundaries(date, place)
        val yesterday = boundaries(date.plusDays(-1), place)

        val onah: Onah
        val hebrewDayDate: LocalDate
        var approximate = today.isApproximate
        when {
            instant < today.sunrise -> {
                onah = Onah.NIGHT
                hebrewDayDate = date
                approximate = approximate || yesterday.isApproximate
            }

            instant < today.sunset -> {
                onah = Onah.DAY
                hebrewDayDate = date
            }

            else -> {
                onah = Onah.NIGHT
                hebrewDayDate = date.plusDays(1)
                approximate = approximate || boundaries(hebrewDayDate, place).isApproximate
            }
        }
        val beinHashmashos = yesterday.isBeinHashmashos(instant) || today.isBeinHashmashos(instant)
        return HalachicMoment(
            instant = instant,
            place = place,
            hebrewDate = zmanim.hebrewDate(hebrewDayDate),
            dayDate = hebrewDayDate,
            onah = onah,
            isBeinHashmashos = beinHashmashos,
            isApproximate = approximate,
        )
    }

    /**
     * When the [onah] of the Hebrew day whose daytime is the civil [dayDate] begins and ends at [place]: the night
     * from the previous sunset to sunrise, the day from sunrise to sunset (Code of Jewish Family Purity, p. 63).
     */
    fun onahWindow(
        dayDate: LocalDate,
        onah: Onah,
        place: Place,
    ): OnahWindow {
        val today = boundaries(dayDate, place)
        return when (onah) {
            Onah.NIGHT -> {
                val eve = boundaries(dayDate.plusDays(-1), place)
                OnahWindow(eve.sunset, today.sunrise, eve.isApproximate || today.isApproximate)
            }

            Onah.DAY -> {
                OnahWindow(today.sunrise, today.sunset, today.isApproximate)
            }
        }
    }

    /** The Shabbos, Yom Tov and fast-day facts of the civil [date] at [place]. */
    fun calendarDay(
        date: LocalDate,
        place: Place,
    ): CalendarDay = zmanim.calendarDay(date, inIsrael(place))

    /**
     * The hefsek deadline on the civil [date] at [place]: sunset, or candle lighting before Shabbos or Yom Tov (Code
     * of Jewish Family Purity, pp. 26 to 27).
     */
    fun hefsekDeadline(
        date: LocalDate,
        place: Place,
    ): Instant {
        val day = boundaries(date, place)
        val beforeRest = calendarDay(date.plusDays(1), place).isRestDay && !calendarDay(date, place).isRestDay
        return if (beforeRest) day.candleLighting else day.sunset
    }

    /** The Hebrew date whose daytime falls on the civil [date]. */
    fun hebrewDate(date: LocalDate): HebrewLocalDate = zmanim.hebrewDate(date)

    /**
     * Shabbos and Yom Tov windows at [place] that overlap the civil dates [from] to [to], inclusive.
     * Days in a row (two-day Yom Tov, Yom Tov next to Shabbos) form one window.
     */
    fun restWindows(
        from: LocalDate,
        to: LocalDate,
        place: Place,
    ): List<RestWindow> {
        require(from <= to) { "from must not be after to" }
        val inIsrael = inIsrael(place)
        // Widen by the longest run (three days) so a window that starts or ends outside the range is whole.
        var date = from.plusDays(-MAX_REST_RUN)
        val last = to.plusDays(MAX_REST_RUN)
        val windows = mutableListOf<RestWindow>()
        var run = mutableListOf<CalendarDay>()
        while (date <= last) {
            val day = zmanim.calendarDay(date, inIsrael)
            if (day.isRestDay) {
                run += day
            } else if (run.isNotEmpty()) {
                windows += windowOf(run, place)
                run = mutableListOf()
            }
            date = date.plusDays(1)
        }
        if (run.isNotEmpty()) windows += windowOf(run, place)
        val (rangeStart, rangeEnd) = from.civilDays(place.timeZone, to)
        return windows.filter { it.end > rangeStart && it.start < rangeEnd }
    }

    /** Halfway between [sunset] and the next day's sunrise; 72 minutes after sunset if there is no sunrise. */
    private fun solarMidnightAfter(
        sunset: Instant,
        date: LocalDate,
        place: Place,
    ): Instant {
        val nextSunrise = zmanim.day(date.plusDays(1), place).sunrise
        return if (nextSunrise != null && nextSunrise > sunset) {
            sunset + (nextSunrise - sunset) / 2
        } else {
            sunset + FALLBACK_NIGHTFALL_MINUTES.minutes
        }
    }

    private fun windowOf(
        days: List<CalendarDay>,
        place: Place,
    ): RestWindow {
        val eve = boundaries(days.first().date.plusDays(-1), place)
        val lastDay = boundaries(days.last().date, place)
        return RestWindow(
            start = eve.candleLighting,
            end = lastDay.nightfall,
            days = days.toList(),
            isApproximate = eve.isApproximate || lastDay.isApproximate,
        )
    }

    private companion object {
        const val MAX_REST_RUN = 3
        val FALLBACK_SUNRISE = LocalTime(6, 0)
        val FALLBACK_SUNSET = LocalTime(18, 0)
        const val FALLBACK_NIGHTFALL_MINUTES = 72
    }
}

/** When one onah begins and ends. */
data class OnahWindow(
    val start: Instant,
    val end: Instant,
    val isApproximate: Boolean,
)

/** The resolved times of one civil day at one place, every one present. */
data class DayBoundaries(
    val date: LocalDate,
    val sunrise: Instant,
    val sunset: Instant,
    val nightfall: Instant,
    val candleLighting: Instant,
    /** True when any time above is a fallback. */
    val isApproximate: Boolean,
) {
    /** Halfway between sunrise and sunset. */
    val midday: Instant get() = sunrise + (sunset - sunrise) / 2

    /** Between sunset and nightfall of this date. */
    fun isBeinHashmashos(instant: Instant): Boolean = instant >= sunset && instant < nightfall
}
