package app.fortyseah.zmanim

import app.fortyseah.places.Place
import io.github.kdroidfilter.kosherkotlin.ZmanimCalendar
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The two onahs of a Hebrew day, in order: night first. Callers may count onahs by this order. */
enum class Onah {
    NIGHT,
    DAY,
}

/** What an instant at a place is, halachically. */
@EngineOnly
data class HalachicMoment(
    val instant: Instant,
    val place: Place,
    /** The Hebrew date, which changes at sunset. */
    val hebrewDate: HebrewLocalDate,
    /**
     * The civil date whose daytime belongs to [hebrewDate]. Each Hebrew day has exactly one such date, so Hebrew
     * days are counted by counting these dates.
     */
    val dayDate: LocalDate,
    /** Which onah; [HalachicClock.onahWindow] gives when it begins and ends. */
    val onah: Onah,
    /** Between sunset and nightfall, when it is unclear whether it is day or night. */
    val isBeinHashmashos: Boolean,
    /** From [DayBoundaries.rabbeinuTamBeinHashmashos] to nightfall: the last part of [isBeinHashmashos]. */
    val isRabbeinuTamBeinHashmashos: Boolean,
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
    /** The civil evening it begins on, before the first of [days]. */
    val eve: LocalDate,
    val isApproximate: Boolean,
) {
    val span: OpenEndRange<Instant> get() = start..<end

    operator fun contains(instant: Instant): Boolean = instant in span
}

/**
 * Not thread-safe (it caches zmanim). Where the sun never gets there, flagged fallbacks: 06:00 and 18:00 for
 * sunrise and sunset, [solarMidnightAfter] for nightfall, and that sunset less the minutes for candle lighting.
 */
