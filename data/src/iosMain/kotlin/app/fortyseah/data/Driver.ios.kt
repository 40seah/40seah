package app.fortyseah.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import app.fortyseah.data.db.FortyseahDatabase

/** Opens the app's database file in its private storage, creating or migrating the schema. */
fun openDriver(name: String = DATABASE_FILE): SqlDriver = NativeSqliteDriver(FortyseahDatabase.Schema, name)
