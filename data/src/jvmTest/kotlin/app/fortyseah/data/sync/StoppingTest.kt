package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.testing.AppStopped
import app.fortyseah.testing.Couple
import app.fortyseah.testing.MemoryRelay.Call
import app.fortyseah.testing.SharingTestPhone
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

class StoppingTest {
    private val couple = Couple()
    private val relay = couple.relay
    private val clock = couple.clock

    private fun paired(test: suspend TestScope.() -> Unit) =
        runTest {
            couple.pair()
            relay.calls.clear()
            test()
        }

    private fun assertGoneFromHisPhone(endedThere: Boolean) {
        assertEquals(emptyList(), couple.his.currentCalendar() + couple.his.changeLog.all())
        assertEquals(emptyList(), couple.his.entries.allRecords())
        assertTrue(couple.his.canEdit)
        assertFalse(couple.hisSharing.on)
        assertEquals(endedThere, couple.hisSharing.endedThere)
        assertEquals(1, couple.hisPhone.removed)
    }

    private fun assertNote(
        note: Note,
        box: Box,
    ) = assertEquals(note, (couple.opened(box) as? Opened.Over)?.note)

    @Test
    fun herStoppingRemovesItFromHisPhone() =
        paired {
            val keys = couple.keys()
            val locked = base64Url.decode(couple.sending.link.lockedRoot)
            couple.herSharing.stop()
            assertFalse(couple.herSharing.on)
            assertNull(couple.herPhone.lock.unlock(locked), "her key is forgotten")
            assertEquals(SharingLine.OFF, couple.herSharing.status().line)
            assertNote(Note.ENDED, keys.calendar)
            assertTrue(couple.hisSharing.sync())
            assertGoneFromHisPhone(endedThere = true)
            couple.hisSharing.sawEnded()
            assertFalse(couple.hisSharing.endedThere)
        }

    @Test
    fun stoppingOfflineGetsThroughLater() =
        paired {
            relay.down = true
            couple.herSharing.stop()
            assertEquals(SharingLine.ENDING, couple.herSharing.status().line)
            assertTrue(couple.herSharing.plan().soon)
            couple.herPhone.open()
            couple.herSharing.sync()
            assertEquals(SharingLine.ENDING, couple.herSharing.status().line)
            relay.down = false
            couple.herSharing.sync()
            assertEquals(SharingLine.OFF, couple.herSharing.status().line)
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = true)

