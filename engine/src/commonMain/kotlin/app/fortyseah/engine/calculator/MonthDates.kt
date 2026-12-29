package app.fortyseah.engine.calculator

import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.dayNumbered
import app.fortyseah.zmanim.hebrewMonthDays
import app.fortyseah.zmanim.monthLength
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate

/** The same day of the Hebrew month in the months after a date. */
internal class MonthDates(
    private val clock: HalachicClock,
) {
    /** The first day of the Hebrew month after the one containing [date]. */
    private fun nextMonthStart(date: LocalDate): LocalDate = hebrewMonthDays(date).endInclusive.plusDays(1)

    /** Day [day] of the Hebrew month that starts on [first], or null when the month is too short to have it. */
    private fun dayOfMonth(
        first: LocalDate,
        day: Int,
    ): LocalDate? = first.dayNumbered(day).takeIf { day <= clock.hebrewDate(first).monthLength }

    /** The same Hebrew date as [date] a month later, or null when that month is too short to have it. */
    fun dateNextMonth(date: LocalDate): LocalDate? = dayOfMonth(nextMonthStart(date), clock.hebrewDate(date).dayOfMonth)

    /** The 29th and the 1st after it, around the 30th that the month after [date] lacks. */
    fun aroundMissingDate(date: LocalDate): List<LocalDate> {
        val following = nextMonthStart(nextMonthStart(date))
        return listOf(following.plusDays(-1), following)
    }

    /**
     * The same day of the Hebrew month as [date] in the next month that has it. It always ends: Tishrei, Shevat,
     * Nissan, Sivan and Av have 30 days, so no more than three months of 29 days come in a row.
     */
    fun nextMonthDate(date: LocalDate): LocalDate = sameDayInMonthsAfter(date).filterNotNull().first()

    /** [nextMonthDate] for a dilug of the date, kept to [DILUG_MONTHS_SEARCHED] months as before ADR 0076. */
    fun dilugMonthDate(date: LocalDate): LocalDate? =
        sameDayInMonthsAfter(date).take(DILUG_MONTHS_SEARCHED).filterNotNull().firstOrNull()

    /**
     * The days of the Rosh Chodesh after the one [date] is on: the 30th, where the month has one, and the 1st. Null when
     * [date] is not on one. KosherKotlin's own leaves out 1 Tishrei, which is Rosh Hashana.
     */
    fun nextRoshChodesh(date: LocalDate): List<LocalDate>? {
        val first =
            when (clock.hebrewDate(date).dayOfMonth) {
                1 -> date
                THIRTIETH -> nextMonthStart(date)
                else -> return null
            }
        return listOfNotNull(dayOfMonth(first, THIRTIETH), nextMonthStart(first))
    }

    /** The same day of the Hebrew month as [date] in each month after it, without end; null where a month lacks it. */
    fun sameDayInMonthsAfter(date: LocalDate): Sequence<LocalDate?> {
        val day = clock.hebrewDate(date).dayOfMonth
        return generateSequence(nextMonthStart(date), ::nextMonthStart).map { dayOfMonth(it, day) }
    }

    /** [date], then the same day in each next month that has it, by [nextMonthDate], without end. */
    fun monthDates(date: LocalDate): Sequence<LocalDate> = generateSequence(date, ::nextMonthDate)

    private companion object {
        /** The day of a full month that is the first of two of Rosh Chodesh. */
        const val THIRTIETH = 30

        /** The months a dilug of the date looks ahead: a stand-in, until it takes the very next month (ADR 0076). */
        const val DILUG_MONTHS_SEARCHED = 3
    }
}
