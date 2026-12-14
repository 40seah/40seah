package app.fortyseah.ui.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * The phone never tells an app whether its backup service is on, so a week without a run is the sign that
 * something is off.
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
