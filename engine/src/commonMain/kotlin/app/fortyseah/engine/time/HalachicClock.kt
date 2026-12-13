package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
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
    /** The local clock time at [place]. */
    val localDateTime: LocalDateTime,
    /** The Hebrew date, which changes at night per [TimeRules.nightBegins]. */
    val hebrewDate: HebrewDate,
    /**
     * The civil date whose daytime belongs to [hebrewDate]. Each Hebrew day has exactly one such date, so the
     * engine counts Hebrew days by counting these dates.
     */
    val dayDate: LocalDate,
    val onah: Onah,
    /** When this onah began and ends. */
    val onahStart: Instant,
    val onahEnd: Instant,
    /** Between sunset and nightfall, when it is unclear whether it is day or night. */
    val isBeinHashmashos: Boolean,
    /**
     * True when the sun does not reach a needed position on this date at this place (far north or south),
     * so a fallback time was used. The user sees a flag rather than a silent guess.
     */
    val isApproximate: Boolean,
)

/** A stretch of Shabbos and Yom Tov days in a row, from candle lighting to havdalah. */
data class RestWindow(
    val start: Instant,
    val end: Instant,
    /** The civil dates whose daytime is Shabbos or Yom Tov, in order. */
    val days: List<CalendarDay>,
    val isApproximate: Boolean,
) {
    operator fun contains(instant: Instant): Boolean = instant >= start && instant < end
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

    /** Whether [place] keeps one-day Yom Tov. */
    fun inIsrael(place: Place): Boolean =
        when (rules.yomTovDays) {
            YomTovDays.ONE_DAY_ISRAEL -> true
            YomTovDays.TWO_DAYS_DIASPORA -> false
            YomTovDays.BY_PLACE -> place.tzId in Place.ISRAEL_TIME_ZONE_IDS
        }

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
        // Dawn is used only by the stricter onah edges, so a missing dawn marks only those times approximate.
        val dawn = z.dawn ?: (sunrise - FALLBACK_DAWN_MINUTES.minutes)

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
        val havdalah = maxOf(afterSunset(z.havdalah, rules.havdalah), nightfall)
        val candleLighting =
            z.candleLighting ?: run {
                approximate = true
                sunset - rules.candleLightingMinutes.minutes
            }
        val nightStart =
            when (rules.nightBegins) {
                NightBegins.SUNSET -> sunset
                NightBegins.NIGHTFALL -> nightfall
            }
        return DayBoundaries(
            date,
            sunrise,
            sunset,
            nightfall,
            nightStart,
            candleLighting,
            havdalah,
            approximate,
            dawn,
            dawnIsApproximate = z.dawn == null,
        )
    }

    /** Day or night onah, Hebrew date and bein hashmashos for [instant] at [place]. */
    fun classify(
        instant: Instant,
        place: Place,
    ): HalachicMoment {
        val tz = place.timeZone
        val local = instant.toLocalDateTime(tz)
        val date = local.date
        val today = boundaries(date, place)
        val yesterday = boundaries(date.minus(ONE_DAY), place)

        val onah: Onah
        val start: Instant
        val end: Instant
        val hebrewDayDate: LocalDate
        var approximate = today.isApproximate
        when {
            instant < yesterday.nightStart -> {
                // After midnight but before a late nightfall: still the previous day's daytime onah.
                onah = Onah.DAY
                start = yesterday.sunrise
                end = yesterday.nightStart
                hebrewDayDate = date.minus(ONE_DAY)
                approximate = approximate || yesterday.isApproximate
            }

            instant < today.sunrise -> {
                onah = Onah.NIGHT
                start = yesterday.nightStart
                end = today.sunrise
                hebrewDayDate = date
                approximate = approximate || yesterday.isApproximate
            }

            instant < today.nightStart -> {
                onah = Onah.DAY
                start = today.sunrise
                end = today.nightStart
                hebrewDayDate = date
            }

            else -> {
                val tomorrow = boundaries(date.plus(ONE_DAY), place)
                onah = Onah.NIGHT
                start = today.nightStart
                end = tomorrow.sunrise
                hebrewDayDate = date.plus(ONE_DAY)
                approximate = approximate || tomorrow.isApproximate
            }
        }
        val beinHashmashos = yesterday.isBeinHashmashos(instant) || today.isBeinHashmashos(instant)
        return HalachicMoment(
            instant = instant,
            place = place,
            localDateTime = local,
            hebrewDate = zmanim.hebrewDate(hebrewDayDate),
            dayDate = hebrewDayDate,
            onah = onah,
            onahStart = start,
            onahEnd = end,
            isBeinHashmashos = beinHashmashos,
            isApproximate = approximate,
        )
    }

    /**
     * When the separation for the [onah] of the Hebrew day whose daytime is the civil [dayDate] begins and ends at
     * [place]. Plainly the night onah runs from the previous evening's night start to sunrise, and the day onah
     * from sunrise to night start; [TimeRules.dayOnahStarts], [TimeRules.dayOnahEnds], [TimeRules.nightOnahEnds]
     * and [TimeRules.twelveHourOnah] can widen it, so with those rules two onahs' windows may overlap.
     */
    fun onahWindow(
        dayDate: LocalDate,
        onah: Onah,
        place: Place,
    ): OnahWindow {
        val today = boundaries(dayDate, place)
        val window =
            when (onah) {
                Onah.NIGHT -> {
                    val eve = boundaries(dayDate.minus(ONE_DAY), place)
                    val dawn = rules.nightOnahEnds == NightOnahEnd.DAWN
                    val end = if (dawn) today.dawn else today.sunrise
                    val approximate = eve.isApproximate || today.isApproximate || (dawn && today.dawnIsApproximate)
                    OnahWindow(eve.nightStart, end, approximate)
                }

                Onah.DAY -> {
                    val dawn = rules.dayOnahStarts == DayOnahStart.DAWN
                    val start = if (dawn) today.dawn else today.sunrise
                    val end =
                        if (rules.dayOnahEnds == DayOnahEnd.NIGHTFALL) {
                            maxOf(today.nightfall, today.nightStart)
                        } else {
                            today.nightStart
                        }
                    OnahWindow(start, end, today.isApproximate || (dawn && today.dawnIsApproximate))
                }
            }
        if (!rules.twelveHourOnah) return window
        val short = TWELVE_HOURS - (window.end - window.start)
        if (!short.isPositive()) return window
        val start = window.start - short / 2
        return window.copy(start = start, end = start + TWELVE_HOURS)
    }

    /** The Shabbos, Yom Tov and fast-day facts of the civil [date] at [place]. */
    fun calendarDay(
        date: LocalDate,
        place: Place,
    ): CalendarDay = zmanim.calendarDay(date, inIsrael(place))

    /** The Hebrew date whose daytime falls on the civil [date]. */
    fun hebrewDate(date: LocalDate): HebrewDate = zmanim.hebrewDate(date)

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
        var date = from.minus(DatePeriod(days = MAX_REST_RUN))
        val last = to.plus(DatePeriod(days = MAX_REST_RUN))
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
            date = date.plus(ONE_DAY)
        }
        if (run.isNotEmpty()) windows += windowOf(run, place)
        val rangeStart = place.timeZone.startOf(from)
        val rangeEnd = place.timeZone.startOf(to.plus(ONE_DAY))
        return windows.filter { it.end > rangeStart && it.start < rangeEnd }
    }

    /** The Shabbos or Yom Tov window that [instant] falls in at [place], or null. */
    fun restWindowAt(
        instant: Instant,
        place: Place,
    ): RestWindow? {
        val date = instant.toLocalDateTime(place.timeZone).date
        return restWindows(date, date, place).firstOrNull { instant in it }
    }

    /** Halfway between [sunset] and the next day's sunrise; 72 minutes after sunset if there is no sunrise. */
    private fun solarMidnightAfter(
        sunset: Instant,
        date: LocalDate,
        place: Place,
    ): Instant {
        val nextSunrise = zmanim.day(date.plus(ONE_DAY), place).sunrise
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
        val eve = boundaries(days.first().date.minus(ONE_DAY), place)
        val lastDay = boundaries(days.last().date, place)
        return RestWindow(
            start = eve.candleLighting,
            end = lastDay.havdalah,
            days = days.toList(),
            isApproximate = eve.isApproximate || lastDay.isApproximate,
        )
    }

    private companion object {
        val ONE_DAY = DatePeriod(days = 1)
        const val MAX_REST_RUN = 3
        val FALLBACK_SUNRISE = LocalTime(6, 0)
        val FALLBACK_SUNSET = LocalTime(18, 0)
        const val FALLBACK_NIGHTFALL_MINUTES = 72
        const val FALLBACK_DAWN_MINUTES = 72
        val TWELVE_HOURS = 12.hours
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
    /** When the night onah and the next Hebrew date begin, per [TimeRules.nightBegins]. */
    val nightStart: Instant,
    val candleLighting: Instant,
    val havdalah: Instant,
    /** True when any time above is a fallback. */
    val isApproximate: Boolean,
    /** Dawn (alos), 16.1 degrees; 72 minutes before sunrise where the sun does not get that low. */
    val dawn: Instant = sunrise,
    val dawnIsApproximate: Boolean = false,
) {
    /** Between sunset and nightfall of this date. */
    fun isBeinHashmashos(instant: Instant): Boolean = instant >= sunset && instant < nightfall
}

private fun TimeZone.startOf(date: LocalDate): Instant = date.atTime(LocalTime(0, 0)).toInstant(this)
