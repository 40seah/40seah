package app.fortyseah.ui

import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.ui.model.ReminderText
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
    fun aReminderNamesNoCity() =
        runBlocking {
            // The hefsek reminder comes before her hefsek, the mikvah one after it.
            val texts = mutableListOf<NotificationText>()
            val kinds = mutableSetOf<Any>()
            for (history in listOf(sampleSighting(), sampleSeparation())) {
                val store = freshStore(clock).also { it.add(history) }
                clock.time = history.entries.last().at
                val model = AppModel(store, NoPlatform, clock).also { it.chooseDefaultPlace(brooklyn) }
                val ahead = scheduledReminders(model, uses24HourClock = false)
                val card = recentNotifications(model, uses24HourClock = false)
                texts += ahead.map { it.text } + (listOfNotNull(card.next) + card.earlier).map { it.text }
                kinds.addAll(ahead.map { it.reminder.text::class })
            }
            assertTrue(ReminderText.Hefsek::class in kinds && ReminderText.Mikvah::class in kinds, "$kinds")
            assertTrue(texts.none { "Brooklyn" in it.text || "Brooklyn" in it.public }, "$texts")
        }

    @Test
    fun theFirstLineIsTheTitle() {
        val text = NotificationText("Shabbat\nApart from 4 PM\nHefsek before candles", "Shabbat")
        assertEquals("Shabbat", text.title)
        assertEquals("Apart from 4 PM Hefsek before candles", text.body)
        assertEquals("", NotificationText("Reminder", "Reminder").body)
    }
}
