package app.fortyseah.calendar.ui.model

import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.startingClock
import kotlinx.datetime.LocalDate

/** The month running over [days] in Brooklyn, by the starting rules, of an app that adds nothing to a day. */
internal fun plainGrid(
    days: ClosedRange<LocalDate>,
    today: LocalDate,
): MonthGrid<Unit> =
    spanGrid(
        days,
        today,
        { startingClock.calendarDay(it, brooklyn) },
        { startingClock.restTimeOn(it, brooklyn) },
        own = {},
    )
