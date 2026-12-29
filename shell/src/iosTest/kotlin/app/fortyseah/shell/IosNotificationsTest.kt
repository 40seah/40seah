package app.fortyseah.shell

import kotlinx.datetime.LocalDateTime
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDateComponentUndefined
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** What iOS is given. Its notification center itself needs an app around it, which a test has not. */
class IosNotificationsTest {
    private val now = Instant.parse("2026-12-29T14:18:00Z")

    private fun request(at: NotificationTime) =
        PhoneNotification("synthetic", NotificationText("Title\nBody", "Public"), at, button = mapOf("day" to "2"))
            .request(now, "some:Public")

    private fun ahead(by: Duration) = request(NotificationTime.At(now + by))

    @Test
    fun aMomentAheadBecomesASpanOfTime() {
        val trigger = ahead(90.seconds)?.trigger as UNTimeIntervalNotificationTrigger
        assertEquals(90.0, trigger.timeInterval)
        assertFalse(trigger.repeats)
    }

    @Test
    fun aTimeOnThePhonesClockIsMatchedInTheGregorianCalendar() {
        val at = NotificationTime.OnPhoneClock(LocalDateTime(2027, 1, 3, 9, 30))
        val time = (request(at)?.trigger as UNCalendarNotificationTrigger).dateComponents
        assertEquals(NSCalendarIdentifierGregorian, time.calendar?.calendarIdentifier)
        assertEquals(listOf(2027L, 1L, 3L, 9L, 30L), listOf(time.year, time.month, time.day, time.hour, time.minute))
        assertEquals(NSDateComponentUndefined, time.nanosecond)
    }

    @Test
    fun oneAMomentAwayIsLeftOut() {
        assertNull(ahead(999.milliseconds))
        assertNull(ahead(-90.seconds))
        assertNotNull(ahead(1.seconds))
    }

    @Test
    fun itsWordsCategoryAndButtonValuesAreKept() {
        val request = assertNotNull(ahead(90.seconds))
        assertEquals("synthetic", request.identifier)
        assertEquals("Title", request.content.title)
        assertEquals("Body", request.content.body)
        assertEquals("some:Public", request.content.categoryIdentifier)
        assertEquals(mapOf<Any?, Any?>("day" to "2"), request.content.userInfo)
    }
}
