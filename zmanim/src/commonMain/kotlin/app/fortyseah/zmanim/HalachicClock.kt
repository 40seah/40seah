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

/** A stretch of Shabbos and Yom Tov days in a row, from candle lighting to havdalah after the last. */
data class RestWindow(
    val start: Instant,
    val end: Instant,
    /** The civil dates whose daytime is Shabbos or Yom Tov, in order. */
    val days: List<CalendarDay>,
    /** The civil evening it begins on, before the first of [days]. */
    val eve: LocalDate,
) {
    /** The civil date of the last of [days], whose havdalah ends it. */
    val last: LocalDate get() = days.last().date

    val span: OpenEndRange<Instant> get() = start..<end

    operator fun contains(instant: Instant): Boolean = instant in span
}

/** How many [meters] above the level of the sea [place] is, or below it when less than 0. */
data class PlaceHeight(
    val place: Place,
    val meters: Int,
)

/**
 * Whether netz and shkiah may go by a height at this place at all: not abroad, where a town can be high on a plain that
 * hides the last of the sun (ADR 0156).
 */
val Place.mayGoByHeight: Boolean get() = inIsrael

/**
 * Not thread-safe (it caches zmanim). Where the sun never gets there, fallbacks, flagged but for havdalah: 06:00 for
 * sunrise, 18:00 for sunset, which candles go by, and [middleOfNightAfter] for nightfall and havdalah.
 */
class HalachicClock(
    val rules: TimeRules = TimeRules(),
    /** The height [sunDay] shows netz and shkiah from, the zmanim app's alone; null for sea level (ADR 0156). */
    private val seenFrom: PlaceHeight? = null,
) {
    /**
     * The meters above the sea that netz and shkiah are shown from at [place], or null for sea level: anywhere the
     * height is not of, below the sea, and where [mayGoByHeight] says no.
     */
    fun heightOf(place: Place): Int? =
        seenFrom?.takeIf { it.place == place && place.mayGoByHeight && it.meters > 0 }?.meters

    /** KosherKotlin with the same [rules], cached. */
    private val zmanim: Zmanim = CachedZmanim(KosherZmanim(rules))

    private val withLaterDawn by lazy { HalachicClock(rules.copy(dawn = Dawn.DEGREES_16_1)) }

    /**
     * Dawn for what has to be done by day: the later one where [rules] have the earlier, the stricter end of a night
     * alone (Yisroel Vehazmanim 1:6, p. ב).
     */
    fun dawnForTheDay(
        date: LocalDate,
        place: Place,
    ): Instant = (if (rules.dawn == Dawn.DEGREES_19_8) withLaterDawn else this).boundaries(date, place).dawn

    /** So many seasonal [minutes] after sunset, 60 of them a twelfth of the day; null where the sun does not set. */
    @EngineOnly
    fun seasonalMinutesAfterSunset(
        minutes: Double,
        date: LocalDate,
        place: Place,
    ): Instant? = KosherZmanim(rules).seasonalMinutesAfterSunset(minutes, date, place)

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
        ): Instant =
            value ?: when (rule) {
                is TwilightRule.MinutesAfterSunset -> {
                    sunset + rule.minutes.minutes
                }

                is TwilightRule.DegreesBelowHorizon, is TwilightRule.ByShita -> {
                    middleOfNightAfter(sunset, date, place)
                }
            }
        val nightfall = afterSunset(z.nightfall, rules.nightfall)
        approximate = approximate || z.nightfall == null
        return DayBoundaries(
            date,
            dawn,
            sunrise,
            sunset,
            nightfall,
            havdalah = afterSunset(z.havdalah, rules.havdalahRule).coerceAtLeast(nightfall),
            candleLighting = rules.candleLighting(sunset),
            isApproximate = approximate,
            dawnIsApproximate = z.dawnIsFallback,
        )
    }

    /**
     * The luach times of [date] at [place], one for each of the [chosen] shitos, in the catalog's order. One that comes
     * on some days only is left out on the others, and Kiddush Levana is [luachBySun]'s alone.
     */
    fun luach(
        date: LocalDate,
        place: Place,
        chosen: Map<LuachZman, List<Shita>>,
    ): List<LuachTime> = KosherZmanim(rules).luach(date, place, chosen)

    /** What the sun does on [date] at [place], and the times to go by there (ADR 0127). */
    fun sunDay(
        date: LocalDate,
        place: Place,
    ): SunDay = KosherZmanim(rules).sunDay(date, place, heightOf(place))

    /** Day or night onah, Hebrew date and bein hashmashos for [instant] at [place]. */
    @EngineOnly
    fun classify(
        instant: Instant,
        place: Place,
    ): HalachicMoment {
        val date = place.dateOf(instant)
        val today = boundaries(date, place)
        val yesterday = boundaries(date.eveningBefore(), place)
        // In the far north a day can go on past 12 AM, and the next can begin before it.
        val day =
            listOf(yesterday, today).firstOrNull { instant < it.sunset } ?: boundaries(date.dayOfNightAfter(), place)
        val onah = if (instant < day.sunrise) Onah.NIGHT else Onah.DAY

        fun either(test: DayBoundaries.(Instant) -> Boolean) = yesterday.test(instant) || today.test(instant)
        return HalachicMoment(
            instant = instant,
            place = place,
            hebrewDate = zmanim.hebrewDate(day.date),
            dayDate = day.date,
            onah = onah,
            isBeinHashmashos = either { isBeinHashmashos(it) },
            isRabbeinuTamBeinHashmashos = either { isRabbeinuTamBeinHashmashos(it) },
            isApproximate = onahWindow(day.date, onah, place).isApproximate,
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
    ): CalendarDay = zmanim.calendarDay(date, place.inIsrael)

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
     * days, and where the [times] have no such time. To the minute, on its strict side.
     */
    fun restTimeOn(
        date: LocalDate,
        place: Place,
        times: DayZmanim = zmanim.day(date, place),
    ): RestTime? {
        val begins = lightsCandlesBeforeSunsetOn(date, place)
        if (!begins && restDayEndingOn(date, place) == null) return null
        val at = (if (begins) Zman.CANDLE_LIGHTING else Zman.HAVDALAH).on(times) ?: return null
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
        // Widen by the longest run (three days) so a window that starts or ends outside the range is whole.
        val windows = mutableListOf<RestWindow>()
        var run = mutableListOf<CalendarDay>()
        for (date in from.plusDays(-MAX_REST_RUN)..to.plusDays(MAX_REST_RUN)) {
            val day = zmanim.calendarDay(date, place.inIsrael)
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
     * Halfway from [sunset] to the next sunrise, or [FALLBACK_NIGHTFALL_MINUTES] after it if none follows, where
     * KosherKotlin's `chatzosHalayla` gives solar midnight instead (ADR 0121).
     */
    private fun middleOfNightAfter(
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
        return RestWindow(
            start = boundaries(evening, place).candleLighting,
            end = boundaries(days.last().date, place).havdalah,
            days = days.toList(),
            eve = evening,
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
    /** When Shabbos or Yom Tov would end, by [TimeRules.havdalah]; never before [nightfall]. */
    val havdalah: Instant,
    val candleLighting: Instant,
    /** True when any time above but [dawn] and [havdalah] is a fallback. */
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
