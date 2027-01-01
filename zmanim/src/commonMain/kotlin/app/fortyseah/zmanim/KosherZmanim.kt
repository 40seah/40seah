package app.fortyseah.zmanim

import app.fortyseah.places.Place
import io.github.kdroidfilter.kosherkotlin.AstronomicalCalendar
import io.github.kdroidfilter.kosherkotlin.ComprehensiveZmanimCalendar
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewDateFormatter
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishDate
import io.github.kdroidfilter.kosherkotlin.util.GeoLocation
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class KosherZmanim(
    private val rules: TimeRules = TimeRules(),
) : Zmanim {
    override fun day(
        date: LocalDate,
        place: Place,
    ): DayZmanim {
        val calendar = calendarFor(date, place)
        val sunset = calendar.seaLevelSunset
        val dawn = dawn(calendar)
        // Without a sunset there is no night to begin, though the sun may pass the degrees.
        val (nightfall, havdalah) = nights { rule -> sunset?.let { twilight(calendar, it, rule) } }
        return DayZmanim(
            date = date,
            dawn = dawn.first,
            dawnIsFallback = dawn.second,
            sunrise = calendar.seaLevelSunrise,
            sunset = sunset,
            nightfall = nightfall,
            havdalah = havdalah,
            candleLighting = sunset?.let(rules::candleLighting),
        )
    }

    /** Nightfall, and havdalah, which is never before it, with each rule's time given by [at]. */
    private fun nights(at: (TwilightRule) -> Instant?): Pair<Instant?, Instant?> {
        val nightfall = at(rules.nightfall)
        return nightfall to nightfall?.let { at(rules.havdalahRule)?.coerceAtLeast(it) }
    }

    /** [HalachicClock.sunDay], with netz and shkiah as seen from [meters] above the sea, if any. */
    internal fun sunDay(
        date: LocalDate,
        place: Place,
        meters: Int?,
    ): SunDay {
        val calendar = calendarFor(date, place)
        val high = meters?.let { calendarFor(date, place, it) }
        val times = day(date, place).copy(sunriseFromHeight = high?.sunrise, sunsetFromHeight = high?.sunset)
        if (times.havdalah != null) return SunDay(SunKind.ORDINARY, times)
        val midnight = calendar.chatzosHalayla.momentOfOccurrence
        val neverSets = times.sunset == null && midnight != null && calendar.sunIsUpAt(midnight)
        // The library gives the sun due west in the winter too, when it is below the horizon.
        val sunset = if (neverSets) calendar.polarSunsetBenIshChai.momentOfOccurrence else times.sunset
        val (nightfall, havdalah) =
            nights { twilight(calendar, times.sunset, it) ?: midnight.takeIf { sunset != null } }
        val kind =
            when {
                neverSets -> SunKind.NEVER_SETS

                sunset != null -> SunKind.NEVER_DARK

                nightfall != null -> SunKind.NEVER_RISES

                rules.nightfall.measure is Measure.Degrees -> SunKind.ALWAYS_DARK

                // Minutes cannot say, so the library does: it has a start of the day where 16.1° is not reached.
                calendar.polarStartOfDayTeshuvosVehanhagos.momentOfOccurrence != null -> SunKind.ALWAYS_DARK

                else -> SunKind.NEVER_RISES
            }
        val filled =
            times.copy(
                dawn = times.dawn.takeIf { kind != SunKind.ALWAYS_DARK },
                dawnIsFallback = times.dawnIsFallback || kind == SunKind.ALWAYS_DARK,
                sunset = sunset,
                nightfall = nightfall,
                havdalah = havdalah,
                candleLighting = sunset?.let(rules::candleLighting),
            )
        return SunDay(
            kind,
            filled,
            unreached =
                buildSet {
                    if (neverSets) addAll(listOf(Zman.SUNSET, Zman.CANDLE_LIGHTING))
                    if (kind != SunKind.NEVER_RISES) {
                        if (times.nightfall == null) add(Zman.NIGHTFALL)
                        // At a tzeis that the sun reaches, it is reached too.
                        if (times.nightfall == null || !filled.endsAtNightfall) add(Zman.HAVDALAH)
                    }
                },
        )
    }

    private fun ComprehensiveZmanimCalendar.sunIsUpAt(instant: Instant): Boolean =
        astronomicalCalculator.getSolarElevation(instant, geoLocation) >
            AstronomicalCalendar.GEOMETRIC_ZENITH - astronomicalCalculator.horizonZenith(localDate)

    /**
     * Dawn by [TimeRules.dawn], and whether the sun stays above it: then 16.1°, if it gets there, and the clock takes
     * the earlier of that and the fallback minutes ([HalachicClock.boundaries]).
     */
    private fun dawn(calendar: ComprehensiveZmanimCalendar): Pair<Instant?, Boolean> {
        val dawn = rules.dawn
        dawn.at(calendar)?.let { return it to false }
        return Dawn.DEGREES_16_1.at(calendar) to true
    }

    /** [HalachicClock.luach]. */
    internal fun luach(
        date: LocalDate,
        place: Place,
        chosen: Map<LuachZman, List<Shita>>,
    ): List<LuachTime> {
        val calendar = calendarFor(date, place)
        return LuachZman.entries
            .flatMap { zman ->
                chosen[zman].orEmpty().filterNot { it.isOfTheMoon }.map { shita ->
                    LuachTime(zman, shita, shita.time(calendar).momentOfOccurrence)
                }
            }.filterNot { it.zman.isOccasional && it.exact == null }
    }

    /** The moment of [shita] on [date], by day too where it is a time of the moon; null on a day it does not come. */
    internal fun momentOf(
        shita: Shita,
        date: LocalDate,
        place: Place,
    ): Instant? = shita.time(calendarFor(date, place)).momentOfOccurrence

    /** So many seasonal [minutes] after the sunset of [date]; null where the sun does not set. */
    internal fun seasonalMinutesAfterSunset(
        minutes: Double,
        date: LocalDate,
        place: Place,
    ): Instant? = calendarFor(date, place).getZmanisBasedOffset(minutes.minutes / 1.hours)

    /** When the evening's sun is as far down as at the first dawn, 16.1°; null where it does not go so far. */
    internal fun dusk(
        date: LocalDate,
        place: Place,
    ): Instant? = calendarFor(date, place).tzais16Point1Degrees.momentOfOccurrence

    override fun hebrewDate(date: LocalDate): HebrewLocalDate = date.hebrewDate()

    override fun calendarDay(
        date: LocalDate,
        inIsrael: Boolean,
    ): CalendarDay = CalendarDay(JewishCalendar(date, inIsrael))

    private fun twilight(
        calendar: ComprehensiveZmanimCalendar,
        sunset: Instant?,
        rule: TwilightRule,
    ): Instant? =
        when (rule) {
            is TwilightRule.DegreesBelowHorizon -> {
                calendar.getSunsetOffsetByDegrees(AstronomicalCalendar.GEOMETRIC_ZENITH + rule.degrees)
            }

            is TwilightRule.MinutesAfterSunset -> {
                sunset?.plus(rule.minutes.minutes)
            }

            is TwilightRule.ByShita -> {
                rule.shita.time(calendar).momentOfOccurrence
            }
        }

    /**
     * The library's calendar of [date] at [place], with Ateret Torah's minutes there. At [meters] above the sea only its
     * own `sunrise` and `sunset` are seen from there.
     */
    internal fun calendarFor(
        date: LocalDate,
        place: Place,
        meters: Int = 0,
    ): ComprehensiveZmanimCalendar =
        ComprehensiveZmanimCalendar(
            place.geoLocation(meters),
            date,
        ).apply { if (place.inIsrael) ateretTorahSunsetOffset = ATERET_TORAH_MINUTES_IN_ISRAEL }
}

