package app.fortyseah.ui

import kotlinx.datetime.TimeZone

/** A phone that can be asked for location, allowed or not, on the clock of [timeZone] once a test sets one. */
class LocationPhone(
    override var locationAllowed: Boolean = false,
) : Platform {
    override val canRequestLocation = true
    override var timeZone: TimeZone? = null
}
