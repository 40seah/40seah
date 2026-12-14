package app.fortyseah.testing

import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.data.LocalStore
import app.fortyseah.data.db.FortyseahDatabase
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.RuleKind
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** Places used across the tests. */
object TestPlaces {
    val brooklyn = Place(40.6501, -73.9496, "America/New_York", label = "Brooklyn, NY")
    val jerusalem = Place(31.7683, 35.2137, "Asia/Jerusalem", label = "Jerusalem")
    val melbourne = Place(-37.8136, 144.9631, "Australia/Melbourne", label = "Melbourne")
    val helsinki = Place(60.1699, 24.9384, "Europe/Helsinki", label = "Helsinki")
    val tromso = Place(69.6492, 18.9553, "Europe/Oslo", label = "Tromsø")
    val london = Place(51.5074, -0.1278, "Europe/London", label = "London")
}

/** A wall clock the test moves by hand. */
class TestClock(
    var time: Instant = Instant.parse("2026-12-01T12:00:00Z"),
) : Clock {
    override fun now(): Instant = time

    fun advance(by: Duration) {
        time += by
    }
}

/** An empty in-memory database with no tables, on each platform. */
expect fun emptyDriver(): SqlDriver

/** A store on an in-memory database of its own, with the current schema. */
fun freshStore(clock: Clock = TestClock()): LocalStore =
    LocalStore(emptyDriver().also { FortyseahDatabase.Schema.create(it) }, clock)

/** Values a rule of [kind] accepts, for tests that try every rule: each option, a range's ends, minutes and degrees. */
fun sampleValues(kind: RuleKind): List<String> =
    when (kind) {
        is RuleKind.Choice -> kind.options
        is RuleKind.Number -> listOf(kind.range.first, kind.range.last).map { "$it" }
        RuleKind.Twilight -> listOf("minutes:50", "degrees:8.5")
    }