/** The place as the library has one, that many [meters] above the sea. */
internal fun Place.geoLocation(meters: Int = 0): GeoLocation =
    GeoLocation(label.orEmpty(), latitude, longitude, meters.toDouble(), timeZone)

/** The library's own are 40 minutes everywhere; its notes give these for Israel. */
private const val ATERET_TORAH_MINUTES_IN_ISRAEL = 25.0

/**
 * [number] in Hebrew letters, as Hebrew dates are written: 1 is א׳, 15 is ט״ו, 16 is ט״ז, and the year 5787 is
 * תשפ״ז (the thousands are left out, as usual). With [marks] false the geresh and gershayim are left out: טו.
 */
fun hebrewNumeral(
    number: Int,
    marks: Boolean = true,
): String {
    require(number > 0) { "Hebrew numerals start at 1, was $number" }
    return (if (marks) IN_HEBREW else WITHOUT_MARKS).formatHebrewNumber(number)
}

/** A [parsha]'s name as KosherKotlin has it, in English or [inHebrew]. */
fun parshaName(
    parsha: JewishCalendar.Parsha,
    inHebrew: Boolean,
): String = libraryText(inHebrew).formatParshah(parsha)

/** The name of [date]'s month as KosherKotlin has it, Adar I and II in a leap year, in English or [inHebrew]. */
fun monthName(
    date: HebrewLocalDate,
    inHebrew: Boolean,
): String = libraryText(inHebrew).formatMonth(JewishDate(date))

internal fun libraryText(inHebrew: Boolean): HebrewDateFormatter = if (inHebrew) IN_HEBREW else IN_ENGLISH

private val IN_ENGLISH = HebrewDateFormatter()
private val IN_HEBREW = HebrewDateFormatter().apply { isHebrewFormat = true }
private val WITHOUT_MARKS = HebrewDateFormatter().apply { isUseGershGershayim = false }
