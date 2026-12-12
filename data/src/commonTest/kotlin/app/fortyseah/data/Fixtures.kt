package app.fortyseah.data

import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.data.db.FortyseahDatabase
import app.fortyseah.engine.place.Place
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** An empty in-memory database with no tables, for each platform's test run. */
expect fun emptyDriver(): SqlDriver

/** A wall clock the test moves by hand. */
class TestClock(
    var now: Instant = Instant.parse("2026-12-01T12:00:00Z"),
) : Clock {
    override fun now(): Instant = now

    fun advance(by: Duration) {
        now += by
    }
}

fun freshStore(clock: Clock = TestClock()): LocalStore {
    val driver = emptyDriver()
    FortyseahDatabase.Schema.create(driver)
    return LocalStore(driver, clock)
}

val brooklyn = Place(40.6782, -73.9442, "America/New_York", label = "Brooklyn, NY")
val jerusalem = Place(31.7683, 35.2137, "Asia/Jerusalem", elevationMeters = 754.0, label = "Jerusalem")

fun at(text: String): Instant = Instant.parse(text)
