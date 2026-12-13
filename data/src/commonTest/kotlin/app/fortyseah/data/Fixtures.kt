package app.fortyseah.data

import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.data.db.FortyseahDatabase
import app.fortyseah.testing.TestClock
import kotlin.time.Clock
import kotlin.time.Instant

/** An empty in-memory database with no tables, for each platform's test run. */
expect fun emptyDriver(): SqlDriver

fun freshStore(clock: Clock = TestClock()): LocalStore {
    val driver = emptyDriver()
    FortyseahDatabase.Schema.create(driver)
    return LocalStore(driver, clock)
}

fun at(text: String): Instant = Instant.parse(text)
