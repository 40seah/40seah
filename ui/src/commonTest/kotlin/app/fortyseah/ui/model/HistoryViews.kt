package app.fortyseah.ui.model

import app.fortyseah.testing.History

/** The today screen's view of this history at [now], a local time in its place. */
fun History.todayView(now: String) = todayView(status(now), place, at(now))
