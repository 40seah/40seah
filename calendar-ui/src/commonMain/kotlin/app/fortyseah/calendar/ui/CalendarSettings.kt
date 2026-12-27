package app.fortyseah.calendar.ui

import androidx.compose.runtime.Composable
import app.fortyseah.calendar.ui.model.CalendarView
import app.fortyseah.calendar.ui.res.Res
import app.fortyseah.calendar.ui.res.calendar_civil
import app.fortyseah.calendar.ui.res.calendar_hebrew
import app.fortyseah.calendar.ui.res.calendar_other_dates
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.SwitchCard
import org.jetbrains.compose.resources.stringResource

/** The Calendar card: civil or Hebrew months, and whether each square also shows the other calendar's date. */
@Composable
fun CalendarChoices(
    view: CalendarView,
    onView: (change: (CalendarView) -> CalendarView) -> Unit,
) {
    Choices(listOf(false, true), view.hebrew, { calendarName(it) }, onPick = { hebrew ->
        onView { it.copy(hebrew = hebrew) }
    })
    SwitchCard(
        stringResource(Res.string.calendar_other_dates),
        view.otherDates,
        { on -> onView { it.copy(otherDates = on) } },
    )
}

/** The name of the [hebrew] calendar, or the civil one. */
@Composable
fun calendarName(hebrew: Boolean): String =
    stringResource(if (hebrew) Res.string.calendar_hebrew else Res.string.calendar_civil)
