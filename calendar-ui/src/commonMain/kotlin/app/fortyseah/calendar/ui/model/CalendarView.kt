package app.fortyseah.calendar.ui.model

import app.fortyseah.calendar.ui.res.Res
import app.fortyseah.calendar.ui.res.calendar_holidays_pictures
import app.fortyseah.calendar.ui.res.calendar_holidays_times
import app.fortyseah.calendar.ui.res.calendar_state_off
import app.fortyseah.store.PhoneSetting
import app.fortyseah.store.StoredSettings
import kotlinx.serialization.json.JsonPrimitive
import org.jetbrains.compose.resources.StringResource

/** What the calendar adds for holidays, in the order each tap of its candles goes; [key] is how it is kept. */
enum class HolidayLevel(
    val key: String,
    val stateName: StringResource,
) {
    OFF("off", Res.string.calendar_state_off),
    PICTURES("pictures", Res.string.calendar_holidays_pictures),

    /** The pictures, with candle lighting and when Shabbos or Yom Tov ends. */
    TIMES("times", Res.string.calendar_holidays_times),
    ;

    val next: HolidayLevel get() = entries[(ordinal + 1) % entries.size]

    companion object {
        /** The level kept as [key]; the pictures until she taps the candles. */
        fun of(key: String?): HolidayLevel = entries.firstOrNull { it.key == key } ?: PICTURES
    }
}

/**
 * What the calendar shows: Hebrew months or civil ones, the other calendar's dates beside them, and the [holidays] as
 * far as the candles were tapped; draw [holidaysShown] of them.
 */
data class CalendarView(
    val hebrew: Boolean = false,
    val otherDates: Boolean = false,
    val holidays: HolidayLevel = HolidayLevel.PICTURES,
) {
    /**
     * After a tap on the icon of the [hebrew] calendar or the civil one. The other calendar's cycles off, overlay, main
     * (the old main becomes the overlay); main's turns the overlay off.
     */
    fun calendarTapped(hebrew: Boolean): CalendarView =
        when {
            hebrew == this.hebrew -> copy(otherDates = false)
            otherDates -> copy(hebrew = hebrew)
            else -> copy(otherDates = true)
        }

    /** [holidays], without the times while the other calendar's dates show (ADR 0113). */
    val holidaysShown: HolidayLevel get() = if (otherDates) minOf(holidays, HolidayLevel.PICTURES) else holidays

    /** After a tap on the candles: the next level, and from the last to off; the times put the other dates away. */
    fun holidaysTapped(): CalendarView {
        val next = holidaysShown.next
        return copy(holidays = next, otherDates = otherDates && next != HolidayLevel.TIMES)
    }
}

/** What the calendar keeps on this phone. A released key never changes, or what she chose is lost. */
enum class CalendarViewSetting(
    override val key: String,
) : PhoneSetting {
    /** Hebrew months, not civil ones. */
    HEBREW("calendar-hebrew"),

    /** Each square shows the other calendar's date too. */
    OTHER_DATES("calendar-other-dates"),

    /** What it adds for holidays, as a [HolidayLevel]'s key. */
    HOLIDAYS("calendar-holidays"),
}

/** What the calendar shows on this phone, as kept; only what changed is written. */
var StoredSettings.calendarView: CalendarView
    get() =
        CalendarView(
            hebrew = isOn(CalendarViewSetting.HEBREW),
            otherDates = isOn(CalendarViewSetting.OTHER_DATES),
            holidays = HolidayLevel.of(text(CalendarViewSetting.HOLIDAYS)),
        )
    set(view) = putAll(view.rows() - calendarView.rows())

/** This view as its rows, each setting with its value. */
private fun CalendarView.rows(): Set<Pair<CalendarViewSetting, JsonPrimitive>> =
    setOf(
        CalendarViewSetting.HEBREW to JsonPrimitive(hebrew),
        CalendarViewSetting.OTHER_DATES to JsonPrimitive(otherDates),
        CalendarViewSetting.HOLIDAYS to JsonPrimitive(holidays.key),
    )
