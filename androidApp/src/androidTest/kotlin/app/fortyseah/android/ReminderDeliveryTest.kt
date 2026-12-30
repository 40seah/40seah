package app.fortyseah.android

import android.app.Notification
import android.content.Intent
import android.os.Bundle
import app.fortyseah.design.phone.AndroidDisplay
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.testing.EVERY_BEDIKAH
import app.fortyseah.testing.History
import app.fortyseah.testing.PhoneTest
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.add
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.ui.model.BackupReminders
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.ReminderSpan
import app.fortyseah.ui.text.ScheduledReminder
import app.fortyseah.ui.text.backupReminders
import app.fortyseah.ui.text.scheduledReminders
import app.fortyseah.zmanim.instantIn
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/**
 * What the phone is given of the synthetic samples' reminders. The names that an update has to find again on her phone
 * are written out here, never read from the code. The samples are of the day that `devicetest` sets the phone to.
 */
class ReminderDeliveryTest : PhoneTest() {
    private val app = context.applicationContext as FortySeahApplication
    private val show = Intent(SHOW).setClassName(context, "app.fortyseah.android.ReminderReceiver")

    @BeforeTest
    fun start() =
        onMain {
            app.model.locations.chooseDefaultPlace(brooklyn)
            app.model.settings.setNotificationPrefs(NotificationPrefs(off = emptySet()))
            app.store.settings.saveBedikahPlan(EVERY_BEDIKAH)
            // From when she last opened the app, it counts when to ask her to open it again.
            app.model.leaveApp()
        }

    @AfterTest
    fun forget() {
        deleteEntries()
        plan()
    }

    private fun deleteEntries() =
        onMain {
            val entries = app.store.entries
            entries.active().forEach { entries.delete(it.id) }
        }

    private fun plan() = runBlocking { app.planAhead().join() }

    private fun planned(history: History): List<ScheduledReminder> {
        onMain { app.store.add(history) }
        plan()
        return scheduled()
    }

    private fun scheduled() =
        onMain { scheduledReminders(app.model, AndroidDisplay(context).uses24HourClock, ReminderSpan.ANDROID) }

    private fun List<ScheduledReminder>.first(kind: ReminderKind) = first { it.reminder.kind == kind }

    private val ScheduledReminder.code get() = reminder.key.hashCode()

    /** As the phone writes it. */
    private val ScheduledReminder.at get() = reminder.at.toEpochMilliseconds()

    private fun reminderAlarms() = alarms(SHOW)

    private fun goOff(reminder: ScheduledReminder) = goOff(assertNotNull(kept(show, reminder.code)))

    @Test
    fun everyReminderHasItsAlarm() {
        val reminders = planned(sampleSeparation())
        val backups = onMain { backupReminders(app.model, setOf(BackupReminders.PAUSED)) }
        assertTrue(reminders.isNotEmpty() && backups.isNotEmpty())
        val keys = reminders.map { it.reminder.key } + backups.map { "BACKUP-${it.at}" }
        assertEquals(keys.map { it.hashCode().toString() }.toSet(), codes())
        val moments = reminders.map { it.at } + backups.map { it.at.instantIn(phoneZone).toEpochMilliseconds() }
        assertEquals(moments.sorted(), reminderAlarms().map { it.at.toEpochMilliseconds() })
    }

    @Test
    fun onlyTheHefsekDeadlineIsExact() {
        val reminders = planned(sampleSighting())
        val deadlines = reminders.filter { it.reminder.kind == ReminderKind.HEFSEK }.map { it.at }
        assertTrue(deadlines.isNotEmpty() && deadlines.size < reminders.size)
        val (exact, others) = reminderAlarms().partition { it.window == Duration.ZERO }
        assertEquals(deadlines, exact.map { it.at.toEpochMilliseconds() })
        assertEquals(setOf(10.minutes), others.map { it.window }.toSet())
    }

