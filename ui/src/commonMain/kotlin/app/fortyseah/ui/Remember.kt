package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalWindowInfo
import app.fortyseah.calendar.ui.model.CalendarView
import app.fortyseah.calendar.ui.model.calendarView
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.places.Place
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita

/** A switch, read again whenever a setting changes. */
@Composable
fun AppModel.rememberFlag(flag: Flag): Boolean = remember(revision) { flag(flag) }

/** What the calendar shows, read again whenever a setting changes. */
@Composable
fun AppModel.rememberCalendarView(): CalendarView = remember(revision) { settings.calendarView }

/** The halachic settings, read again whenever a setting changes. */
@Composable
fun AppModel.rememberHalachic(): HalachicSettings = remember(revision) { settings.halachic() }

/** The notification settings, read again whenever a setting changes. */
@Composable
fun AppModel.rememberNotificationPrefs(): NotificationPrefs = remember(revision) { settings.notificationPrefs() }

/** The luach list, read again whenever a setting changes. */
@Composable
fun AppModel.rememberShitos(): Map<LuachZman, List<Shita>> = remember(revision) { settings.shitos() }

/** Where times are worked out for ([CalendarModel.place]), read again when a setting or the location changes. */
@Composable
fun AppModel.rememberPlace(): Place? = remember(revision, locations.location) { calendar.place() }

/** What [read] asks the phone, asked again on the way back from its prompt or its settings, or once it finds her. */
@Composable
fun <T> AppModel.rememberFromPhone(read: () -> T): T {
    val focused = LocalWindowInfo.current.isWindowFocused
    return remember(revision, locations.location, inFront, focused) { read() }
}

/** A one-time hint's "shown" call, which turns [flag] on, or null once it has been shown. */
@Composable
fun AppModel.rememberHint(flag: Flag): (() -> Unit)? = if (rememberFlag(flag)) null else ({ setFlag(flag, true) })
