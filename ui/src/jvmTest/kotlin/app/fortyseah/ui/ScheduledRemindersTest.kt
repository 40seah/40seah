package app.fortyseah.ui

import app.fortyseah.engine.facts.RestState
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.places.Place
import app.fortyseah.screenkit.string
import app.fortyseah.shell.NotificationText
import app.fortyseah.testing.EVERY_BEDIKAH
import app.fortyseah.testing.History
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.add
import app.fortyseah.testing.at
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.mikvahDue
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.ui.model.BackupReminders
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.Reminder
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.ReminderSpan
import app.fortyseah.ui.model.ReminderText
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.notify_backup
import app.fortyseah.ui.res.notify_public
import app.fortyseah.ui.text.RecentNotifications
import app.fortyseah.ui.text.ScheduledReminder
import app.fortyseah.ui.text.backupReminders
import app.fortyseah.ui.text.checkOffReminder
import app.fortyseah.ui.text.recentNotifications
import app.fortyseah.ui.text.reminderText
import app.fortyseah.ui.text.scheduledReminders
import app.fortyseah.zmanim.plusDays
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** What each phone's scheduler is handed, and what a reminder's Done hands back. */
class ScheduledRemindersTest {
    private val clock = TestClock(Instant.parse("2026-12-06T13:00:00Z"))
    private val store = freshStore(clock)
    private val model = AppModel(store, NoPlatform, clock).also { it.locations.chooseDefaultPlace(brooklyn) }

    private suspend fun schedule() = scheduledReminders(model, uses24HourClock = false, ReminderSpan.ANDROID)

    /** A separation on record, with notification details hidden behind [words]. */
    private fun hideDetails(words: String) {
        store.add(sampleSeparation())
        model.settings.setNotificationPrefs(
            model.settings.notificationPrefs().copy(discreet = true, discreetText = words),
        )
    }

