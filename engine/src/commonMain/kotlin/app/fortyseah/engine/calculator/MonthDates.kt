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

    /** How many days later in its month than [date] is [next], or null when it is not in the very next month. */
    fun stepBetween(
        date: LocalDate,
        next: LocalDate,
    ): Int? {
        if (next !in hebrewMonthDays(nextMonthStart(date))) return null
        return clock.hebrewDate(next).dayOfMonth - clock.hebrewDate(date).dayOfMonth
    }

    /**
     * The day a dilug of [step] days a month comes to after [date], in the very next month. Past that month's end it
     * counts on from its last day, and back from its first: after 29 Sivan 1 Av, after 1 Tammuz 29 Tammuz (BB 29:5).
     */
    fun stepped(
        date: LocalDate,
        step: Int,
    ): LocalDate {
        val first = nextMonthStart(date)
        val day = clock.hebrewDate(date).dayOfMonth
        return first.dayNumbered(step + if (step > 0) minOf(day, clock.hebrewDate(first).monthLength) else day)
    }

    /** Whether a dilug of [step] days goes out of the month after [date], past its end or before its first day. */
    fun stepsOutOfTheMonth(
        date: LocalDate,
        step: Int,
    ): Boolean = stepBetween(date, stepped(date, step)) == null

    /** Whether a dilug of [step] days came to the end of the month on [date]: its last day, or going back its 1st. */
    fun stepsToTheEnd(
        date: LocalDate,
        step: Int,
    ): Boolean = stepsOutOfTheMonth(date, step) || (step > 0 && date == hebrewMonthDays(date).endInclusive)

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
    }
}
