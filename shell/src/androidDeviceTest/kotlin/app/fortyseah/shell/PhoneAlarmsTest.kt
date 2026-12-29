package app.fortyseah.shell

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import app.fortyseah.testing.HeldAlarm
import app.fortyseah.testing.PhoneTest
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** An app's alarms on a phone that does not let it set exact ones, as Android 12 can. */
class PhoneAlarmsTest : PhoneTest() {
    private class Receiver : AlarmReceiver()

    private fun alarmsOn(channel: String) =
        PhoneAlarms(
            context,
            AlarmStyle(
                receiver = Receiver::class.java,
                show = SHOW,
                renew = "app.fortyseah.shell.test.RENEW",
                button = null,
                channel = channel,
                icon = android.R.drawable.ic_popup_reminder,
                color = android.R.color.black,
                isPrivate = false,
                leavesWhenOver = false,
                open = { Intent(Intent.ACTION_MAIN) },
            ),
        )

    private val alarms = alarmsOn(channel = "synthetic")

    // Android keeps whole milliseconds.
    private val at = Instant.fromEpochMilliseconds((Clock.System.now() + 1.hours).toEpochMilliseconds())

    private fun notification(
        key: String,
        at: Instant,
        timing: NotificationTiming,
    ) = PhoneNotification(key, NotificationText("Synthetic"), NotificationTime.At(at), timing = timing)

    private fun replace(vararg notifications: PhoneNotification) =
        runBlocking { alarms.replace { notifications.toList() } }

    @AfterTest
    fun forget() = replace()

    @Test
    fun anExactOneMayThenComeUpToTenMinutesLate() {
        assertFalse(alarms.exactAllowed)
        replace(notification("synthetic", at, NotificationTiming.EXACT))
        assertEquals(listOf(HeldAlarm(at, window = 10.minutes)), alarms(SHOW))
    }

    @Test
    fun oneThatIsNoUseLateMayThenComeUpToTenMinutesEarlyOnce() {
        val early = notification("synthetic", at, NotificationTiming.EXACT_OR_EARLIER)
        replace(early)
        assertEquals(listOf(HeldAlarm(at - 10.minutes, window = 10.minutes)), alarms(SHOW))

        runBlocking { alarms.show(alarms.alarm(early), "Synthetic", buttonLabel = null) }
        assertEquals(1, showing().size)
        val tomorrow = notification("synthetic again", at + 1.days, NotificationTiming.EXACT_OR_EARLIER)
        repeat(2) {
            replace(early, tomorrow)
            assertEquals(listOf(HeldAlarm(at + 1.days - 10.minutes, window = 10.minutes)), alarms(SHOW))
        }
    }

    @Test
    fun oneWhoseAlarmWasLostComesNowUntilItHasShown() {
        val once = notification("synthetic", at, NotificationTiming.EXACT_OR_EARLIER)
        val due = once.copy(at = NotificationTime.At(Clock.System.now() - 1.minutes))
        replace(due)
        assertEquals(emptyList(), alarms(SHOW), "it was due before he set it")
        // The phone is off when it is due, so nothing shows it.
        replace(once)
        replace(due)
        assertEquals(setOf("${due.key.hashCode()}"), codes(), "the phone lets it go at once")
        runBlocking { alarms.show(alarms.alarm(due), "Synthetic", buttonLabel = null) }
        replace(due)
        assertEquals(emptySet(), codes())
    }

    @Test
    fun oneThatGoesOffTwiceShowsOnce() {
        val once = notification("synthetic", at, NotificationTiming.EXACT_OR_EARLIER)
        val alarm = alarms.alarm(once)
        replace(once)
        // [PhoneAlarms.replace] sets it again while it is on its way, as when another is due in the same minute.
        val posted =
            List(2) {
                runBlocking { alarms.show(alarm, "Synthetic", buttonLabel = null) }
                showing().single().postTime
            }
        assertEquals(1, posted.distinct().size, "$posted")
    }

    @Test
    fun withItsChannelOffThePhoneDoesNotAllowThem() {
        assertTrue(alarms.mayNotify)
        val off = "synthetic off"
        context
            .getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(off, "Synthetic", NotificationManager.IMPORTANCE_NONE))
        assertFalse(alarmsOn(off).mayNotify)
    }

    private companion object {
        const val SHOW = "app.fortyseah.shell.test.SHOW"
    }
}
