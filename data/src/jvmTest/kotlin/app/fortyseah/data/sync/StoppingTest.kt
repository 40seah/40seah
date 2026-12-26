package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.testing.AppStopped
import app.fortyseah.testing.Couple
import app.fortyseah.testing.MemoryRelay.Call
import app.fortyseah.testing.SharingTestPhone
import app.fortyseah.testing.inANewerFormat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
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
            couple.hisSharing.sync()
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
            assertNull(other.hisSharing.plan().every, "it is no longer checked")
            other.hisPhone.open()
            other.relay.down = false
            other.hisSharing.sync()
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
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = false)
            couple.assertNotesAreOut(couple.hisPhone)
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

    /** Puts the file in [box] in a format that the phone it is for does not know. */
    private fun Couple.makeNewer(box: Box) = relay.files.set(box.name, relay.files.getValue(box.name).inANewerFormat())

    @Test
    fun aPhoneTooOldForTheOthersFileStillReadsItsNote() =
        paired {
            couple.makeNewer(couple.keys().calendar)
            couple.hisSharing.sync()
            assertEquals(SharingLine.UPDATE_THIS, couple.hisSharing.status().line)
            couple.herSharing.stop()
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = true)

            val other = Couple()
            other.pair()
            other.makeNewer(other.keys().receipt)
            other.herSharing.sync()
            assertEquals(SharingLine.UPDATE_THIS, other.herSharing.status().line)
            other.hisSharing.stop()
            other.herSharing.sync()
            assertEquals(SharingLine.STOPPED_THERE, other.herSharing.status().line)
        }

    @Test
    fun removeNowLeavesNothingWaiting() =
        paired {
            couple.hisSharing.removeNow()
            assertTrue(couple.his.viewing, "only once he stopped")
            relay.down = true
            couple.hisSharing.stop()
            couple.hisSharing.removeNow()
            couple.hisSharing.sync()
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

    /** [phone] gives up what it is sending, and stops. Then that gets through after all, over its note. */
    private suspend fun TestScope.stopThenLandLate(phone: SharingTestPhone) {
        relay.before = { if (it == Call.PUT) awaitCancellation() }
        val sync = launch { phone.sharing.sync() }
        testScheduler.runCurrent()
        sync.cancel()
        relay.before = {}
        phone.sharing.stop()
        assertEquals(SharingLine.OFF to false, phone.sharing.status().run { line to dot })
        assertTrue(relay.landLate())
    }

    @Test
    fun aFileThatLandsOverHerNoteIsReplacedByIt() =
        paired {
            val keys = couple.keys()
            couple.sheAdds()
            stopThenLandLate(couple.herPhone)
            couple.hisSharing.sync()
            assertEquals(SharingLine.UPDATED to false, couple.hisSharing.status().run { line to dot })
            relay.calls.clear()
            clock.advance(59.minutes)
            couple.herSharing.sync()
            assertEquals(emptyList(), relay.calls, "it may land yet")
            assertEquals(false to 1.days, couple.herSharing.plan().run { soon to every })
            clock.advance(1.minutes)
            couple.herSharing.sync()
            assertEquals(listOf(Call.GET, Call.DELETE, Call.PUT), relay.calls)
            assertNote(Note.ENDED, keys.calendar)
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = true)
            couple.assertNotesAreOut(couple.herPhone)
            assertEquals(false to null, couple.herSharing.plan().run { soon to every })
        }

    @Test
    fun aReceiptThatLandsOverHisNoteIsReplacedByIt() =
        paired {
            val keys = couple.keys()
            couple.sheAdds()
            couple.herSharing.sync()
            stopThenLandLate(couple.hisPhone)
            couple.herSharing.sync()
            assertEquals(SharingLine.MATCHED, couple.herSharing.status().line)
            clock.advance(1.hours)
            couple.hisSharing.sync()
            assertNote(Note.STOPPED, keys.receipt)
            couple.herSharing.sync()
            assertEquals(SharingLine.STOPPED_THERE, couple.herSharing.status().line)
        }

    @Test
    fun aNoteTheRelayLostWithinTheHourIsLeftAgain() =
        paired {
            val keys = couple.keys()
            couple.herSharing.stop()
            relay.forget(keys.calendar.name)
            clock.advance(1.hours)
            couple.herSharing.sync()
            assertNote(Note.ENDED, keys.calendar)
        }

    @Test
    fun aNoteThatIsNotThereAndCannotBeLeftAgainHasNotGotThrough() =
        paired {
            couple.herSharing.stop()
            clock.advance(1.hours)
            relay.down = true
            couple.herSharing.sync()
            assertEquals(SharingLine.OFF, couple.herSharing.status().line, "it was left, and nothing says otherwise")
            assertTrue("Notes waiting: 0" in couple.herSharing.reportLines())
            relay.down = false
            relay.files.clear()
            relay.before = { if (it == Call.PUT) relay.down = true }
            couple.herSharing.sync()
            assertEquals(SharingLine.ENDING, couple.herSharing.status().line)
            assertTrue(couple.herSharing.plan().soon)
            assertTrue("Notes waiting: 1" in couple.herSharing.reportLines())
        }

    @Test
    fun aRelayThatNeverKeepsANoteIsAskedForThirtyDays() =
        paired {
            val box = couple.keys().calendar.name
            val file = relay.files.getValue(box)
            couple.herSharing.stop()
            repeat(29) {
                clock.advance(1.days)
                relay.files[box] = file
                couple.herSharing.sync()
            }
            assertEquals(1, couple.hers.shareState.waitingNotes.size)
            clock.advance(1.days)
            relay.files[box] = file
            couple.herSharing.sync()
            assertEquals(ShareState(), couple.hers.shareState)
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
        couple.hisSharing.sync()
        assertFalse(couple.his.viewing)
        assertTrue(couple.hisSharing.endedThere)
        assertEquals(emptyList(), couple.his.currentCalendar())
        val left = SealedFile.open(couple.relay.files.getValue(keys.receipt.name), keys.receipt, JcaPhoneCrypto)
        assertEquals(Note.STOPPED, (left as? Opened.Over)?.note)
        couple.assertNotesAreOut(couple.hisPhone, ShareState(endedThere = true))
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
            second.sharing.sync()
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
    ) = stopDuring(phone, at, onceDone = false, { sync() }, then)

    /** Taps Stop on [phone] while its [work] waits at the first request [at], or has it [onceDone]. */
    private suspend fun TestScope.stopDuring(
        phone: SharingTestPhone,
        at: Call,
        onceDone: Boolean,
        work: suspend Sharing.() -> Unit,
        then: suspend (work: Job, stop: Job) -> Unit,
    ) {
        val held = CompletableDeferred<Unit>()
        val hold: suspend (Call) -> Unit = { if (it == at) held.await() }
        if (onceDone) relay.after = hold else relay.before = hold
        val working = launch { phone.sharing.work() }
        testScheduler.runCurrent()
        val stop = launch { phone.sharing.stop() }
        assertEquals(at, relay.calls.last(), "it waits")
        testScheduler.runCurrent()
        relay.before = {}
        relay.after = {}
        then(working, stop)
        held.complete(Unit)
        joinAll(working, stop)
    }

    private enum class Then { NOTHING, STOP_CANCELLED, APP_CLOSED }

    /** Her stop while she shares by the code of [other], and what became of each phone. */
    private suspend fun TestScope.assertStopEndsTheShare(
        couple: Couple,
        other: SharingTestPhone,
        at: Call,
        onceDone: Boolean,
        then: Then,
        work: suspend Sharing.(ShownCode) -> ShareResult,
    ) {
        val case = "stopped at $at${if (onceDone) ", once done" else ""}, then $then"
        val code = other.sharing.newCode()
        val before =
            couple.relay.files.values
                .toList()
        var result: ShareResult? = null
        stopDuring(couple.herPhone, at, onceDone, { result = work(code) }) { share, stop ->
            if (then != Then.NOTHING) stop.cancel()
            if (then == Then.APP_CLOSED) share.cancel()
        }
        if (then == Then.APP_CLOSED) couple.herPhone.open() else assertEquals(ShareResult.STOPPED, result, case)
        assertFalse(couple.herSharing.on, case)
        couple.herSharing.sync()
        couple.assertNotesAreOut(couple.herPhone)
        assertEquals(0, couple.herPhone.lock.opens, case)
        val left =
            couple.relay.files.values
                .filter { file -> before.none { it === file } }
        assertTrue(left.all { it.size < NOTE_BYTES }, "$case: only notes are left on the relay")
        assertEquals(ShowResult.NOTHING_YET, other.sharing.lookForCalendar(code), case)
        couple.hisSharing.sync()
        assertFalse(couple.his.viewing, case)
    }

    @Test
    fun herStopEndsAShareUnderWay() =
        runTest {
            for (earlier in listOf(true, false)) {
                for (at in listOf(Call.PUT, Call.PUT_PAIRING)) {
                    for (onceDone in listOf(false, true)) {
                        for (then in Then.entries) {
                            val couple = Couple(clock, relay)
                            if (earlier) couple.pair()
                            val other = SharingTestPhone(clock) { relay }
                            assertStopEndsTheShare(couple, other, at, onceDone, then) { share(it.text) }
                        }
                    }
                }
            }
        }

    @Test
    fun herStopEndsAShareThatGoesOnWithItsAnswer() =
        runTest {
            for (onceDone in listOf(false, true)) {
                for (then in Then.entries) {
                    val couple = Couple(clock, relay)
                    couple.pair()
                    val other = SharingTestPhone(clock) { relay }
                    val code = other.sharing.newCode()
                    relay.loseAnswerTo(Call.PUT_PAIRING)
                    assertEquals(ShareResult.WAITING, couple.herSharing.share(code.text))
                    assertStopEndsTheShare(couple, other, Call.PUT_PAIRING, onceDone, then) { share(code.text) }
                    assertEquals(ShowResult.NOTHING_YET, other.sharing.lookForCalendar(code))
                }
            }
        }

    /** The share was tapped first, and waits for a sync that is running. */
    @Test
    fun herStopEndsAShareThatWaits() =
        runTest {
            for (then in Then.entries) {
                val couple = Couple(clock, relay)
                couple.pair()
                couple.sheAdds()
                val other = SharingTestPhone(clock) { relay }
                assertStopEndsTheShare(couple, other, Call.PUT, onceDone = false, then) { code ->
                    coroutineScope {
                        launch { sync() }
                        async(start = CoroutineStart.LAZY) { share(code.text) }.await()
                    }
                }
            }
        }

    @Test
    fun aShareWhoseRequestFailedAsSheStoppedIsStopped() =
        runTest {
            for (at in listOf(Call.PUT, Call.PUT_PAIRING)) {
                val couple = Couple(clock, relay, background = StandardTestDispatcher(testScheduler))
                val code = couple.hisSharing.newCode()
                lateinit var stop: Job
                relay.before = {
                    if (it == at) {
                        relay.before = {}
                        stop = launch(start = CoroutineStart.UNDISPATCHED) { couple.herSharing.stop() }
                        throw RelayUnreachable(refused = false)
                    }
                }
                assertEquals(ShareResult.STOPPED, couple.herSharing.share(code.text), "$at")
                stop.join()
                couple.assertNotesAreOut(couple.herPhone)
            }
        }

    @Test
    fun aSecondTapOnStopLeavesNoSecondNote() =
        runTest {
            val code = couple.hisSharing.newCode()
            relay.before = { if (it == Call.PUT) awaitCancellation() }
            launch { couple.herSharing.share(code.text) }
            testScheduler.runCurrent()
            relay.before = {}
            repeat(2) { launch(start = CoroutineStart.UNDISPATCHED) { couple.herSharing.stop() } }
            assertEquals(1, couple.hers.shareState.waitingNotes.size)
        }

    @Test
    fun aStopThatCannotBeSavedEndsNoShare() =
        runTest {
            for (earlier in listOf(true, false)) {
                val couple = Couple(clock, relay)
                if (earlier) couple.pair()
                val other = SharingTestPhone(clock) { relay }
                val code = other.sharing.newCode()
                val held = CompletableDeferred<Unit>()
                relay.before = { if (it == Call.PUT) held.await() }
                val share = async { couple.herSharing.share(code.text) }
                testScheduler.runCurrent()
                couple.herPhone.room = 0
                couple.herSharing.stop()
                assertEquals(earlier, couple.herSharing.on)
                couple.herPhone.room = null
                relay.before = {}
                held.complete(Unit)
                assertEquals(ShareResult.SHARED, share.await())
                assertTrue(couple.herSharing.on)
                assertEquals(ShowResult.SHOWN, other.sharing.lookForCalendar(code))
            }
        }

    @Test
    fun aShareAfterAStopIsNotEndedByIt() =
        paired {
            val other = SharingTestPhone(clock) { relay }
            val code = other.sharing.newCode()
            couple.sheAdds()
            var shared: Deferred<ShareResult>? = null
            stopDuringASync(couple.herPhone, Call.PUT) { _, _ -> shared = async { couple.herSharing.share(code.text) } }
            assertEquals(ShareResult.SHARED, shared?.await())
            assertTrue(couple.herSharing.on)
            assertEquals(ShowResult.SHOWN, other.sharing.lookForCalendar(code))
            couple.hisSharing.sync()
            assertGoneFromHisPhone(endedThere = true)
        }

    @Test
    fun aPhoneWithRoomAgainForgetsThatItWasFull() =
        paired {
            relay.down = true
            couple.herSharing.stop()
            relay.down = false
            couple.herPhone.room = 0
            couple.herSharing.sync()
            assertTrue("Last failure: PhoneFull" in couple.herSharing.reportLines())
            couple.herPhone.room = null
            couple.herSharing.sync()
            assertEquals(SharingLine.OFF, couple.herSharing.status().line)
            assertTrue(couple.herSharing.reportLines().none { "failure" in it })
            couple.assertNotesAreOut(couple.herPhone)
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
            couple.assertNotesAreOut(couple.herPhone)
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

    private companion object {
        /** A sealed note is shorter than this, and a calendar of every kind of change longer. */
        const val NOTE_BYTES = 200
    }
}
