package app.fortyseah.shell

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

/** What an app hands the phone to show. */
class PhoneNotificationTest {
    @Test
    fun onlyAnExactOneThatThePhoneAllowsHasNoWindow() {
        assertNull(NotificationTiming.EXACT.window(exactAllowed = true))
        assertEquals(10.minutes, NotificationTiming.EXACT.window(exactAllowed = false))
        assertEquals(10.minutes, NotificationTiming.ABOUT.window(exactAllowed = false))
        assertEquals(10.minutes, NotificationTiming.ABOUT.window(exactAllowed = true))
    }

    @Test
    fun theFirstLineIsTheTitle() {
        val text = NotificationText("Shabbos\nFrom 4 PM\nUntil 5 PM", "Shabbos")
        assertEquals("Shabbos", text.title)
        assertEquals("From 4 PM Until 5 PM", text.body)
        assertEquals("", NotificationText("Reminder", "Reminder").body)
    }
}
