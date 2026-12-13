package app.fortyseah.ui

import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.tab_calendar
import app.fortyseah.ui.res.tab_settings
import app.fortyseah.ui.res.tab_today
import app.fortyseah.ui.res.tab_zmanim
import org.jetbrains.compose.resources.StringResource

/** The four tabs of the bottom bar, in order. The spec allows no other top-level navigation. */
enum class Tab(
    val label: StringResource,
) {
    Today(Res.string.tab_today),
    Calendar(Res.string.tab_calendar),
    Zmanim(Res.string.tab_zmanim),
    Settings(Res.string.tab_settings),
}
