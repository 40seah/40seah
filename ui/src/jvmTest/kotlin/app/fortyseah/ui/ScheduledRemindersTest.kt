package app.fortyseah.ui

import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.notify_public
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
    private val model = AppModel(store, NoPlatform, clock).also { it.chooseDefaultPlace(brooklyn) }

    private suspend fun schedule() = scheduledReminders(model, uses24HourClock = false)

    /** A separation on record, with notification details hidden behind [words]. */
    private fun hideDetails(words: String) {
        store.add(sampleSeparation())
        model.setNotificationPrefs(model.notificationPrefs().copy(discreet = true, discreetText = words))
    }

    @Test
    fun doneOnABedikahReminderChecksItOffOnce() =
        runBlocking {
            store.add(sampleSeparation())
            val scheduled = schedule()
            val bedikah = scheduled.first { it.reminder.bedikahSlot != null }
            assertNull(scheduled.first { it.reminder.bedikahSlot == null }.done)
            val count = store.entries.active().size
            model.checkOffReminder(assertNotNull(bedikah.done))
            assertEquals(count + 1, store.entries.active().size)
            model.checkOffReminder(bedikah.done)
            assertEquals(count + 1, store.entries.active().size)
        }

    @Test
    fun theCardShowsFullWordsEvenWithDetailsHidden() =
        runBlocking {
            hideDetails("Water the plants")
            val card = recentNotifications(model, uses24HourClock = false)
            val texts = listOfNotNull(card.next) + card.earlier
            assertTrue(texts.isNotEmpty())
            assertTrue(texts.none { it.text.text == "Water the plants" })
            assertEquals("Water the plants", schedule().first().text.text)
        }

    @Test
    fun hiddenDetailsWithNoOwnWordsSayOnlyReminder() =
        runBlocking {
            hideDetails("")
            val texts = schedule().map { it.text.text }
            assertTrue(texts.isNotEmpty())
            assertTrue(texts.all { it == string(Res.string.notify_public) })
        }

    @Test
    fun theFirstLineIsTheTitle() {
        val text = NotificationText("Shabbat\nApart from 4 PM\nHefsek before candles", "Shabbat")
        assertEquals("Shabbat", text.title)
        assertEquals("Apart from 4 PM Hefsek before candles", text.body)
        assertEquals("", NotificationText("Reminder", "Reminder").body)
    }
}