    @Test
    fun whatIsNoLongerDueIsCancelled() {
        val reminders = planned(sampleSighting()).filter { it.reminder.kind == ReminderKind.HEFSEK }
        assertTrue(reminders.isNotEmpty())
        deleteEntries()
        plan()
        val left = reminderAlarms().map { it.at.toEpochMilliseconds() }
        assertTrue(reminders.none { it.at in left || it.code.toString() in codes() })
    }

    @Test
    fun theScheduleIsRenewedADayLater() {
        val before = Clock.System.now()
        plan()
        val renewed = alarms("app.fortyseah.action.REBUILD_REMINDERS").single().at
        // Android keeps whole milliseconds.
        assertTrue(renewed in (before - 1.milliseconds + 1.days)..(Clock.System.now() + 1.days))
    }

    @Test
    fun aReminderShowsPrivateWithItsPublicWord() {
        val reminder = planned(sampleSighting()).first(ReminderKind.HEFSEK)
        goOff(reminder)
        val shown = showing().single()
        assertEquals(reminder.code, shown.id)
        val notification = shown.notification
        val (text, public) = reminder.text
        assertEquals(reminder.text.title, notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(reminder.text.body, notification.extras.getString(Notification.EXTRA_TEXT).orEmpty())
        assertEquals(text, notification.extras.getString(Notification.EXTRA_BIG_TEXT))
        assertEquals("reminders", notification.channelId)
        assertEquals(Notification.CATEGORY_REMINDER, notification.category)
        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)
        assertEquals("Reminder", public)
        assertEquals(public, notification.publicVersion.extras.getString(Notification.EXTRA_TITLE))
        assertNull(notification.publicVersion.extras.getString(Notification.EXTRA_TEXT))
        assertNull(notification.actions)
    }

    @Test
    fun aReminderHasTheIconSheHas() {
        val reminder = planned(sampleSighting()).first(ReminderKind.HEFSEK)
        try {
            HomeIcon.entries.forEach { icon ->
                context.turnOn(icon)
                assertEquals(icon, context.homeIcon)
                goOff(reminder)
                val shown = showing().single().notification
                val drawing = context.resources.getResourceEntryName(shown.smallIcon.resId)
                assertEquals("ic_stat_${icon.name.lowercase()}", drawing)
            }
        } finally {
            context.turnOn(HomeIcon.RING)
        }
    }

    @Test
    fun aReminderThatIsOverShowsNothing() {
        assertShowsOnlyUntilItIsOver(show)
        assertEquals(0, showing().single().notification.timeoutAfter, "it stays until she closes it")
    }

    @Test
    fun doneChecksOffAndClosesIt() {
        val reminder = planned(sampleSeparation()).first(ReminderKind.BEDIKAH)
        goOff(reminder)
        val shown = showing().single().notification
        val done = shown.actions.single()
        assertEquals("Done", done.title)
        val before = onMain { app.store.entries.active() }
        goOff(done.actionIntent)
        assertEquals(emptyList(), showing())
        val added = onMain { app.store.entries.active() } - before.toSet()
        assertEquals(EntryType.BEDIKAH, added.single().type)
        assertTrue(scheduled().none { it.code == reminder.code })
    }

    @Test
    fun aReminderFromBeforeAnUpdateKeepsItsDone() {
        val reminder = planned(sampleSeparation()).first(ReminderKind.BEDIKAH)
        val alarm =
            Intent(show)
                .putExtra("text", "Synthetic")
                .putExtra("public", "Reminder")
                .putExtra("done", Bundle().apply { assertNotNull(reminder.done).forEach(::putString) })
        goOffFromBefore(alarm)
        assertEquals(
            1,
            showing()
                .single()
                .notification.actions
                ?.size,
        )
        val before = onMain { app.store.entries.active() }
        goOffFromBefore(alarm.setAction("app.fortyseah.action.BEDIKAH_DONE"))
        assertEquals(emptyList(), showing())
        val added = onMain { app.store.entries.active() } - before.toSet()
        assertEquals(EntryType.BEDIKAH, added.single().type)
    }

    private companion object {
        const val SHOW = "app.fortyseah.action.SHOW_REMINDER"
    }
}
