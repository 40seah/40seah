package app.fortyseah.android

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.content.edit
import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.store.openDriver
import app.fortyseah.ui.model.BackupRecord
import java.io.File
import kotlin.time.Instant

/**
 * Opt-in Auto Backup of the change log alone, only when end-to-end encrypted (or a device-to-device transfer).
 * Per-phone settings and alarms stay on the phone; a new phone replays the log.
 */
class FortySeahBackupAgent : BackupAgent() {
    /** The last-backup time before this run, put back if the run turns out to be over quota. */
    private var before: Long? = null

    override fun onFullBackup(data: FullBackupDataOutput) {
        val file = backupFile(this)
        val to = if (isOn(this)) destination(data) else null
        // Another phone's calendar, shown here, is not copied anywhere.
        val records = to?.let { withStore { store -> if (store.viewing) null else RecordsFile.write(store) } }
        if (records == null) {
            file.delete()
            return
        }
        file.parentFile?.mkdirs()
        file.writeText(records)
        try {
            super.onFullBackup(data)
            // Only a backup to the user's account counts as the last backup; a phone-to-phone transfer does not.
            if (to == Destination.ACCOUNT) before = ranBackup(this)
        } finally {
            file.delete()
        }
    }

    override fun onQuotaExceeded(
        backupDataBytes: Long,
        quotaBytes: Long,
    ) {
        before?.let { restoreLast(this, it) }
        super.onQuotaExceeded(backupDataBytes, quotaBytes)
    }

    override fun onRestoreFinished() {
        val file = backupFile(this)
        if (file.exists()) {
            try {
                withStore { RecordsFile.apply(it, file.readText()) }
            } catch (e: RuntimeException) {
                // Unreadable, or from a newer version. Only the kind is logged: the message can quote the records.
                Log.e(TAG, "The restored records could not be applied: ${e::class.simpleName}")
            } finally {
                file.delete()
            }
        }
        super.onRestoreFinished()
    }

    private enum class Destination { ACCOUNT, PHONE }

    /**
     * Where this backup goes: the user's account, only when it is end to end encrypted, or another phone over a
     * cable or phone-to-phone transfer, which never leaves the user's hands. Null for anything else.
     */
    private fun destination(data: FullBackupDataOutput): Destination? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val flags = data.transportFlags
        return when {
            flags and BackupAgent.FLAG_DEVICE_TO_DEVICE_TRANSFER != 0 -> Destination.PHONE
            flags and BackupAgent.FLAG_CLIENT_SIDE_ENCRYPTION_ENABLED != 0 -> Destination.ACCOUNT
            else -> null
        }
    }

    /** The agent can run without the app's own Application, so it opens the database itself. */
    private fun <T> withStore(body: (LocalStore) -> T): T {
        val driver = openDriver(this)
        try {
            return body(LocalStore(driver))
        } finally {
            driver.close()
        }
    }

    // Key-value backup is not used; Auto Backup calls onFullBackup.
    override fun onBackup(
        oldState: ParcelFileDescriptor?,
        data: BackupDataOutput?,
        newState: ParcelFileDescriptor?,
    ) = Unit

    override fun onRestore(
        data: BackupDataInput?,
        appVersionCode: Int,
        newState: ParcelFileDescriptor?,
    ) = Unit

    companion object {
        private const val TAG = "Backup"
        private const val PREFS = "backup"
        private const val ON = "on"
        private const val SINCE = "since"
        private const val LAST = "last"

        private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        /** The user's choice on the Backup card. Off until they turn it on. */
        private fun isOn(context: Context): Boolean = prefs(context).getBoolean(ON, false)

        fun setOn(
            context: Context,
            on: Boolean,
        ) {
            val again = on && !isOn(context)
            prefs(context).edit {
                putBoolean(ON, on)
                // Turned on again: the week is counted afresh, and a backup from before it was off is not shown.
                if (again) putLong(SINCE, System.currentTimeMillis()).remove(LAST)
            }
            android.app.backup
                .BackupManager(context)
                .dataChanged()
        }

        /**
         * Android never says whether the upload succeeded, so this is the last run, not a receipt. Null while backup is
         * off.
         */
        fun record(context: Context): BackupRecord? {
            if (!isOn(context)) return null
            val prefs = prefs(context)
            val since =
                instantAt(prefs, SINCE)
                    ?: Instant.fromEpochMilliseconds(System.currentTimeMillis()).also {
                        prefs.edit { putLong(SINCE, it.toEpochMilliseconds()) }
                    }
            return BackupRecord(last = instantAt(prefs, LAST), since = since)
        }

        /** A time kept as milliseconds, where 0 means none. */
        private fun instantAt(
            prefs: SharedPreferences,
            key: String,
        ): Instant? = prefs.getLong(key, 0L).takeIf { it > 0 }?.let { Instant.fromEpochMilliseconds(it) }

        /** Records a backup run now; returns the time it replaces (0 for none). Commits: the process may end soon. */
        private fun ranBackup(context: Context): Long {
            val prefs = prefs(context)
            val before = prefs.getLong(LAST, 0L)
            prefs.edit(commit = true) { putLong(LAST, System.currentTimeMillis()) }
            return before
        }

        private fun restoreLast(
            context: Context,
            before: Long,
        ) {
            prefs(context).edit(commit = true) { if (before > 0) putLong(LAST, before) else remove(LAST) }
        }

        /** The one file a backup carries, in the folder the backup rules include. */
        private fun backupFile(context: Context): File = File(File(context.filesDir, "backup"), "records.json")
    }
}
