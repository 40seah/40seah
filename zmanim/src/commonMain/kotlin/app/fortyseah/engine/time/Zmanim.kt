package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Zmanim and the Hebrew calendar. A time is null where the sun never reaches that position that day. */
interface Zmanim {
    /** The times of the civil [date] at [place], in the place's time zone. */
    fun day(
        date: LocalDate,
        place: Place,
    ): DayZmanim

    /** The Hebrew date whose daytime falls on the civil [date]. */
    fun hebrewDate(date: LocalDate): HebrewLocalDate

    /** Shabbos, Yom Tov and fast days on the civil [date]. */
    fun calendarDay(
        date: LocalDate,
        inIsrael: Boolean,
    ): CalendarDay
}

/** The times the calendar counts by, on one civil day at one place; the others are [LuachZman]s. */
data class DayZmanim(
    val date: LocalDate,
    /** Dawn by [TimeRules.dawn], for the rules that count from it. */
    val dawn: Instant?,
    /** The sun stays above that dawn's depression: [dawn] is a shallower one it reaches, or null. */
    val dawnIsFallback: Boolean,
    val sunrise: Instant?,
    val sunset: Instant?,
    /** By [TimeRules.nightfall]; also the end of Shabbos and Yom Tov. */
    val nightfall: Instant?,
    /** By [TimeRules.candleLightingMinutes] before sea-level sunset, or plag hamincha if later; given for every day. */
    val candleLighting: Instant?,
) {
    init {
        require(dawn != null || dawnIsFallback) { "A missing dawn is a fallback" }
    }
}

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
    val hebrewDate: HebrewLocalDate,
    /** A Yom Tov on which melacha is forbidden, or null. Chol hamoed is null. */
    val yomTov: YomTov?,
    val isTishaBav: Boolean,
) {
    val isShabbos: Boolean get() = date.dayOfWeek == DayOfWeek.SATURDAY

    /** Shabbos or Yom Tov: melacha is forbidden. */
    val isRestDay: Boolean get() = isShabbos || yomTov != null

    val isYomKippur: Boolean get() = yomTov == YomTov.YOM_KIPPUR

    /**
     * Whether candles for [next] are lit today before sunset: on a weekday, or on Yom Tov before Shabbos. After
     * Shabbos, or from one day of Yom Tov into the next, they are lit after nightfall.
     */
    internal fun lightsCandlesBefore(next: CalendarDay): Boolean = next.isRestDay && (!isRestDay || next.isShabbos)

    /** Whether Shabbos or Yom Tov ends tonight, with havdalah, before [next], a weekday. */
    internal fun endsBefore(next: CalendarDay): Boolean = isRestDay && !next.isRestDay

    /** Tisha B'Av put off from Shabbos to Sunday, the 10th of Av. */
    val isTishaBavPutOff: Boolean get() = isTishaBav && hebrewDate.dayOfMonth == PUT_OFF_DAY

    private companion object {
        const val PUT_OFF_DAY = 10
    }
}
