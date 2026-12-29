package app.fortyseah.zmanim.ui.place

import app.fortyseah.places.Place
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.emptyStore
import app.fortyseah.testing.settingsIn
import kotlinx.datetime.TimeZone

/** A phone in Brooklyn that lets the app read its location. */
internal class TestLocator : PhoneLocator {
    override var locationAllowed = true
    override var timeZone: TimeZone? = brooklyn.timeZone
}

/** An app that asks and tells her everything, and remembers what it was told. */
internal class TestRules : LocationRules {
    override var mayAsk = true
    override var tellsOfMoves = true
    override var keepsPicked = false
    val moves = mutableListOf<Pair<Place, Place>>()
    val late = mutableListOf<Place>()

    /** What else the app does in the transaction that keeps a place. */
    var onLate: () -> Unit = {}

    override fun moved(
        from: Place,
        to: Place,
    ) {
        moves += from to to
    }

    override fun arrivedLate(place: Place) {
        late += place
        onLate()
    }
}

/** The location kept on one phone; [keeper] opens the app on it again. */
internal class TestLocations {
    val phone = TestLocator()
    val rules = TestRules()
    private val clock = TestClock()
    private val store = emptyStore(clock)

    fun keeper() = LocationKeeper(store, settingsIn(store), clock, rules) { phone }
}
