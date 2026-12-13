package app.fortyseah.ui

import app.fortyseah.engine.place.Place
import kotlin.time.Clock
import kotlin.time.Instant

/** Where the screens' tests take place. */
val brooklyn = Place(40.6501, -73.9496, "America/New_York", label = "Brooklyn, NY")

/** A clock the test moves by hand. */
class TestClock(
    var time: Instant,
) : Clock {
    override fun now(): Instant = time
}
