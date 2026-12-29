package app.fortyseah.zmanim

import app.fortyseah.places.Place
import io.github.jewnix.limudim.DailyRambam3Event
import io.github.jewnix.limudim.DailyRambamEvent
import io.github.jewnix.limudim.DirshuAmudYomiEvent
import io.github.jewnix.limudim.Locale
import io.github.jewnix.limudim.MishnaYomiEvent
import io.github.jewnix.limudim.MishnaYomiIndex
import io.github.jewnix.limudim.dailyRambam1
import io.github.jewnix.limudim.dailyRambam3
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.TefilaRules
import kotlinx.datetime.DateTimeUnit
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
    /** Not by that rule, as the sun stays above it or it is dark all day: a shallower dawn it reaches, or null. */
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

    val isErevPesach: Boolean get() = holiday == JewishCalendar.EREV_PESACH

    /** A public fast, Yom Kippur among them; not the fast of the firstborn. */
    val isFast: Boolean get() = jewish.isTaanis

    /** Which day of Chanukah it is, whose candle was lit the night before, else null. */
    val dayOfChanukah: Int? get() = jewish.dayOfChanukah.takeIf { it > 0 }

    /** The day's place in the Omer, counted the night before, else null. */
    val omer: Omer? get() = jewish.dayOfOmer.takeIf { it > 0 }?.let(::Omer)

    val isRoshChodesh: Boolean get() = jewish.isRoshChodesh

    val isShabbosMevorchim: Boolean get() = jewish.isShabbosMevorchim

    /**
     * The molad of the coming month, as it is announced on Shabbos Mevorchim: its date in Yerushalayim, with the
     * `moladHours` from 12 AM there, `moladMinutes` and `moladChalakim`.
     */
    val comingMolad: JewishDate get() = jewish.copy().plusMonths(1).molad

    /** Vesein Tal Umatar is first said tonight, at Maariv. */
    val isVeseinTalUmatarStartingTonight: Boolean get() = TefilaRules().isVeseinTalUmatarStartingTonight(jewish)

    /** The Torah reading, on a Shabbos with one (not a Yom Tov), else null. */
    val parsha: JewishCalendar.Parsha? get() = jewish.parshah.takeIf { it != JewishCalendar.Parsha.NONE }

    /** The parsha of the Shabbos to come, or of the first after it that has one. */
    val comingParsha: JewishCalendar.Parsha get() = jewish.upcomingParshah

    /** The day's holiday or fast and its Rosh Chodesh, by KosherKotlin's names, in English or [inHebrew]. */
    fun names(inHebrew: Boolean): List<String> {
        val text = libraryText(inHebrew)
        return listOf(text.formatYomTov(jewish), text.formatRoshChodesh(jewish)).filter(String::isNotEmpty)
    }

    /**
     * The day's piece of the [limud], in English or [inHebrew]; null before its cycle began. The dapim are KosherKotlin's,
     * which says "No Daf Today" of the Yerushalmi on Yom Kippur and Tisha B'Av; the rest are limudim's (ADR 0154).
     */
    fun reading(
        limud: Limud,
        inHebrew: Boolean,
    ): String? {
        val locale = if (inHebrew) Locale.HE else Locale.ASHKENAZI
        return validOrNull {
            when (limud) {
                Limud.DAF_YOMI_BAVLI -> jewish.dafYomiBavli?.let(libraryText(inHebrew)::formatDafYomiBavli)
                Limud.DAF_YOMI_YERUSHALMI -> libraryText(inHebrew).formatDafYomiYerushalmi(jewish.dafYomiYerushalmi)
                Limud.AMUD_YOMI -> DirshuAmudYomiEvent(date).renderBrief(locale)
                Limud.MISHNA_YOMIS -> MishnaYomiEvent(date, MISHNAYOS.lookup(date)).render(locale)
                Limud.RAMBAM_ONE_PEREK -> DailyRambamEvent(date, dailyRambam1(date)).render(locale)
                Limud.RAMBAM_THREE_PERAKIM -> DailyRambam3Event(date, dailyRambam3(date)).render(locale)
            }
        }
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

/** A [day] of the Omer, 1 to 49, and the whole [weeks] and the [days] over them that it is counted by too. */
data class Omer(
    val day: Int,
) {
    val weeks: Int get() = day / DateTimeUnit.WEEK.days

    val days: Int get() = day % DateTimeUnit.WEEK.days
}

/** The whole Mishna by its days, made once and only for who learns it. */
private val MISHNAYOS by lazy { MishnaYomiIndex() }
