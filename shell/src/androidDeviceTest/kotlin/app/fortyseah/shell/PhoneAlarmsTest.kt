package app.fortyseah.shell

import android.content.Intent
import app.fortyseah.testing.PhoneTest
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Clock
import kotlin.time.Duration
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
                button = null,
                channel = "synthetic",
                icon = android.R.drawable.ic_popup_reminder,
                color = android.R.color.black,
                isPrivate = false,
                open = { Intent(Intent.ACTION_MAIN) },
            ),
        )

    // Android keeps whole milliseconds.
    private val now = Instant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())

    private fun ahead(by: Duration) =
        PhoneNotification(
            "in $by",
            NotificationText("In $by", "In $by"),
            NotificationTime.At(now + by),
            timing = NotificationTiming.EXACT_OR_EARLIER,
        )

    private fun replace(vararg notifications: PhoneNotification) =
        runBlocking { alarms.replace { notifications.toList() } }

    @AfterTest
    fun forget() = replace()

    @Test
    fun oneShownEarlyIsNotSetAgain() {
        assertFalse(alarms.exactAllowed)
        val soon = ahead(1.hours)
        val later = ahead(2.hours)
        val setForLater = now + 2.hours - 10.minutes
        replace(soon, later)
        assertEquals(listOf(now + 50.minutes, setForLater), alarms(SHOW).map { it.at })
        runBlocking { alarms.show(alarms.alarm(soon), "Synthetic", buttonLabel = null) }
        assertEquals(
            "In 1h",
            showing()
                .single()
                .notification.extras
                .getString("android.title"),
        )
        repeat(2) {
            replace(soon, later)
            assertEquals(listOf(setForLater), alarms(SHOW).map { it.at })
        }
    }

    private companion object {
        const val SHOW = "app.fortyseah.shell.test.SHOW"
    }
}
