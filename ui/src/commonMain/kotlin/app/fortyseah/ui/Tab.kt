package app.fortyseah.ui

import app.fortyseah.design.parts.FrameTab
import app.fortyseah.design.res.tab_calendar
import app.fortyseah.design.res.tab_settings
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.res.tab_zmanim
import app.fortyseah.design.theme.LineIcon
import org.jetbrains.compose.resources.StringResource
import app.fortyseah.design.res.Res as DesignRes

/** The four tabs of the app's frame, in order. The spec allows no other top-level navigation. */
enum class Tab(
    override val label: StringResource,
    override val icon: LineIcon,
) : FrameTab {
    Today(DesignRes.string.tab_today, LineIcon.TODAY),
    Calendar(DesignRes.string.tab_calendar, LineIcon.CALENDAR),
    Zmanim(DesignRes.string.tab_zmanim, LineIcon.CLOCK),
    Settings(DesignRes.string.tab_settings, LineIcon.SETTINGS),
}
