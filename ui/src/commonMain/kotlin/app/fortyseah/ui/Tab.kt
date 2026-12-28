package app.fortyseah.ui

import app.fortyseah.calendar.ui.res.tab_calendar
import app.fortyseah.design.parts.FrameTab
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.shell.res.tab_settings
import app.fortyseah.ui.res.Res
import app.fortyseah.zmanim.ui.res.tab_zmanim
import org.jetbrains.compose.resources.StringResource
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.shell.res.Res as ShellRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The four tabs of the app's frame, in order. The spec allows no other top-level navigation. */
enum class Tab(
    override val label: StringResource,
    override val icon: LineIcon,
) : FrameTab {
    Today(DesignRes.string.tab_today, LineIcon.TODAY),
    Calendar(CalendarRes.string.tab_calendar, LineIcon.CALENDAR),
    Zmanim(ZmanimRes.string.tab_zmanim, LineIcon.CLOCK),
    Settings(ShellRes.string.tab_settings, LineIcon.SETTINGS),
}
