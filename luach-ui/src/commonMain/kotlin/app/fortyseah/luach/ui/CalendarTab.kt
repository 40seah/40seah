package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.fortyseah.calendar.ui.CalendarScreen
import app.fortyseah.calendar.ui.DayFrame
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.Section
import app.fortyseah.luach.ui.text.sunLine
import app.fortyseah.places.Place
import app.fortyseah.shell.rememberHint
import app.fortyseah.zmanim.plusDays
import kotlin.time.Instant

/** The Luach tab: the month, and the card of a day tapped in it, with that day's times at [place]. */
@Composable
internal fun CalendarTab(
    model: LuachModel,
    place: Place,
    now: Instant,
    modifier: Modifier,
) {
    val today = place.dateOf(now)
    CalendarScreen(
        today = today,
        selected = model.luachDay,
        revision = model.revision to place,
        month = { model.month(it, today, place) },
        onSelect = { model.luachDay = it },
        modifier = modifier,
        view = remember(model.revision) { model.calendarView() },
        onView = model::changeCalendarView,
        onStripHinted = model.rememberHint { model.hint(LuachSetting.CALENDAR_STRIP_HINTED) },
    )
    val date = model.luachDay ?: return
    val day = remember(date, place, model.revision) { model.zmanim(date, place) }
    BottomSheet({ model.luachDay = null }) {
        DayFrame(
            day.calendarDay,
            onMove = { model.luachDay = date.plusDays(it) },
            status = sunLine(day),
            button = {},
        ) { Section(null) { day.rows.forEach { DayRow(day, it) } } }
    }
}
