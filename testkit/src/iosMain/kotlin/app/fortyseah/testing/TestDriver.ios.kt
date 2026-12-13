package app.fortyseah.testing

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import co.touchlab.sqliter.DatabaseConfiguration
import kotlin.uuid.Uuid

// Each test gets its own named in-memory database, and the schema is left to the test.
actual fun emptyDriver(): SqlDriver =
    NativeSqliteDriver(
        DatabaseConfiguration(
            name = "test-${Uuid.random()}",
            version = 1,
            create = {},
            inMemory = true,
        ),
    )