    @Test
    fun doneOnABedikahReminderChecksItOffOnce() =
        runBlocking {
            store.add(sampleSeparation())
            store.settings.saveBedikahPlan(EVERY_BEDIKAH)
            model.settings.setNotificationPrefs(everyReminderOn)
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

    /** What the phone is handed, and what Today's card shows, just after [history] at [place]. */
    private suspend fun textsAfter(
        history: History,
        place: Place = brooklyn,
        prefs: NotificationPrefs = NotificationPrefs(),
    ): Pair<List<ScheduledReminder>, RecentNotifications> {
        val store = freshStore(clock).also { it.add(history) }
        store.settings.saveBedikahPlan(EVERY_BEDIKAH)
        clock.time = history.entries.last().at
        val model = AppModel(store, NoPlatform, clock)
        model.locations.chooseDefaultPlace(place)
        model.settings.setNotificationPrefs(prefs)
        return scheduledReminders(model, false, ReminderSpan.IPHONE) to recentNotifications(model, false)
    }

    /** Between them they have every kind: before a hefsek, after one, and after a mikvah. */
    private val histories = listOf(sampleSighting(), sampleSeparation(), sampleCycle())

    @Test
    fun aReminderWithATimeNamesItsCityAndNoOtherDoes() =
        runBlocking {
            val scheduled = histories.flatMap { textsAfter(it, prefs = everyReminderOn).first }
            assertEquals(ReminderKind.entries.toSet(), scheduled.map { it.reminder.kind }.toSet())
            val city = " - ${brooklyn.label}"
            for ((_, text) in scheduled) {
                val lines = text.text.lines()
                assertTrue(lines.all { (TIME in it) == (city in it) }, text.text)
            }
            // Beside the time, wherever the words put it.
            val timed = scheduled.flatMap { it.text.text.lines() }.filter { TIME in it }
            assertTrue(timed.all { Regex("[AP]M" + Regex.escape(city)) in it }, "$timed")
        }

    /** Friday, December 11, 2026, 4:12 PM to Shabbos 7:15 AM in New York. */
    private val friday = Instant.parse("2026-12-11T21:12:00Z")..<Instant.parse("2026-12-12T12:15:00Z")
    private val fridayInWords = "from Friday 4:12\u00A0PM to Shabbos 7:15\u00A0AM - Brooklyn"
    private val apartOnFriday =
        ReminderText.RestStatus(false, RestState.SeparatedPart(listOf(friday)), hefsekDue = false)

    private suspend fun said(note: ReminderText.RestStatus): String {
        val reminder = Reminder(ReminderKind.REST_STATUS, friday.start, note, friday.endExclusive)
        return reminderText(reminder, NotificationPrefs(), brooklyn.timeZone, false, "Brooklyn").text
    }

    @Test
    fun aShabbosApartForPartNamesTheCityOnceForItsTwoTimes() =
        runBlocking { assertEquals("Apart $fridayInWords", said(apartOnFriday)) }

    @Test
    fun aShabbosWithABedikahAloneIsNotSaidToBePermittedAllOfIt() =
        runBlocking {
            val checked = "Permitted, but $fridayInWords, only after a clean bedikah"
            assertEquals(checked, said(apartOnFriday.copy(state = RestState.AllPermitted, bedikahIn = friday)))
            assertEquals("Apart $fridayInWords\n$checked", said(apartOnFriday.copy(bedikahIn = friday)))
        }

    @Test
    fun theNoteBeforeYomTovHasAVisitorOfROvadiaYosefPrepareOnMikvahNightItself() =
        runBlocking {
            // Synthetic, from Eretz Yisrael: mikvah night is the second night of the last days of Pesach 5787.
            store.add(mikvahDue(LocalDate(2027, 4, 28), jerusalem))
            clock.time = Instant.parse("2027-04-27T12:00:00Z")
            val ways =
                listOf(PresetId.OVADIA_YOSEF, PresetId.MORDECHAI_ELIYAHU).map { preset ->
                    model.settings.choosePreset(preset)
                    val note = schedule().first { it.reminder.kind == ReminderKind.REST_STATUS }
                    note.text.text
                        .lines()
                        .last()
                }
            val night = "Mikvah night is Wednesday"
            assertTrue(ways.all { it.startsWith(night) }, "$ways")
            assertEquals(listOf(true, false), ways.map { "Prepare that night" in it }, "$ways")
            assertEquals(listOf(false, true), ways.map { "before candle lighting" in it }, "$ways")
        }

    @Test
    fun lockedOrHiddenAReminderNamesNoCity() =
        runBlocking {
            val hidden = NotificationPrefs(discreet = true)
            for (history in histories) {
                assertTrue(textsAfter(history).first.none { "Brooklyn" in it.text.public })
                assertTrue(textsAfter(history, prefs = hidden).first.none { "Brooklyn" in it.text.text })
            }
        }

    @Test
    fun todaysCardNamesNoCity() =
        runBlocking {
            for (history in histories) {
                val card = textsAfter(history).second
                val texts = listOfNotNull(card.next) + card.earlier
                assertTrue(texts.isNotEmpty())
                assertTrue(texts.none { "Brooklyn" in it.text.text || "Brooklyn" in it.time }, "$texts")
            }
        }

    @Test
    fun aPlaceWithNoNameAddsNothing() =
        runBlocking {
            val texts = textsAfter(sampleSighting(), brooklyn.copy(label = null)).first.map { it.text.text }
            assertTrue(texts.any { TIME in it })
            assertTrue(texts.none { " - " in it }, "$texts")
        }

    private suspend fun backupsNow() =
        backupReminders(AppModel(store, NoPlatform, clock), setOf(BackupReminders.SAMSUNG))

    @Test
    fun theLastOpenedDayIsKeptThroughRebuildsBehindTheApp() =
        runBlocking {
            val set = backupsNow()
            assertEquals(2, set.size)
            clock.time += 3.days
            assertEquals(set, backupsNow())
            model.leaveApp()

            // The last of the two, which falls on no Shabbos here.
            suspend fun last() = backupsNow().last().at.date
            val left = last()
            assertEquals(
                set
                    .last()
                    .at.date
                    .plusDays(3),
                left,
            )
            clock.time += 1.days
            model.returnToApp()
            assertEquals(left.plusDays(1), last())
        }

    @Test
    fun aBackupSaysOnlyReminderLockedAndHerWordsWithDetailsHidden() =
        runBlocking {
            val reminder = string(Res.string.notify_public)
            assertEquals(NotificationText(string(Res.string.notify_backup), reminder), backupsNow().first().text)
            hideDetails("Water the plants")
            assertEquals(NotificationText("Water the plants", reminder), backupsNow().first().text)
        }

    @Test
    fun aReminderThatComesOnShabbosOrYomTovDoesNotShow() {
        fun mayRemind(at: String): Boolean {
            clock.time = brooklyn.at(at)
            return model.reminders.mayRemind()
        }
        assertTrue(mayRemind("2027-01-07T12:00"))
        // Friday, January 8: candles are lit at about half past four, and Shabbos ends on Saturday evening.
        assertTrue(mayRemind("2027-01-08T15:00"))
        assertFalse(mayRemind("2027-01-08T18:00"), "Shabbos")
        assertFalse(mayRemind("2027-01-09T12:00"), "Shabbos day")
        assertTrue(mayRemind("2027-01-09T21:00"))
        assertFalse(mayRemind("2027-04-22T12:00"), "Yom Tov")
    }

    @Test
    fun aPhoneNeedsABackupOnlyForWhatMayStopItsReminders() {
        assertEquals(emptySet(), model.reminders.backupsNeeded(pausesWhenUnused = null, hasNeverSleepingList = false))
        assertEquals(emptySet(), model.reminders.backupsNeeded(pausesWhenUnused = false, hasNeverSleepingList = false))
        assertEquals(setOf(BackupReminders.PAUSED), model.reminders.backupsNeeded(true, hasNeverSleepingList = false))
        assertEquals(setOf(BackupReminders.SAMSUNG), model.reminders.backupsNeeded(false, hasNeverSleepingList = true))
        model.setFlag(Flag.NEVER_SLEEPING, true)
        assertEquals(setOf(BackupReminders.PAUSED), model.reminders.backupsNeeded(true, hasNeverSleepingList = true))
    }

    private companion object {
        /** A clock time in English. */
        val TIME = Regex("\\d{1,2}:\\d{2}\\u00A0[AP]M")
    }
}
