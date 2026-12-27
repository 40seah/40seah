package app.fortyseah.ui

import app.fortyseah.data.StoredEntry
import app.fortyseah.data.sync.SharingLine
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.screenkit.advance
import app.fortyseah.testing.Couple
import app.fortyseah.testing.History
import app.fortyseah.testing.MemoryRelay.Call
import app.fortyseah.testing.SharingTestPhone
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.add
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** When the app syncs, on either phone, and what follows a sync. Its waits move only by [advance]. */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncTimingTest {
    private val waits = UnconfinedTestDispatcher()
    private val couple = Couple()
    private val relay = couple.relay

    /** An app that counts how often its reminders were to be set again after a sync. */
    private inner class CountingPhone(
        phone: SharingTestPhone,
    ) {
        var told = 0
        var soon = false

        /** How long the phone takes to set its reminders. */
        var takes = Duration.ZERO
        val left = mutableListOf<Job>()
        private val platform =
            object : Platform {
                override fun finishAfterLeaving(job: Job) {
                    left += job
                }
            }
        val model: AppModel =
            appOn(phone, couple.clock, platform, waits) {
                told++
                soon = model.shares.plan().soon
                CoroutineScope(waits).launch { delay(takes) }
            }
    }

    private val her = CountingPhone(couple.herPhone)
    private val his = CountingPhone(couple.hisPhone)

    /** What is asked of the relay while [act] runs. */
    private fun asked(act: () -> Unit): List<Call> {
        val before = relay.calls.size
        act()
        return relay.calls.drop(before)
    }

    private fun paired(test: () -> Unit) {
        runBlocking { couple.pair(his.model.shares) }
        her.told = 0
        his.told = 0
        test()
    }

    @Test
    fun aBurstOfChangesIsSentOnce() =
        paired {
            val burst =
                asked {
                    repeat(5) {
                        if (it > 0) waits.advance(10.seconds)
                        couple.sheAdds()
                    }
                    waits.advance(60.seconds - 1.milliseconds)
                }
            assertEquals(emptyList(), burst)
            assertEquals(1, asked { waits.advance(1.milliseconds) }.count { it == Call.PUT })
            assertEquals(emptyList(), asked { waits.advance(1.days) })
        }

    @Test
    fun aSyncThatAFullPhoneCannotSaveIsShownAllTheSame() =
        paired {
            couple.sheAdds()
            couple.herPhone.room = 0
            val before = her.model.revision
            her.model.sync.syncNow()
            assertTrue(her.model.revision > before, "screens read again, though nothing was saved")
        }

    @Test
    fun aChangeWhileOneIsSentDoesNotStopIt() =
        paired {
            couple.sheAdds()
            val held = relay.holdRequests(Call.PUT)
            waits.advance(60.seconds)
            val before = relay.files.toMap()
            couple.sheAdds()
            held.complete(Unit)
            assertTrue(before != relay.files, "the first arrived")
            assertEquals(1, asked { waits.advance(60.seconds) }.count { it == Call.PUT })
        }

    @Test
    fun aFileOfHerOwnIsSentToo() {
        val another = couple.anotherPhone()
        another.store.entries.add(EntryType.BEDIKAH, couple.clock.now(), brooklyn)
        val file = runBlocking { appOn(another, couple.clock).records.exportFile(PASSPHRASE) }
        paired {
            assertEquals(ImportResult.DONE, runBlocking { her.model.records.importFile(file, PASSPHRASE) })
            assertEquals(1, asked { waits.advance(60.seconds) }.count { it == Call.PUT })
        }
    }

    @Test
    fun leavingTheAppSendsAtOnce() =
        paired {
            assertEquals(emptyList(), asked { her.model.leaveApp() }, "nothing to send")
            her.model.returnToApp()
            couple.sheAdds()
            assertEquals(1, asked { her.model.leaveApp() }.count { it == Call.PUT })
            assertEquals(emptyList(), asked { waits.advance(1.days) }, "it was sent already")
        }

    @Test
    fun leavingSendsAnEntryThatWasStillCountingDown() =
        paired {
            val before = couple.hers.entries.active()
            her.model.press()
            assertEquals(before, couple.hers.entries.active(), "not saved yet")
            assertEquals(1, asked { her.model.leaveApp() }.count { it == Call.PUT })
            assertEquals(1, (couple.hers.entries.active() - before).size)
            assertEquals(emptyList(), asked { waits.advance(1.days) })
        }

    @Test
    fun hisRemindersFollowACalendarThatComesOnceTheScreenIsGone() =
        paired {
            couple.sheAdds()
            runBlocking { couple.herSharing.sync() }
            val held = relay.holdRequests()
            his.model.returnToApp()
            his.model.leaveApp()
            his.model.platform = NoPlatform // As on Android once he swipes the app away.
            held.complete(Unit)
            assertTrue(his.told > 0)
        }

    @Test
    fun aFailedSendIsLeftToThePhone() =
        paired {
            relay.down = true
            couple.sheAdds()
            her.model.leaveApp()
            assertEquals(1, her.told)
            assertTrue(her.soon)
            assertEquals(emptyList(), asked { waits.advance(1.days) })
        }

    @Test
    fun aSyncThatIsStoppedIsLeftToThePhoneToo() =
        paired {
            couple.sheAdds()
            val _ = relay.holdRequests()
            val sync = CoroutineScope(waits).launch { her.model.sync.sync() }
            assertEquals(0, her.told)
            sync.cancel()
            assertEquals(1, her.told)
            assertTrue(her.soon)
        }

    @Test
    fun leavingAsksThePhoneForTimeUntilItIsSent() =
        paired {
            her.model.leaveApp()
            assertEquals(emptyList(), her.left, "nothing to send")
            couple.sheAdds()
            val held = relay.holdRequests()
            her.model.leaveApp()
            assertFalse(her.left.single().isCompleted)
            held.complete(Unit)
            assertTrue(her.left.single().isCompleted)
        }

    @Test
    fun aSyncInTheBackgroundEndsOnceTheRemindersAreSet() =
        paired {
            his.takes = 1.seconds
            val sync = his.model.sync.syncInBackground()
            assertEquals(1, his.told)
            assertFalse(sync.isCompleted, "the phone may stop the app once it ends")
            waits.advance(1.seconds)
            assertTrue(sync.isCompleted)
        }

    @Test
    fun removeNowEndsASyncInTheBackgroundToo() =
        paired {
            val held = relay.holdRequests()
            val sync = his.model.sync.syncInBackground()
            his.model.sync.stopSharing()
            his.model.sync.removeNow()
            assertTrue(sync.isCancelled)
            assertFalse(held.isCompleted)
            assertFalse(his.model.viewing)
        }

    @Test
    fun aSyncInTheBackgroundTakesThePlaceOfTheWait() =
        paired {
            couple.sheAdds()
            assertEquals(1, asked { her.model.sync.syncInBackground() }.count { it == Call.PUT })
            assertEquals(emptyList(), asked { waits.advance(1.days) })
        }

    @Test
    fun withNothingDueHerSyncInTheBackgroundOnlyAsksWhetherTheFileIsThere() =
        paired { assertEquals(listOf(Call.HAS), asked { her.model.sync.syncInBackground() }) }

    @Test
    fun comingBackChecksOnce() =
        paired {
            his.model.leaveApp()
            assertEquals(listOf(Call.GET), asked { his.model.returnToApp() })
            assertEquals(emptyList(), asked { waits.advance(1.days) })
        }

    @Test
    fun extraTapsStartNoSecondSync() =
        paired {
            val held = relay.holdRequests()
            val asked =
                asked {
                    repeat(5) { his.model.sync.syncNow() }
                    assertTrue(his.model.sync.syncing)
                    held.complete(Unit)
                }
            assertEquals(listOf(Call.GET), asked)
            assertFalse(his.model.sync.syncing)
            assertEquals(listOf(Call.GET), asked { his.model.sync.syncNow() })
        }

    @Test
    fun aNewFileRedrawsTodayAndSetsTheReminders() =
        paired {
            drawnStill(his.model) {
                val before = texts()
                couple.hers.add(History().apply { sighting("2026-12-14T06:30") })
                runBlocking { couple.herSharing.sync() }
                his.model.sync.syncNow()
                render()
                assertTrue(before != texts(), "$before")
            }
            assertEquals(1, his.told)
        }

    @Test
    fun hisRemindersAreSetAgainWhenHerCalendarComesAndGoes() {
        runBlocking { couple.pair(his.model.shares) }
        assertEquals(1, his.told)
        his.model.sync.stopSharing()
        assertEquals(2, his.told)
        assertEquals(SetupStep.WELCOME, his.model.setup.current)
        assertEquals(emptyList<StoredEntry>(), couple.his.entries.active())
    }

    @Test
    fun stoppingWithNoConnectionIsSeenAtOnceAndCanBeCutShort() =
        paired {
            val held = relay.holdRequests()
            val before = his.model.revision
            his.model.sync.stopSharing()
            assertEquals(SharingLine.REMOVING, his.model.line)
            assertTrue(his.model.revision > before, "the open page shows it before the server answers")
            assertTrue(his.model.viewing)
            his.model.sync.syncNow()
            his.model.sync.removeNow()
            assertFalse(his.model.viewing, "though two requests still wait for an answer")
            assertFalse(his.model.sync.syncing)
            assertFalse(held.isCompleted)
            assertEquals(SetupStep.WELCOME, his.model.setup.current)
        }

    @Test
    fun whatIsLeftOfAStopGoesOutAsTheAppIsUsed() =
        paired {
            relay.down = true
            her.model.sync.stopSharing()
            assertEquals(SharingLine.ENDING, her.model.line)
            relay.down = false
            her.model.returnToApp()
            assertEquals(SharingLine.OFF, her.model.line)
            assertEquals(emptyList(), asked { her.model.leaveApp() } + asked { her.model.returnToApp() })
        }

    @Test
    fun aPhoneThatDoesNotShareNeverConnects() {
        val phone = SharingTestPhone(couple.clock) { error("It connects") }
        // Any call to the key store would throw.
        phone.lock.busy = true
        val alone = CountingPhone(phone)
        repeat(24) {
            alone.model.sync.syncNow()
            alone.model.press()
            waits.advance(1.hours)
            couple.clock.advance(1.hours)
            alone.model.leaveApp()
            alone.model.returnToApp()
        }
        assertEquals(0, alone.told)
        assertFalse(alone.model.sync.syncing)
    }

    private companion object {
        const val PASSPHRASE = "correct horse"
    }
}
