package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Zmanim and the Hebrew calendar. The only door to the zmanim library, so the library can be swapped
 * or forked without touching the rest of the engine.
 *
 * A time is null when the sun does not reach that position on that date at that place (far north or south).
 * [HalachicClock] decides what to do then.
 */
interface Zmanim {
    /** The times of the civil [date] at [place], in the place's time zone. */
    fun day(
        date: LocalDate,
        place: Place,
    ): DayZmanim

    /** The Hebrew date whose daytime falls on the civil [date]. */
    fun hebrewDate(date: LocalDate): HebrewDate

    /** Shabbos, Yom Tov and fast days on the civil [date]. */
    fun calendarDay(
        date: LocalDate,
        inIsrael: Boolean,
    ): CalendarDay
}

/** The times of one civil day at one place. */
data class DayZmanim(
    val date: LocalDate,
    /** Alos hashachar, the sun 16.1 degrees below the horizon before sunrise. */
    val dawn: Instant?,
    val sunrise: Instant?,
    /** Chatzos: the sun's transit, midway between sunrise and sunset. */
    val midday: Instant?,
    val sunset: Instant?,
    /** By [TimeRules.nightfall]. */
    val nightfall: Instant?,
    /** By [TimeRules.candleLightingMinutes] before sea-level sunset; given for every day. */
    val candleLighting: Instant?,
    /** By [TimeRules.havdalah]; given for every day. */
    val havdalah: Instant?,
)

/** Yom Tov days on which melacha is forbidden. */
enum class YomTov {
    ROSH_HASHANA,
    YOM_KIPPUR,
    SUCCOS,
    SHEMINI_ATZERES,
    SIMCHAS_TORAH,
    PESACH,
    SHAVUOS,
}

/** What kind of day a civil date is, by its daytime. */
data class CalendarDay(
    val date: LocalDate,
    val hebrewDate: HebrewDate,
    /** A Yom Tov on which melacha is forbidden, or null. Chol hamoed is null. */
    val yomTov: YomTov?,
    val isTishaBav: Boolean,
) {
    val isShabbos: Boolean get() = date.dayOfWeek == DayOfWeek.SATURDAY

    /** Shabbos or Yom Tov: melacha is forbidden. */
    val isRestDay: Boolean get() = isShabbos || yomTov != null

    val isYomKippur: Boolean get() = yomTov == YomTov.YOM_KIPPUR
}
