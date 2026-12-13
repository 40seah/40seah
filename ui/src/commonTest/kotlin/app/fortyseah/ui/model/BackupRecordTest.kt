package app.fortyseah.ui.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class BackupRecordTest {
    private val on = Instant.parse("2026-12-01T20:00:00Z")

    @Test
    fun aNewBackupIsNotOverdueInItsFirstWeek() {
        assertFalse(BackupRecord(last = null, since = on).overdue(on + 6.days))
    }

    @Test
    fun aBackupThatNeverRanIsOverdueAfterAWeek() {
        assertTrue(BackupRecord(last = null, since = on).overdue(on + 7.days + 1.hours))
    }

    @Test
    fun aWeekIsCountedFromTheLastRun() {
        val record = BackupRecord(last = on + 3.days, since = on)
        assertFalse(record.overdue(on + 9.days))
        assertTrue(record.overdue(on + 11.days))
    }

    @Test
    fun turningBackupOnAgainRestartsTheWeek() {
        val record = BackupRecord(last = on - 30.days, since = on)
        assertFalse(record.overdue(on + 1.days))
    }
}
