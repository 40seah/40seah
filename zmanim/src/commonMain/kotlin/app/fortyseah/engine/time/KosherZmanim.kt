package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import io.github.kdroidfilter.kosherkotlin.AstronomicalCalendar
import io.github.kdroidfilter.kosherkotlin.ComprehensiveZmanimCalendar
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewDateFormatter
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import io.github.kdroidfilter.kosherkotlin.util.GeoLocation
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** [Zmanim] from KosherKotlin. */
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
        return DayZmanim(
            date = date,
            dawn = dawn.first,
            dawnIsFallback = dawn.second,
            sunrise = calendar.seaLevelSunrise,
            sunset = sunset,
            nightfall = twilight(calendar, sunset, rules.nightfall),
            // candleLightingOffset (set in calendarFor) before sea-level sunset, but never before plag hamincha.
            candleLighting = calendar.candleLighting.momentOfOccurrence,
        )
    }

    /**
     * Dawn by [TimeRules.dawn], and whether the sun stays above it: then the shallower dawn it reaches, if any, and the
     * clock takes the earlier of that and the fallback minutes ([HalachicClock.boundaries]).
     */
    private fun dawn(calendar: ComprehensiveZmanimCalendar): Pair<Instant?, Boolean> {
        val dawn = rules.dawn
        dawn.at(calendar)?.let { return it to false }
        // The entries are declared deepest first, so the shallower dawns are those after it.
        return Dawn.entries.drop(dawn.ordinal + 1).firstNotNullOfOrNull { it.at(calendar) } to true
    }

    /** The luach times of [date] at [place], one for each of the [chosen] shitos, in the catalog's order. */
    fun luach(
        date: LocalDate,
        place: Place,
        chosen: Map<LuachZman, List<Shita>>,
    ): List<LuachTime> {
        val calendar = calendarFor(date, place)
        return LuachZman.entries.flatMap { zman ->
            chosen[zman].orEmpty().map { shita ->
                LuachTime(zman, shita, shita.time(calendar).momentOfOccurrence)
            }
        }
    }

    override fun hebrewDate(date: LocalDate): HebrewLocalDate = date.hebrewDate()

    /** The Torah reading on [date], when it is a Shabbos with one (not a Yom Tov), else null. */
    fun parsha(
        date: LocalDate,
        inIsrael: Boolean,
    ): JewishCalendar.Parsha? = JewishCalendar(date, inIsrael).parshah.takeIf { it != JewishCalendar.Parsha.NONE }

    override fun calendarDay(
        date: LocalDate,
        inIsrael: Boolean,
    ): CalendarDay {
        val jewish = JewishCalendar(date, inIsrael)
        return CalendarDay(
            date = date,
            hebrewDate = jewish.hebrewLocalDate,
            yomTov = jewish.yomTovOrNull(),
            isTishaBav = jewish.isTishaBav,
        )
    }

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
        }

    private fun calendarFor(
        date: LocalDate,
        place: Place,
    ): ComprehensiveZmanimCalendar =
        ComprehensiveZmanimCalendar(
            GeoLocation(place.label.orEmpty(), place.latitude, place.longitude, 0.0, place.timeZone),
            date,
            candleLightingOffset = rules.candleLightingMinutes.toDouble(),
        )

    private fun JewishCalendar.yomTovOrNull(): YomTov? =
        when (yomTovIndex) {
            JewishCalendar.ROSH_HASHANA -> YomTov.ROSH_HASHANA
            JewishCalendar.YOM_KIPPUR -> YomTov.YOM_KIPPUR
            JewishCalendar.SUCCOS -> YomTov.SUCCOS
            JewishCalendar.SHEMINI_ATZERES -> YomTov.SHEMINI_ATZERES
            JewishCalendar.SIMCHAS_TORAH -> YomTov.SIMCHAS_TORAH
            JewishCalendar.PESACH -> YomTov.PESACH
            JewishCalendar.SHAVUOS -> YomTov.SHAVUOS
            else -> null
        }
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
    return (if (marks) WITH_MARKS else WITHOUT_MARKS).formatHebrewNumber(number)
}

private val WITH_MARKS = HebrewDateFormatter()
private val WITHOUT_MARKS = HebrewDateFormatter().apply { isUseGershGershayim = false }
