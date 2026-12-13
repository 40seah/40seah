package app.fortyseah.ui.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * Where the phone's backup stands while it is turned on: when it last ran ([last], null before the first run) and
 * when the user turned it on ([since]). The phone does not tell an app whether its own backup service is on, so
 * a week without a run is the sign that something is off.
 */
data class BackupRecord(
    val last: Instant?,
    val since: Instant,
) {
    /** Whether a week has passed with no backup, counted from the later of the last run and turning it on. */
    fun overdue(now: Instant): Boolean = now - maxOf(last ?: since, since) > OVERDUE

    private companion object {
        /** Backup runs about once a day, when the phone is idle, charging and on Wi-Fi. */
        val OVERDUE = 7.days
    }
}
