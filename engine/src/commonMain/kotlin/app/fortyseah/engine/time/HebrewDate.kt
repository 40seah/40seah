package app.fortyseah.engine.time

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate

/** The days in this date's month that year: 29 or 30. */
val HebrewLocalDate.monthLength: Int get() = month.getNumDaysInMonthForYear(year)
