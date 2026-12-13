package app.fortyseah.engine.time

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** The civil date [days] after this one, or before it when [days] is negative. */
fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
