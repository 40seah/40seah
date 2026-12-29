package app.fortyseah.shell

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What an app hands the phone to show. */
class PhoneNotificationTest {
    private val now = Instant.parse("2026-12-29T14:18:00Z")
    private val at = now + 1.hours

    @Test
    fun onlyAnExactOneThatThePhoneAllowsHasNoWindow() {
        val after = at..<at + 10.minutes
        assertNull(NotificationTiming.EXACT.window(at, now, exactAllowed = true))
        assertEquals(after, NotificationTiming.EXACT.window(at, now, exactAllowed = false))
        assertEquals(after, NotificationTiming.ABOUT.window(at, now, exactAllowed = false))
        assertEquals(after, NotificationTiming.ABOUT.window(at, now, exactAllowed = true))
    }

    @Test
    fun oneThatIsNoUseLateComesEarlierOnAPhoneThatDoesNotAllowIt() {
        val timing = NotificationTiming.EXACT_OR_EARLIER
        assertNull(timing.window(at, now, exactAllowed = true))
        assertEquals(at - 10.minutes..<at, timing.window(at, now, exactAllowed = false))
        val near = now + 4.minutes
        assertEquals(now..<near, timing.window(near, now, exactAllowed = false), "never after its time")

        fun notBefore(least: Instant) = timing.window(at, now, exactAllowed = false, notBefore = least)?.start
        assertEquals(at - 3.minutes, notBefore(at - 3.minutes))
        assertEquals(at - 10.minutes, notBefore(at - 1.hours))
    }

    @Test
    fun theFirstLineIsTheTitle() {
        val text = NotificationText("Shabbos\nFrom 4 PM\nUntil 5 PM", "Shabbos")
        assertEquals("Shabbos", text.title)
        assertEquals("From 4 PM Until 5 PM", text.body)
        assertEquals("", NotificationText("Reminder", "Reminder").body)
    }
}
