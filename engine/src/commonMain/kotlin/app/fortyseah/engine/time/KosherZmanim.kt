package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import com.kdroid.gematria.converter.toHebrewNumeral
import io.github.kdroidfilter.kosherkotlin.AstronomicalCalendar
import io.github.kdroidfilter.kosherkotlin.ZmanimCalendar
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import io.github.kdroidfilter.kosherkotlin.util.GeoLocation
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * [Zmanim] backed by KosherKotlin, the Kotlin Multiplatform port of KosherJava. This is the only file in the
 * engine that imports KosherKotlin. Stateless and safe to share: every call builds its own calendar objects.
 *
 * It uses KosherKotlin's plain `ZmanimCalendar`: building a `ComplexZmanimCalendar` costs about a thousand
 * times more, and every time needed here is available without it.
 */
class KosherZmanim(
    private val rules: TimeRules = TimeRules(),
) : Zmanim {
    override fun day(
        date: LocalDate,
        place: Place,
    ): DayZmanim {
        val calendar = calendarFor(date, place)
        val seaLevelSunset = calendar.seaLevelSunset
        val sunrise = if (rules.useElevation) calendar.sunrise else calendar.seaLevelSunrise
        val sunset = if (rules.useElevation) calendar.sunset else seaLevelSunset
        return DayZmanim(
            date = date,
            dawn = calendar.getSunriseOffsetByDegrees(AstronomicalCalendar.GEOMETRIC_ZENITH + DAWN_DEGREES),
            sunrise = sunrise,
            midday = calendar.sunTransit,
            sunset = sunset,
            nightfall = twilight(calendar, sunset, rules.nightfall),
            candleLighting = seaLevelSunset?.minus(rules.candleLightingMinutes.minutes),
            havdalah = twilight(calendar, sunset, rules.havdalah),
        )
    }

    override fun hebrewDate(date: LocalDate): HebrewDate = JewishCalendar(date).toHebrewDate()

    /** The Torah reading on [date], when it is a Shabbos with one (not a Yom Tov), else null. */
    fun parsha(
        date: LocalDate,
        inIsrael: Boolean,
    ): Parsha? {
        val reading = JewishCalendar(date, inIsrael).parshah
        if (reading == JewishCalendar.Parsha.NONE) return null
        return Parsha.entries.firstOrNull { it.name == reading.name }
    }

    override fun calendarDay(
        date: LocalDate,
        inIsrael: Boolean,
    ): CalendarDay {
        val jewish = JewishCalendar(date, inIsrael)
        return CalendarDay(
            date = date,
            hebrewDate = jewish.toHebrewDate(),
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
                place.elevationMeters,
                place.timeZone,
            )
        return ZmanimCalendar(location).apply {
            isUseElevation = rules.useElevation
            candleLightingOffset = rules.candleLightingMinutes.toDouble()
            // Midday, so the date is the same in every time zone and on both sides of a DST change.
            localDateTime = LocalDateTime(date, LocalTime(12, 0))
        }
    }

    private fun JewishCalendar.toHebrewDate(): HebrewDate =
        HebrewDate(
            year = jewishYear.toInt(),
            month = HebrewMonth.of(jewishMonth.value),
            day = jewishDayOfMonth,
            isLeapYear = isJewishLeapYear,
            monthLength = daysInJewishMonth,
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

    private companion object {
        /** Alos hashachar at 16.1 degrees, the common default for 72 minutes in Jerusalem at the equinox. */
        const val DAWN_DEGREES = 16.1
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
    val short = if (number % 1000 == 0) number else number % 1000
    return short.toHebrewNumeral(marks)
}
