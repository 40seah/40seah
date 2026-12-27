package app.fortyseah.zmanim

import app.fortyseah.places.Place
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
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
    /** By [TimeRules.nightfall]. */
    val nightfall: Instant?,
    /** When Shabbos or Yom Tov would end, by [TimeRules.havdalah]; given for every day. */
    val havdalah: Instant?,
    /** By [TimeRules.candleLighting]; given for every day. */
    val candleLighting: Instant?,
) {
    init {
        require(dawn != null || dawnIsFallback) { "A missing dawn is a fallback" }
    }
}

/** What kind of day a civil date is, by its daytime: KosherKotlin's own [jewish] day, in its place (ADR 0109). */
data class CalendarDay(
    private val jewish: JewishCalendar,
) {
    val date: LocalDate = jewish.gregorianLocalDate

    val hebrewDate: HebrewLocalDate = jewish.hebrewLocalDate

    /** KosherKotlin's number for the day's holiday or fast, such as [JewishCalendar.PESACH]. */
    val holiday: Int = jewish.yomTovIndex

    /** Yom Tov, on which melacha is forbidden; not chol hamoed. */
    val isYomTov: Boolean = jewish.isYomTovAssurBemelacha

    val isShabbos: Boolean get() = date.dayOfWeek == DayOfWeek.SATURDAY

    /** Shabbos or Yom Tov: melacha is forbidden. */
    val isRestDay: Boolean get() = jewish.isAssurBemelacha

    val isYomKippur: Boolean get() = jewish.isYomKippur

    val isTishaBav: Boolean get() = jewish.isTishaBav

    /** The Torah reading, on a Shabbos with one (not a Yom Tov), else null. */
    val parsha: JewishCalendar.Parsha? get() = jewish.parshah.takeIf { it != JewishCalendar.Parsha.NONE }

    /** The day's holiday or fast and its Rosh Chodesh, by KosherKotlin's names, in English or [inHebrew]. */
    fun names(inHebrew: Boolean): List<String> {
        val text = libraryText(inHebrew)
        return listOf(text.formatYomTov(jewish), text.formatRoshChodesh(jewish)).filter(String::isNotEmpty)
    }

    /**
     * Whether candles are lit today before sunset: on a weekday, or on Yom Tov before Shabbos. After Shabbos, or from
     * one day of Yom Tov into the next, they are lit after nightfall, which KosherKotlin does not tell apart.
     */
    internal val lightsCandlesBeforeSunset: Boolean
        get() = jewish.hasCandleLighting && (!isRestDay || date.dayOfWeek == DayOfWeek.FRIDAY)

    /** Whether Shabbos or Yom Tov ends tonight, with havdalah, before a weekday. */
    internal val endsTonight: Boolean get() = jewish.isTonightMutarBemelacha

    /** Tisha B'Av put off from Shabbos to Sunday, the 10th of Av. */
    val isTishaBavPutOff: Boolean get() = isTishaBav && hebrewDate.dayOfMonth == PUT_OFF_DAY

    private companion object {
        const val PUT_OFF_DAY = 10
    }
}
