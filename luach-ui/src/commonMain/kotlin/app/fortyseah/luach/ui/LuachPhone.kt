package app.fortyseah.luach.ui

import app.fortyseah.design.phone.PhoneDisplay
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.shell.PhoneApp
import app.fortyseah.zmanim.ui.place.PhoneLocator

/** What each phone supplies to this app: every part is one the shared modules ask for. */
interface LuachPhone :
    PhoneLocator,
    PhoneDisplay,
    PhoneLanguage,
    PhoneApp {
    /** The app came to the front: the phone refreshes what it supplies. */
    fun onReturn() {}
}

/** Stands in where the phone supplies nothing: every member keeps its default. */
object NoPhone : LuachPhone
