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
        val nightfall = sunset?.let { twilight(calendar, it, rules.nightfall) }
        return DayZmanim(
            date = date,
            dawn = dawn.first,
            dawnIsFallback = dawn.second,
            sunrise = calendar.seaLevelSunrise,
            sunset = sunset,
            nightfall = nightfall,
            havdalah =
                nightfall?.let {
                    twilight(calendar, sunset, rules.havdalah ?: rules.nightfall)?.coerceAtLeast(it)
                },
            candleLighting = sunset?.let(rules::candleLighting),
        )
    }

    /**
     * Dawn by [TimeRules.dawn], and whether the sun stays above it: then 16.1°, if it gets there, and the clock takes
     * the earlier of that and the fallback minutes ([HalachicClock.boundaries]).
     */
    private fun dawn(calendar: ComprehensiveZmanimCalendar): Pair<Instant?, Boolean> {
        val dawn = rules.dawn
        dawn.at(calendar)?.let { return it to false }
        return Dawn.DEGREES_16_1.at(calendar) to true
    }

    /**
     * The luach times of [date] at [place], one for each of the [chosen] shitos, in the catalog's order. One that comes
     * on some days only is left out on the others.
     */
    fun luach(
        date: LocalDate,
        place: Place,
        chosen: Map<LuachZman, List<Shita>>,
    ): List<LuachTime> {
        val calendar = calendarFor(date, place)
        val day = day(date, place)
        return LuachZman.entries
            .flatMap { zman ->
                chosen[zman].orEmpty().map { shita ->
                    LuachTime(zman, shita, shita.on(calendar, day.dawn, day.nightfall))
                }
            }.filterNot { it.zman.occasional && it.exact == null }
    }

    override fun hebrewDate(date: LocalDate): HebrewLocalDate = date.hebrewDate()

    override fun calendarDay(
        date: LocalDate,
        inIsrael: Boolean,
    ): CalendarDay = CalendarDay(JewishCalendar(date, inIsrael))

    private fun twilight(
        calendar: ComprehensiveZmanimCalendar,
        sunset: Instant,
        rule: TwilightRule,
    ): Instant? =
        when (rule) {
            is TwilightRule.DegreesBelowHorizon -> {
                calendar.getSunsetOffsetByDegrees(AstronomicalCalendar.GEOMETRIC_ZENITH + rule.degrees)
            }

            is TwilightRule.MinutesAfterSunset -> {
                sunset + rule.minutes.minutes
            }
        }

    private fun calendarFor(
        date: LocalDate,
        place: Place,
    ): ComprehensiveZmanimCalendar =
        ComprehensiveZmanimCalendar(
            GeoLocation(place.label.orEmpty(), place.latitude, place.longitude, 0.0, place.timeZone),
            date,
        )
}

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
