package app.fortyseah.ui.model

import app.fortyseah.calendar.ui.res.tab_calendar
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.ic_launcher_calendar_foreground
import app.fortyseah.ui.res.ic_launcher_check_foreground
import app.fortyseah.ui.res.ic_launcher_disc_foreground
import app.fortyseah.ui.res.ic_launcher_foreground
import app.fortyseah.ui.res.ic_launcher_notebook_foreground
import app.fortyseah.ui.res.ic_launcher_page_foreground
import app.fortyseah.ui.res.ic_launcher_ring_foreground
import app.fortyseah.ui.res.icon_check
import app.fortyseah.ui.res.icon_disc
import app.fortyseah.ui.res.icon_letters
import app.fortyseah.ui.res.icon_notebook
import app.fortyseah.ui.res.icon_page
import app.fortyseah.ui.res.icon_ring
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import app.fortyseah.calendar.ui.res.Res as CalendarRes

/** An icon the app can have on the phone (ADR 0167). Android starts on [RING], an iPhone on the store's, [LETTERS]. */
enum class HomeIcon(
    val title: StringResource,
    internal val drawing: DrawableResource,
    /** What Android and the iPhone know it by, which never changes once released: an alias, and an icon set. */
    val onAndroid: String,
    /** Null for the iPhone's own icon, which is the App Store's too. */
    val onIphone: String? = onAndroid,
) {
    /** On Android it has the name of the icon before there was a choice, so an update leaves it in its place at home. */
    RING(Res.string.icon_ring, Res.drawable.ic_launcher_ring_foreground, "MainActivity", "RingIcon"),
    CALENDAR(CalendarRes.string.tab_calendar, Res.drawable.ic_launcher_calendar_foreground, "CalendarIcon"),
    NOTEBOOK(Res.string.icon_notebook, Res.drawable.ic_launcher_notebook_foreground, "NotebookIcon"),
    PAGE(Res.string.icon_page, Res.drawable.ic_launcher_page_foreground, "PageIcon"),
    CHECK(Res.string.icon_check, Res.drawable.ic_launcher_check_foreground, "CheckIcon"),
    DISC(Res.string.icon_disc, Res.drawable.ic_launcher_disc_foreground, "DiscIcon"),
    LETTERS(Res.string.icon_letters, Res.drawable.ic_launcher_foreground, "LettersIcon", null),
}
