package app.fortyseah.shell

import android.content.Intent
import app.fortyseah.testing.HeldAlarm
import app.fortyseah.testing.PhoneTest
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** An app's alarms on a phone that does not let it set exact ones, as Android 12 can. */
class PhoneAlarmsTest : PhoneTest() {
    private class Receiver : AlarmReceiver()

    private val alarms =
        PhoneAlarms(
            context,
            AlarmStyle(
                receiver = Receiver::class.java,
                show = SHOW,
                renew = "app.fortyseah.shell.test.RENEW",
                button = "app.fortyseah.shell.test.BUTTON",
                channel = "synthetic",
                icon = android.R.drawable.ic_popup_reminder,
                color = android.R.color.black,
                open = { Intent(Intent.ACTION_MAIN) },
            ),
        )

    private fun replace(vararg notifications: PhoneNotification) =
        runBlocking { alarms.replace { notifications.toList() } }

    @AfterTest
    fun forget() = replace()

    @Test
    fun anExactOneMayThenComeUpToTenMinutesLate() {
        assertFalse(alarms.exactAllowed)
        // Android keeps whole milliseconds.
        val at = Instant.fromEpochMilliseconds((Clock.System.now() + 1.hours).toEpochMilliseconds())
        val text = NotificationText("Synthetic", "Synthetic")
        replace(PhoneNotification("synthetic", text, NotificationTime.At(at), timing = NotificationTiming.EXACT))
        assertEquals(listOf(HeldAlarm(at, window = 10.minutes)), alarms(SHOW))
    }

    private companion object {
        const val SHOW = "app.fortyseah.shell.test.SHOW"
    }
}
