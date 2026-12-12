package app.fortyseah.data

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import app.fortyseah.data.db.FortyseahDatabase

/** Opens the app's database file in its private storage, creating or migrating the schema. */
fun openDriver(
    context: Context,
    name: String = DATABASE_FILE,
): SqlDriver = AndroidSqliteDriver(FortyseahDatabase.Schema, context, name)
