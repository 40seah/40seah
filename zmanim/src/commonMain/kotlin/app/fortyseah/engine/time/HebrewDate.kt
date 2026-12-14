package app.fortyseah.engine.time

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishDate
import kotlinx.datetime.LocalDate

/** The days in this date's month that year: 29 or 30. */
val HebrewLocalDate.monthLength: Int get() = month.getNumDaysInMonthForYear(year)

/** The Hebrew date whose daytime falls on this civil day. */
fun LocalDate.hebrewDate(): HebrewLocalDate = JewishDate(this).hebrewLocalDate
