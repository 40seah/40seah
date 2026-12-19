package app.fortyseah.ui

import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.ui.text.NotificationText
import app.fortyseah.ui.text.checkOffReminder
import app.fortyseah.ui.text.recentNotifications
import app.fortyseah.ui.text.scheduledReminders
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** What each phone's scheduler is handed, and what a reminder's Done hands back. */
class ScheduledRemindersTest {
    private val clock = TestClock(Instant.parse("2026-12-06T13:00:00Z"))
    private val store = freshStore(clock)
    private val model = AppModel(store, NoPlatform, clock).also { it.currentPlace = brooklyn }

    @Test
    fun doneOnABedikahReminderChecksItOffOnce() =
        runBlocking {
            store.add(sampleSeparation())
            val scheduled = scheduledReminders(model, uses24HourClock = false)
            val bedikah = scheduled.first { it.reminder.bedikahSlot != null }
            assertNull(scheduled.first { it.reminder.bedikahSlot == null }.done)
            val count = store.entries.active().size
            model.checkOffReminder(assertNotNull(bedikah.done))
            assertEquals(count + 1, store.entries.active().size)
            model.checkOffReminder(bedikah.done)
            assertEquals(count + 1, store.entries.active().size)
        }

    @Test
    fun theCardShowsFullWordsEvenWithDiscreetWordingOn() =
        runBlocking {
            store.add(sampleSeparation())
            model.setNotificationPrefs(
                model.notificationPrefs().copy(discreet = true, discreetText = "Water the plants"),
            )
            val card = recentNotifications(model, uses24HourClock = false)
            val texts = listOfNotNull(card.next) + card.earlier
            assertTrue(texts.isNotEmpty())
            assertTrue(texts.none { it.text.text == "Water the plants" })
            assertEquals("Water the plants", scheduledReminders(model, uses24HourClock = false).first().text.text)
        }

    @Test
    fun theFirstLineIsTheTitle() {
        val text = NotificationText("Shabbos\nApart from 4 PM\nHefsek before candles", "Shabbos")
        assertEquals("Shabbos", text.title)
        assertEquals("Apart from 4 PM Hefsek before candles", text.body)
        assertEquals("", NotificationText("Reminder", "Reminder").body)
    }
}
