package app.fortyseah.store

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import app.fortyseah.store.db.FortyseahDatabase
import co.touchlab.sqliter.DatabaseFileContext
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import kotlin.uuid.Uuid

/** Opens the app's database file in its private storage, creating or migrating the schema. */
fun openDriver(name: String = DATABASE_FILE): SqlDriver =
    NativeSqliteDriver(FortyseahDatabase.Schema, name).also { folderOutOfBackup(name) }

/** Opens a database in memory with the schema, gone once closed. The name is its own, as equal names share one. */
fun openMemoryDriver(): SqlDriver =
    NativeSqliteDriver(
        FortyseahDatabase.Schema,
        "memory-${Uuid.random()}",
        onConfiguration = { it.copy(inMemory = true) },
    )

/**
 * The folder of the database file [name], also debug mode's. It stays out of the phone's iCloud backup, which iOS
 * otherwise includes by default: backup is the user's choice (ADR 0040).
 */
@OptIn(ExperimentalForeignApi::class)
fun folderOutOfBackup(name: String = DATABASE_FILE): String? {
    val folder = NSURL.fileURLWithPath(DatabaseFileContext.databasePath(name, null)).URLByDeletingLastPathComponent
    folder?.setResourceValue(true, NSURLIsExcludedFromBackupKey, null)
    return folder?.path
}
