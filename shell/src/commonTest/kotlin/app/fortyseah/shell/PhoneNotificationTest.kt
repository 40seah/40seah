package app.fortyseah.shell

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What an app hands the phone to show. */
class PhoneNotificationTest {
    private val at = Instant.parse("2026-12-29T14:18:00Z")

    @Test
    fun anExactOneHasNoWindow() {
        assertNull(NotificationTiming.EXACT.window(at, exactAllowed = true))
        assertNull(NotificationTiming.EXACT_OR_EARLIER.window(at, exactAllowed = true))
    }

    @Test
    fun withoutThePermissionAnExactOneComesUpToTenMinutesAfter() {
        val after = at..<at + 10.minutes
        assertEquals(after, NotificationTiming.EXACT.window(at, exactAllowed = false))
        assertEquals(after, NotificationTiming.ABOUT.window(at, exactAllowed = false))
        assertEquals(after, NotificationTiming.ABOUT.window(at, exactAllowed = true))
    }

    @Test
    fun oneThatMayNotBeLateComesUpToTenMinutesBefore() {
        assertEquals(at - 10.minutes..<at, NotificationTiming.EXACT_OR_EARLIER.window(at, exactAllowed = false))
    }

    @Test
    fun theFirstLineIsTheTitle() {
        val text = NotificationText("Shabbos\nFrom 4 PM\nUntil 5 PM", "Shabbos")
        assertEquals("Shabbos", text.title)
        assertEquals("From 4 PM Until 5 PM", text.body)
        assertEquals("", NotificationText("Reminder", "Reminder").body)
    }
}
