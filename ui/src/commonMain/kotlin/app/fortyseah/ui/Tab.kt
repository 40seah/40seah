package app.fortyseah.ui

import app.fortyseah.design.res.tab_today
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.tab_calendar
import app.fortyseah.ui.res.tab_settings
import app.fortyseah.ui.res.tab_zmanim
import app.fortyseah.ui.theme.LineIcon
import org.jetbrains.compose.resources.StringResource
import app.fortyseah.design.res.Res as DesignRes

/** The four tabs of the bottom bar, in order. The spec allows no other top-level navigation. */
enum class Tab(
    val label: StringResource,
    val icon: LineIcon,
) {
    Today(DesignRes.string.tab_today, LineIcon.TODAY),
    Calendar(Res.string.tab_calendar, LineIcon.CALENDAR),
    Zmanim(Res.string.tab_zmanim, LineIcon.CLOCK),
    Settings(Res.string.tab_settings, LineIcon.SETTINGS),
}
