package app.fortyseah.android

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.content.Context
import android.os.Build
import android.os.ParcelFileDescriptor
import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.openDriver
import app.fortyseah.ui.model.BackupRecord
import java.io.File
import kotlin.time.Instant

/**
 * Android Auto Backup, opt-in, and only end to end encrypted. A backup carries one file: the change log (every
 * entry and shared setting change), never the database itself, so per-phone settings (notifications, discreet
 * wording, app lock, the phone's last place) stay on the phone, as do the city list and the alarms.
 *
 * Google's backup is encrypted with the phone's screen lock from Android 9. Where the transport says that
 * encryption is not on, nothing is backed up; a cable or phone-to-phone transfer is allowed, since it never
 * leaves the user's hands. On a new phone, the restored file is replayed into the database.
 */
class FortySeahBackupAgent : BackupAgent() {
    override fun onFullBackup(data: FullBackupDataOutput) {
        val file = backupFile(this)
        if (!isOn(this) || !allowed(data)) {
            file.delete()
            return
        }
        file.parentFile?.mkdirs()
        withStore { file.writeText(RecordsFile.write(it)) }
        try {
            super.onFullBackup(data)
            // Only a backup to the user's account counts as "last backed up"; a phone-to-phone transfer does not.
            if (data.transportFlags and BackupAgent.FLAG_DEVICE_TO_DEVICE_TRANSFER == 0) backedUp(this)
        } finally {
            file.delete()
        }
    }

    override fun onRestoreFinished() {
        val file = backupFile(this)
        if (file.exists()) {
            withStore { RecordsFile.apply(it, file.readText()) }
            file.delete()
        }
        super.onRestoreFinished()
    }

    private fun allowed(data: FullBackupDataOutput): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val flags = data.transportFlags
        return flags and BackupAgent.FLAG_CLIENT_SIDE_ENCRYPTION_ENABLED != 0 ||
            flags and BackupAgent.FLAG_DEVICE_TO_DEVICE_TRANSFER != 0
    }

    /** The agent can run without the app's own Application, so it opens the database itself. */
    private fun withStore(body: (LocalStore) -> Unit) {
        val driver = openDriver(this)
        try {
            body(LocalStore(driver))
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
        private const val PREFS = "backup"
        private const val ON = "on"
        private const val SINCE = "since"
        private const val LAST = "last"

        private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        /** The user's choice on the Backup card. Off until they turn it on. */
        fun isOn(context: Context): Boolean = prefs(context).getBoolean(ON, false)

        fun setOn(
            context: Context,
            on: Boolean,
        ) {
            val edit = prefs(context).edit().putBoolean(ON, on)
            if (on && !isOn(context)) edit.putLong(SINCE, System.currentTimeMillis())
            edit.apply()
            android.app.backup
                .BackupManager(context)
                .dataChanged()
        }

        /**
         * When backup last ran and since when it has been on; null while it is off. Backup turned on before the
         * date was kept counts as on from the first time this is asked.
         */
        fun record(context: Context): BackupRecord? {
            if (!isOn(context)) return null
            val prefs = prefs(context)
            if (!prefs.contains(SINCE)) prefs.edit().putLong(SINCE, System.currentTimeMillis()).apply()
            return BackupRecord(
                last = prefs.getLong(LAST, 0L).takeIf { it > 0 }?.let { Instant.fromEpochMilliseconds(it) },
                since = Instant.fromEpochMilliseconds(prefs.getLong(SINCE, System.currentTimeMillis())),
            )
        }

        // commit, not apply: the backup process may end as soon as this returns.
        private fun backedUp(context: Context) =
            prefs(context).edit().putLong(LAST, System.currentTimeMillis()).commit()

        /** The one file a backup carries, in the folder the backup rules include. */
        fun backupFile(context: Context): File = File(File(context.filesDir, "backup"), "records.json")
    }
}
