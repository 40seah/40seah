package app.fortyseah.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import app.fortyseah.data.db.FortyseahDatabase
import co.touchlab.sqliter.DatabaseFileContext
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey

/**
 * Opens the app's database file in its private storage, creating or migrating the schema. Its folder stays out of
 * the phone's iCloud backup, which iOS otherwise includes by default: backup is the user's choice (ADR 0040).
 */
@OptIn(ExperimentalForeignApi::class)
fun openDriver(name: String = DATABASE_FILE): SqlDriver {
    val driver = NativeSqliteDriver(FortyseahDatabase.Schema, name)
    val folder = NSURL.fileURLWithPath(DatabaseFileContext.databasePath(name, null)).URLByDeletingLastPathComponent
    folder?.setResourceValue(true, NSURLIsExcludedFromBackupKey, null)
    return driver
}