class HalachicClock(
    val rules: TimeRules = TimeRules(),
) {
    /** KosherKotlin with the same [rules], cached. */
    private val zmanim: Zmanim = CachedZmanim(KosherZmanim(rules))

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
                date.atTime(time).instantIn(tz)
            }
        val sunrise = orClock(z.sunrise, FALLBACK_SUNRISE)
        // Where the sun stays above it, the earlier of a shallower dawn and the fallback minutes; flagged on its own.
        val fallback = sunrise - rules.dawn.fallbackMinutes.minutes
        val dawn = listOfNotNull(z.dawn, fallback.takeIf { z.dawnIsFallback }).min()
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
        return DayBoundaries(
            date,
            dawn,
            sunrise,
            sunset,
            nightfall,
            candleLighting = rules.candleLighting(sunset),
            isApproximate = approximate,
            dawnIsApproximate = z.dawnIsFallback,
        )
    }

    /** Day or night onah, Hebrew date and bein hashmashos for [instant] at [place]. */
    @EngineOnly
    fun classify(
        instant: Instant,
        place: Place,
    ): HalachicMoment {
        val tz = place.timeZone
        val date = instant.toLocalDateTime(tz).date
        val today = boundaries(date, place)
        val yesterday = boundaries(date.eveningBefore(), place)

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
                hebrewDayDate = date.dayOfNightAfter()
                approximate = approximate || boundaries(hebrewDayDate, place).isApproximate
            }
        }

        fun either(test: DayBoundaries.(Instant) -> Boolean) = yesterday.test(instant) || today.test(instant)
        return HalachicMoment(
            instant = instant,
            place = place,
            hebrewDate = zmanim.hebrewDate(hebrewDayDate),
            dayDate = hebrewDayDate,
            onah = onah,
            isBeinHashmashos = either { isBeinHashmashos(it) },
            isRabbeinuTamBeinHashmashos = either { isRabbeinuTamBeinHashmashos(it) },
            isApproximate = approximate,
        )
    }

    /**
     * When the [onah] of the Hebrew day whose daytime is the civil [dayDate] begins and ends at [place]: the night
     * from the previous sunset to sunrise, the day from sunrise to sunset (Code of Jewish Family Purity, p. 63).
     */
    @EngineOnly
    fun onahWindow(
        dayDate: LocalDate,
        onah: Onah,
        place: Place,
    ): OnahWindow {
        val today = boundaries(dayDate, place)
        return when (onah) {
            Onah.NIGHT -> {
                val eve = boundaries(dayDate.eveningBefore(), place)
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

    /** Whether [date] is Yom Tov in Israel or abroad, but not in both. */
    fun yomTovOnOneSideOnly(date: LocalDate): Boolean =
        zmanim.calendarDay(date, true).isYomTov != zmanim.calendarDay(date, false).isYomTov

    /** The Shabbos, Yom Tov and fast-day facts of the Hebrew day whose night begins on the civil [evening]. */
    @EngineOnly
    fun calendarDayOfNightAfter(
        evening: LocalDate,
        place: Place,
    ): CalendarDay = calendarDay(evening.dayOfNightAfter(), place)

    /** Whether candles are lit on the civil [evening] at [place] before sunset, for a Shabbos or Yom Tov night. */
    fun lightsCandlesBeforeSunsetOn(
        evening: LocalDate,
        place: Place,
    ): Boolean = calendarDay(evening, place).lightsCandlesBeforeSunset

    /** The Shabbos or Yom Tov on the civil [evening] at [place] that ends that night before a weekday, else null. */
    fun restDayEndingOn(
        evening: LocalDate,
        place: Place,
    ): CalendarDay? = calendarDay(evening, place).takeIf { it.endsTonight }

    /**
     * When candles are lit before sunset on [date] at [place], or Shabbos or Yom Tov ends that night; null on other
     * days, and where the sun gives no such time.
     */
    fun restTimeOn(
        date: LocalDate,
        place: Place,
    ): RestTime? {
        val begins = lightsCandlesBeforeSunsetOn(date, place)
        if (!begins && restDayEndingOn(date, place) == null) return null
        val day = zmanim.day(date, place)
        val at = (if (begins) day.candleLighting else day.nightfall) ?: return null
        return RestTime(at.toLocalDateTime(place.timeZone).time, begins)
    }

    /** [date], or the last weekday before it when its daytime is Shabbos or Yom Tov at [place]. */
    fun weekdayBy(
        date: LocalDate,
        place: Place,
    ): LocalDate {
        var day = date
        while (calendarDay(day, place).isRestDay) day = day.plusDays(-1)
        return day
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
        val windows = mutableListOf<RestWindow>()
        var run = mutableListOf<CalendarDay>()
        for (date in from.plusDays(-MAX_REST_RUN)..to.plusDays(MAX_REST_RUN)) {
            val day = zmanim.calendarDay(date, inIsrael)
            if (day.isRestDay) {
                run += day
            } else if (run.isNotEmpty()) {
                windows += windowOf(run, place)
                run = mutableListOf()
            }
        }
        if (run.isNotEmpty()) windows += windowOf(run, place)
        val (rangeStart, rangeEnd) = from.civilDays(place.timeZone, to)
        return windows.filter { it.end > rangeStart && it.start < rangeEnd }
    }

    /**
     * Halfway from [sunset] to the next sunrise, or [FALLBACK_NIGHTFALL_MINUTES] after it if none follows. Not
     * KosherKotlin's `chatzosHalayla`, the sun's own midnight, which would move nightfall (ADR 0121).
     */
    private fun solarMidnightAfter(
        sunset: Instant,
        date: LocalDate,
        place: Place,
    ): Instant {
        val nextSunrise = zmanim.day(date.dayOfNightAfter(), place).sunrise
        return if (nextSunrise != null && nextSunrise > sunset) {
            halfway(sunset, nextSunrise)
        } else {
            sunset + FALLBACK_NIGHTFALL_MINUTES.minutes
        }
    }

    private fun windowOf(
        days: List<CalendarDay>,
        place: Place,
    ): RestWindow {
        val evening = days.first().date.eveningBefore()
        val eveTimes = boundaries(evening, place)
        val lastDay = boundaries(days.last().date, place)
        return RestWindow(
            start = eveTimes.candleLighting,
            end = lastDay.nightfall,
            days = days.toList(),
            eve = evening,
            isApproximate = eveTimes.isApproximate || lastDay.isApproximate,
        )
    }

    private companion object {
        const val MAX_REST_RUN = 3
        val FALLBACK_SUNRISE = LocalTime(6, 0)
        val FALLBACK_SUNSET = LocalTime(18, 0)

        /** Where sunset or a nightfall in degrees is missing and no sunrise follows: Rabbeinu Tam's minutes. */
        const val FALLBACK_NIGHTFALL_MINUTES = TimeRules.RABBEINU_TAM_MINUTES
    }
}

/** Candle lighting where Shabbos or Yom Tov [begins], else its end, [at] a time on the place's clock. */
data class RestTime(
    val at: LocalTime,
    val begins: Boolean,
)

data class OnahWindow(
    val start: Instant,
    val end: Instant,
    val isApproximate: Boolean,
)

/** The resolved times of one civil day at one place, every one present. */
data class DayBoundaries(
    val date: LocalDate,
    val dawn: Instant,
    val sunrise: Instant,
    val sunset: Instant,
    val nightfall: Instant,
    val candleLighting: Instant,
    /** True when any time above but [dawn] is a fallback. */
    val isApproximate: Boolean,
    val dawnIsApproximate: Boolean,
) {
    /** Halfway between sunrise and sunset. */
    val midday: Instant get() = halfway(sunrise, sunset)

    /** Between sunset and nightfall of this date. */
    fun isBeinHashmashos(instant: Instant): Boolean = instant in sunset..<nightfall

    /**
     * Rabbeinu Tam's bein hashmashos: 3¼ of the 4 mil to nightfall, 58.5 minutes at 72 as KosherJava has it.
     * The app scales it the same way for any other nightfall (ADR 0047).
     */
    val rabbeinuTamBeinHashmashos: Instant get() = sunset + (nightfall - sunset) * MIL_SIXTEENTHS / SIXTEENTHS

    fun isRabbeinuTamBeinHashmashos(instant: Instant): Boolean = instant in rabbeinuTamBeinHashmashos..<nightfall
}

private fun halfway(
    from: Instant,
    to: Instant,
): Instant = checkNotNull(ANY_CALENDAR.getChatzos(from, to))

/** KosherKotlin asks its half of a day or a night of a calendar, but reads only the two times given. */
private val ANY_CALENDAR = ZmanimCalendar()

/** 13 of 16: 3¼ of 4 mil (ADR 0047); no sefer cited yet. */
private const val MIL_SIXTEENTHS = 13
private const val SIXTEENTHS = 16
