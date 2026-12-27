package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.design.phone.PhoneDisplay
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.ui.model.BackupRecord
import app.fortyseah.zmanim.ui.place.PhoneLocator
import kotlinx.coroutines.Job

// What 40seah asks of the phone, in small parts: a screen takes the part it uses. The parts any app needs are in the
// shared modules (ADR 0110). Every member's default is a phone that supplies nothing.

/** Whether the phone lets reminders come. */
interface PhoneReminders {
    /** Whether the phone lets this app post notifications; null until the phone has answered. */
    val notificationsAllowed: Boolean? get() = true

    /** Asks for permission to post notifications: the phone's prompt, or its settings once it no longer prompts. */
    fun requestNotifications() {}

    /** Whether the phone may stop this app, reminders and all, when it is left unopened; null where phones never do. */
    val pausesWhenUnused: Boolean? get() = null

    /** Opens the phone's page with the switch behind [pausesWhenUnused]. */
    fun openPauseSetting() {}

    /** Whether the phone has a list of its own of apps it never puts to sleep, which the app cannot read (Samsung). */
    val hasNeverSleepingList: Boolean get() = false

    /** Opens that list. */
    fun openNeverSleepingList() {}
}

/** The phone's own backup. */
interface PhoneBackup {
    /** The phone's own backup service, "Google" or "Apple", or null where backup is not offered. */
    val backupName: String? get() = null

    /** Turns the phone's backup on or off; the choice is kept by the platform, outside the backed-up data. */
    fun setBackupOn(on: Boolean) {}

    /** When backup last ran and since when it has been on; null while it is off, so it also says whether it is on. */
    fun backupRecord(): BackupRecord? = null

    /** Opens the phone's own backup screen: only there can the user back up now or allow mobile data. */
    fun openBackupSettings() {}
}

/** The phone's own file picker: the app never sees any folder but the one file the user picks. */
interface PhoneFiles {
    /** Whether the phone can save a file where the user picks and open one they pick. */
    val canPickFiles: Boolean get() = false

    /** Asks where to save [bytes], suggesting [name]; [onDone] is true once the file is written. */
    fun saveFile(
        name: String,
        bytes: ByteArray,
        onDone: (Boolean) -> Unit,
    ) {
        onDone(false)
    }

    /** Asks the user for a file and reads it; null when they cancel or it cannot be read. */
    fun openFile(onOpened: (ByteArray?) -> Unit) {
        onOpened(null)
    }
}

/** The phone's camera, which only reads the code on another phone. */
interface PhoneScanner {
    /** Whether this phone has a camera for [CodeCamera], and lets apps use it at all. */
    val canScan: Boolean get() = false

    /**
     * What the camera sees, on for as long as this is on the page: [onRead] gets what a QR code in it says, maybe more
     * than once. The phone asks for the camera first where it has to. [onFailed] when she refused it, or it did not work.
     */
    @Composable
    fun CodeCamera(
        onRead: (String) -> Unit,
        onFailed: (refused: Boolean) -> Unit,
        modifier: Modifier,
    ) = Unit
}

/** The phone's own lock. */
interface PhoneLock {
    /** Whether the phone can ask for a fingerprint, face or screen lock (it has a screen lock). */
    val canLock: Boolean get() = false

    /** Asks for the fingerprint, face or screen lock; [onResult] is true once the user is let in. */
    fun authenticate(onResult: (Boolean) -> Unit) {
        onResult(false)
    }
}

/** What each phone supplies to 40seah: every part, and what only the app as a whole needs. */
interface Platform :
    PhoneLocator,
    PhoneDisplay,
    PhoneLanguage,
    PhoneReminders,
    PhoneBackup,
    PhoneFiles,
    PhoneScanner,
    PhoneLock {
    /** The app came to the front, before the model catches up: the phone refreshes what it supplies. */
    fun onReturn() {}

    /** The app left the screen, after an entry counting down was saved: the phone sets its reminders again. */
    fun onLeave() {}

    /** The app left the screen while [job] sends what changed: the phone lets the app run until it is done, if it can. */
    fun finishAfterLeaving(job: Job) {}

    /** Opens a database in memory, for the tour's made-up calendar; null where the tour is not offered. */
    val memoryDriver: (() -> SqlDriver)? get() = null

    /** The app's version as the build names it, CI's test builds with "+" and the build after it; "" where none. */
    val appVersion: String get() = ""

    /** Whether Navigation 3's own pages slide here, as on the iPhone; elsewhere the app slides them. */
    val pagesSlide: Boolean get() = false
}

/** Stands in where the phone supplies nothing: every member keeps its default. */
object NoPlatform : Platform
