package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import com.kdroid.gematria.converter.toHebrewNumeral
import io.github.kdroidfilter.kosherkotlin.AstronomicalCalendar
import io.github.kdroidfilter.kosherkotlin.ZmanimCalendar
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import io.github.kdroidfilter.kosherkotlin.util.GeoLocation
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** [Zmanim] from KosherKotlin, on the plain `ZmanimCalendar`: a `ComplexZmanimCalendar` costs ~1000x more to build. */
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
            // KosherKotlin subtracts candleLightingOffset (set in calendarFor) from sea-level sunset.
            candleLighting = calendar.candleLighting.momentOfOccurrence,
        )
    }

    /**
     * Dawn by [TimeRules.dawn], and whether it is a fallback: where the sun never gets so low but reaches a shallower
     * dawn, the earlier of that and sunrise less [Dawn.fallbackMinutes]; where it reaches neither, null.
     */
    private fun dawn(calendar: ZmanimCalendar): Pair<Instant?, Boolean> {
        fun at(dawn: Dawn) = calendar.getSunriseOffsetByDegrees(AstronomicalCalendar.GEOMETRIC_ZENITH + dawn.degrees)
        val dawn = rules.dawn
        at(dawn)?.let { return it to false }
        val shallower =
            Dawn.entries.filter { it.degrees < dawn.degrees }.firstNotNullOfOrNull(::at) ?: return null to true
        val minutes = calendar.seaLevelSunrise?.minus(dawn.fallbackMinutes.minutes) ?: return shallower to true
        return minOf(shallower, minutes) to true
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
        calendar: ZmanimCalendar,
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
    ): ZmanimCalendar {
        val location =
            GeoLocation(
                place.label ?: "",
                place.latitude,
                place.longitude,
                0.0,
                place.timeZone,
            )
        return ZmanimCalendar(location).apply {
            candleLightingOffset = rules.candleLightingMinutes.toDouble()
            // Midday, so the date is the same in every time zone and on both sides of a DST change.
            localDateTime = LocalDateTime(date, NOON)
        }
    }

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
    // The library writes the thousands too (ה׳תשפ״ז). A round thousand keeps them: it has nothing else to write.
    val short = if (number % THOUSAND == 0) number else number % THOUSAND
    return short.toHebrewNumeral(marks)
}

private val NOON = LocalTime(12, 0)

private const val THOUSAND = 1000
