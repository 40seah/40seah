package app.fortyseah.store

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.fortyseah.store.db.FortyseahDatabase
import java.util.Properties

/** Opens a database file for the desktop build, creating or migrating the schema. */
fun openDriver(path: String): SqlDriver = JdbcSqliteDriver("jdbc:sqlite:$path", Properties(), FortyseahDatabase.Schema)
