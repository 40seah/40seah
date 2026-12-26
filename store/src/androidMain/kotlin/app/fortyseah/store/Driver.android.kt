package app.fortyseah.store

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import app.fortyseah.store.db.FortyseahDatabase

/**
 * Opens the app's database file in its private storage, creating or migrating the schema. With no [name] it is in
 * memory, gone once closed.
 */
fun openDriver(
    context: Context,
    name: String? = DATABASE_FILE,
): SqlDriver = AndroidSqliteDriver(FortyseahDatabase.Schema, context, name)
