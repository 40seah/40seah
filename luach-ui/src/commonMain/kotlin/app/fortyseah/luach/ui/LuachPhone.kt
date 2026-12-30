package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import app.fortyseah.design.phone.PhoneDisplay
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.shell.PhoneApp
import app.fortyseah.shell.PhoneReminders
import app.fortyseah.zmanim.ui.place.PhoneLocator

/** What each phone supplies to this app: every part is one the shared modules ask for. */
interface LuachPhone :
    PhoneLocator,
    PhoneDisplay,
    PhoneLanguage,
    PhoneApp,
    PhoneReminders {
    /** Opens the phone's own sheet to share a text by; null where it has none. */
    val share: ((String) -> Unit)? get() = null

    /** Null where it has none. */
    val compass: PhoneCompass? get() = null

    /** What the phone's own list of widgets shows of this app's; none where the app has none. */
    val widgetPictures: List<@Composable () -> Painter> get() = emptyList()
}

/** Stands in where the phone supplies nothing: every member keeps its default. */
object NoPhone : LuachPhone