            val other = Couple()
            other.pair()
            other.relay.down = true
            other.hisSharing.stop()
            assertEquals(SharingLine.REMOVING, other.hisSharing.status().line)
            assertTrue(other.his.viewing && other.hisSharing.plan().soon)
            other.hisPhone.open()
            other.relay.down = false
            assertTrue(other.hisSharing.sync())
            assertFalse(other.his.viewing || other.hisSharing.endedThere)
        }

    @Test
    fun theAppClosedWhileStoppingStillEndsIt() =
        runTest {
            // The old file goes, then the note comes.
            for (call in 1..2) {
                for (onceDone in listOf(false, true)) {
                    for (hers in listOf(true, false)) {
                        val closed = "closed at request $call, once done: $onceDone, on her phone: $hers"
                        val couple = Couple()
                        couple.pair()
                        val phone = if (hers) couple.herPhone else couple.hisPhone
                        couple.relay.stopBefore(call, onceDone)
                        assertFailsWith<AppStopped>(closed) { phone.sharing.stop() }
                        phone.open()
                        phone.sharing.sync()
                        couple.herSharing.sync()
                        couple.hisSharing.sync()
                        assertFalse(couple.his.viewing, closed)
                        val hersNow = if (hers) SharingLine.OFF else SharingLine.STOPPED_THERE
                        assertEquals(hersNow, couple.herSharing.status().line, closed)
                    }
                }
            }
        }

    @Test
    fun stoppingDuringASendStillEnds() =
        paired {
            val keys = couple.keys()
            couple.sheAdds()
            val held = CompletableDeferred<Unit>()
            val sending = CompletableDeferred<Unit>()
            relay.before = {
                if (it == Call.PUT) {
                    sending.complete(Unit)
                    held.await()
                }
            }
            val sync = launch { couple.herSharing.sync() }
            sending.await()
            val stop = launch { couple.herSharing.stop() }
            testScheduler.runCurrent()
            assertEquals(listOf(Call.GET, Call.PUT), relay.calls, "stopping waits for the send")
            held.complete(Unit)
            sync.join()
            stop.join()
            assertEquals(listOf(Call.GET, Call.PUT, Call.DELETE, Call.PUT), relay.calls)
            assertNote(Note.ENDED, keys.calendar)
            couple.hisSharing.sync()
            repeat(2) {
                couple.herSharing.sync()
                couple.hisSharing.sync()
            }
            assertGoneFromHisPhone(endedThere = true)
        }

    @Test
    fun aSendGivenUpHalfwayAndThenStoppedStillEnds() =
        paired {
            val keys = couple.keys()
            couple.sheAdds()
            val sending = CompletableDeferred<Unit>()
            relay.before = {
                if (it == Call.PUT && !sending.isCompleted) {
                    sending.complete(Unit)
                    CompletableDeferred<Unit>().await()
                }
            }
            val sync = launch { couple.herSharing.sync() }
            sending.await()
            sync.cancel()
            couple.herSharing.stop()
            assertNote(Note.ENDED, keys.calendar)
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = true)
        }

    @Test
    fun stoppingWhileHerKeyWaitsEndsIt() =
        runTest {
            val code = couple.hisSharing.newCode()
            relay.loseAnswerTo(Call.PUT_PAIRING)
            assertEquals(ShareResult.WAITING, couple.herSharing.share(code.text))
            couple.herSharing.stop()
            assertEquals(ShowResult.NOTHING_YET, couple.hisSharing.lookForCalendar(code))
            assertFalse(couple.his.viewing)
            assertEquals(ShareState(), couple.his.shareState)
        }

    @Test
    fun aPhoneThatLostItsKeyCanStop() =
        paired {
            couple.herPhone.lock.lost = true
            couple.herSharing.sync()
            couple.herSharing.stop()
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = true)

            val other = Couple()
            other.pair()
            other.hisPhone.lock.lost = true
            other.hisSharing.sync()
            other.hisSharing.stop()
            assertFalse(other.his.viewing)
            other.herSharing.sync()
            assertEquals(SharingLine.STOPPED_THERE, other.herSharing.status().line)
        }

    @Test
    fun aKeyStoreThatFailsDoesNotKeepAPhoneFromStopping() =
        paired {
            couple.herPhone.lock.busy = true
            couple.hisPhone.lock.busy = true
            couple.herSharing.stop()
            assertFalse(couple.herSharing.on)
            couple.hisSharing.stop()
            assertGoneFromHisPhone(endedThere = false)
        }

    @Test
    fun hisStoppingTellsHerPhone() =
        paired {
            val keys = couple.keys()
            couple.hisSharing.every = 15.minutes
            relay.before = { assertTrue(couple.his.viewing, "it goes only once his note got through") }
            couple.hisSharing.stop()
            relay.before = {}
            assertGoneFromHisPhone(endedThere = false)
            assertEquals(ShareState(), couple.his.shareState, "and what he chose for it")
            assertNote(Note.STOPPED, keys.receipt)
            couple.herSharing.sync()
            assertEquals(SharingLine.STOPPED_THERE, couple.herSharing.status().line)
            assertFalse(keys.calendar.name in relay.files)
            couple.sheAdds()
            relay.calls.clear()
            assertFalse(couple.herSharing.plan().soon)
            assertNull(couple.herSharing.plan().every)
            couple.herSharing.sync()
            assertEquals(emptyList(), relay.calls)

            couple.herSharing.stop()
            assertEquals(ShareState(), couple.hers.shareState, "no note to a phone that stopped")
            assertEquals(emptyList(), relay.calls)
        }

    @Test
    fun removeNowLeavesNothingWaiting() =
        paired {
            couple.hisSharing.removeNow()
            assertTrue(couple.his.viewing, "only once he stopped")
            relay.down = true
            couple.hisSharing.stop()
            couple.hisSharing.removeNow()
            assertGoneFromHisPhone(endedThere = false)
            val plan = couple.hisSharing.plan()
            assertEquals(false to null, plan.soon to plan.every)
        }

    @Test
    fun aNoteIsWrittenIntoANewBox() =
        paired {
            val keys = couple.keys()
            relay.before = { if (it == Call.PUT) relay.down = true }
            couple.herSharing.stop()
            couple.hisSharing.stop()
            relay.before = {}
            relay.down = false
            relay.calls.clear()
            couple.herSharing.sync()
            assertEquals(listOf(Call.DELETE, Call.PUT), relay.calls)
            assertNote(Note.ENDED, keys.calendar)
            relay.calls.clear()
            couple.hisSharing.sync()
            assertEquals(listOf(Call.DELETE, Call.PUT), relay.calls)
            assertNote(Note.STOPPED, keys.receipt)
        }

    private suspend fun forgottenNote(alsoLosesHisKey: Boolean) {
        val couple = Couple()
        couple.pair()
        val keys = couple.keys()
        couple.herSharing.stop()
        couple.relay.forget(keys.calendar.name)
        couple.hisPhone.lock.lost = alsoLosesHisKey
        couple.hisSharing.sync()
        repeat(29) {
            couple.clock.advance(1.days)
            couple.hisSharing.sync()
        }
        assertTrue(couple.his.viewing, "29 days")
        couple.clock.advance(1.days)
        assertTrue(couple.hisSharing.sync())
        assertFalse(couple.his.viewing)
        assertTrue(couple.hisSharing.endedThere)
        assertEquals(emptyList(), couple.his.currentCalendar())
        val left = SealedFile.open(couple.relay.files.getValue(keys.receipt.name), keys.receipt, JcaPhoneCrypto)
        assertEquals(Note.STOPPED, (left as? Opened.Over)?.note)
        assertEquals(emptyList(), couple.his.shareState.waitingNotes)
    }

    @Test
    fun aForgottenNoteStillEndsIt() =
        runTest {
            forgottenNote(alsoLosesHisKey = false)
            forgottenNote(alsoLosesHisKey = true)
        }

    @Test
    fun anOldNoteWaitsBehindANewSharing() =
        paired {
            relay.down = true
            couple.herSharing.stop()
            val second = SharingTestPhone(clock) { relay }
            relay.before = { relay.down = it == Call.DELETE }
            val code = second.sharing.newCode()
            assertEquals(ShareResult.SHARED, couple.herSharing.share(code.text))
            assertEquals(ShowResult.SHOWN, second.sharing.lookForCalendar(code))
            couple.herSharing.sync()
            assertEquals(SharingLine.MATCHED, couple.herSharing.status().line, "though the note did not get through")
            assertTrue(couple.herSharing.plan().soon)
            relay.before = {}
            relay.down = false
            couple.herSharing.sync()
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = true)
            assertFalse(second.sharing.sync())
            assertTrue(second.store.viewing)
        }

    @Test
    fun aClockChangeDoesNotDropANote() =
        runTest {
            for (jump in listOf(-40, 31, 400)) {
                val couple = Couple()
                couple.pair()
                couple.relay.down = true
                couple.herSharing.stop()
                for (by in listOf(jump, -jump)) {
                    couple.clock.advance(by.days)
                    couple.herSharing.sync()
                }
                assertEquals(SharingLine.ENDING, couple.herSharing.status().line, "$jump days")
                couple.relay.down = false
                couple.herSharing.sync()
                couple.hisSharing.sync()
                assertFalse(couple.his.viewing, "$jump days")
            }
        }

    /** Taps Stop on [phone] while its sync waits at the request [at], and leaves both waiting there. */
    private suspend fun TestScope.stopDuringASync(
        phone: SharingTestPhone,
        at: Call,
        then: suspend (sync: Job, stop: Job) -> Unit,
    ) {
        val held = CompletableDeferred<Unit>()
        relay.before = { if (it == at) held.await() }
        val sync = launch { phone.sharing.sync() }
        testScheduler.runCurrent()
        val stop = launch { phone.sharing.stop() }
        testScheduler.runCurrent()
        assertEquals(at, relay.calls.last(), "both wait")
        relay.before = {}
        then(sync, stop)
        held.complete(Unit)
        joinAll(sync, stop)
    }

    @Test
    fun herStopHoldsThoughTheAppClosesDuringASend() =
        paired {
            val keys = couple.keys()
            couple.sheAdds()
            stopDuringASync(couple.herPhone, Call.PUT) { sync, stop ->
                assertFalse(couple.herSharing.on)
                assertEquals(SharingLine.ENDING to true, couple.herSharing.status().run { line to dot })
                assertTrue(couple.herSharing.plan().soon)
                sync.cancel()
                stop.cancel()
            }
            couple.herPhone.open()
            assertEquals(SharingLine.ENDING, couple.herSharing.status().line)
            couple.herSharing.sync()
            assertNote(Note.ENDED, keys.calendar)
            assertEquals(0, couple.herPhone.lock.opens, "her key is forgotten")
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = true)
        }

    @Test
    fun herStopHoldsThoughItIsCancelledWhileItWaits() =
        paired {
            couple.sheAdds()
            stopDuringASync(couple.herPhone, Call.PUT) { _, stop -> stop.cancel() }
            assertEquals(SharingLine.ENDING, couple.herSharing.status().line, "the send ended after it")
            couple.herSharing.sync()
            assertEquals(ShareState(), couple.hers.shareState)
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = true)
        }

    @Test
    fun hisStopHoldsThoughTheAppClosesDuringACheck() =
        paired {
            couple.sheAdds()
            couple.herSharing.sync()
            stopDuringASync(couple.hisPhone, Call.GET) { sync, stop ->
                assertEquals(SharingLine.REMOVING to true, couple.hisSharing.status().run { line to dot })
                assertTrue(couple.hisSharing.plan().soon)
                sync.cancel()
                stop.cancel()
            }
            couple.hisPhone.open()
            assertEquals(SharingLine.REMOVING, couple.hisSharing.status().line)
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = false)
        }

    @Test
    fun noFileIsBegunOrTakenOnceSomeoneStopped() =
        paired {
            couple.sheAdds()
            couple.herSharing.sync()
            val before = couple.his.currentCalendar()
            relay.calls.clear()
            stopDuringASync(couple.hisPhone, Call.GET) { _, stop -> stop.cancel() }
            assertEquals(before, couple.his.currentCalendar(), "he does not take it")
            assertEquals(SharingLine.REMOVING, couple.hisSharing.status().line)

            couple.sheAdds()
            relay.calls.clear()
            stopDuringASync(couple.herPhone, Call.GET) { _, _ -> }
            assertEquals(listOf(Call.GET, Call.DELETE, Call.PUT), relay.calls, "only her note is sent")
        }

    @Test
    fun aStopHoldsThoughTheShareAfterItFails() =
        paired {
            val code = SharingTestPhone(clock) { relay }.sharing.newCode()
            couple.sheAdds()
            stopDuringASync(couple.herPhone, Call.PUT) { _, stop -> stop.cancel() }
            relay.refuses = true
            assertEquals(ShareResult.SERVER_BUSY, couple.herSharing.share(code.text))
            assertEquals(SharingLine.ENDING, couple.herSharing.status().line)
            relay.refuses = false
            couple.herSharing.sync()
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = true)
        }

    @Test
    fun aStopThatCannotBeSavedDoesNotLookDone() =
        paired {
            for (phone in listOf(couple.herPhone, couple.hisPhone)) {
                val before = phone.store.shareState
                phone.room = 0
                phone.sharing.stop()
                assertTrue(phone.sharing.on)
                assertFalse(phone.sharing.status().line in listOf(SharingLine.ENDING, SharingLine.REMOVING))
                assertEquals(before, phone.store.shareState)
                assertEquals(emptyList(), relay.calls, "the other phone is not told")
                phone.room = null
            }
            couple.herSharing.stop()
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = true)
        }

    @Test
    fun aNoteIsDroppedAfterThirtyDays() =
        paired {
            relay.down = true
            couple.herSharing.stop()
            repeat(29) {
                clock.advance(1.days)
                couple.herSharing.sync()
            }
            assertEquals(SharingLine.ENDING, couple.herSharing.status().line)
            clock.advance(1.days)
            couple.herSharing.sync()
            assertEquals(ShareState(lastFailure = "no connection"), couple.hers.shareState)
        }
}
