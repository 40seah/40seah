package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.data.LocalStore
import app.fortyseah.data.PhoneCrypto
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.testing.AppStopped
import app.fortyseah.testing.Couple
import app.fortyseah.testing.MemoryRelay.Call
import app.fortyseah.testing.SharingTestPhone
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.fiveYears
import app.fortyseah.testing.withUnknownType
import app.fortyseah.testing.workings
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class PairingTest {
    private val couple = Couple()
    private val relay = couple.relay

    /** An entry of his phone's own, which only her calendar may replace. */
    private fun heHasHisOwn() =
        couple.his.entries
            .add(EntryType.SIGHTING, couple.clock.now(), brooklyn, note = "his own")
            .id

    private fun hisEntries() =
        couple.his.entries
            .active()
            .map { it.id }

    /** Another phone that shows a code, on the same relay. */
    private fun anotherPhone() = SharingTestPhone(couple.clock) { relay }

    private fun assertBothMatch(couple: Couple) {
        couple.run { assertEquals(hers.currentCalendar(), his.currentCalendar()) }
        assertFalse(couple.herSharing.status().dot || couple.hisSharing.status().dot)
    }

    private fun assertBothMatch(his: SharingTestPhone = couple.hisPhone) {
        assertEquals(SharingLine.MATCHED, couple.herSharing.status().line)
        assertEquals(SharingLine.UPDATED, his.sharing.status().line)
        assertEquals(couple.hers.currentCalendar(), his.store.currentCalendar())
    }

    @Test
    fun herCalendarAppearsOnHisPhone() =
        runTest {
            heHasHisOwn()
            couple.pair()
            val now = couple.clock.now()
            assertEquals(couple.hers.workings(now), couple.his.workings(now))
            assertBothMatch()
            assertFalse(couple.herSharing.status().dot || couple.hisSharing.status().dot)
            assertTrue(couple.his.viewing && couple.hers.canEdit)
            assertEquals(1, couple.hisPhone.arrived)

            couple.sheAdds()
            couple.herSharing.sync()
            assertTrue(couple.hisSharing.sync(), "his calendar changed")
            assertFalse(couple.hisSharing.sync(), "nothing new")
            couple.herSharing.sync()
            assertBothMatch()
            assertEquals(1, couple.hisPhone.arrived, "only the first is an arrival")
        }

    @Test
    fun theAppClosedBetweenAnyTwoStepsNeverHidesTheSharing() =
        runTest {
            val whole = Couple().apply { pair() }
            var viewing = 0
            for (call in 1..whole.relay.calls.size) {
                for (onceDone in listOf(false, true)) {
                    val closed = "closed at request $call, once done: $onceDone"
                    val couple = Couple()
                    couple.relay.stopBefore(call, onceDone)
                    var code: ShownCode? = null
                    assertFailsWith<AppStopped>(closed) {
                        code = couple.hisSharing.newCode()
                        couple.herSharing.share(code.text)
                        couple.hisSharing.lookForCalendar(code)
                        couple.herSharing.sync()
                    }
                    couple.herPhone.open()
                    // His phone looks on when it was hers that closed.
                    if (!couple.hisSharing.on) code?.let { couple.hisSharing.lookForCalendar(it) }
                    if (couple.his.viewing) assertTrue(couple.herSharing.on, closed)
                    couple.hisPhone.open()
                    repeat(2) {
                        couple.herSharing.sync()
                        couple.hisSharing.sync()
                    }
                    if (couple.his.viewing) {
                        viewing++
                        assertBothMatch(couple)
                    } else {
                        // His code was gone with his app: hers waits for him, or never began.
                        val line = couple.herSharing.status().line
                        assertTrue(line == SharingLine.SENT || line == SharingLine.OFF, "$closed: $line")
                    }
                }
            }
            assertTrue(viewing >= whole.relay.calls.size, "$viewing")
        }

    @Test
    fun aKeyLeftFromEarlierIsForgottenBeforePairing() =
        runTest {
            for (phone in listOf(couple.herPhone, couple.hisPhone)) phone.lock.lock(Random.nextBytes(PhoneCrypto.KEY))
            couple.pair()
            assertEquals(1 to 1, couple.herPhone.lock.opens to couple.hisPhone.lock.opens)
        }

    @Test
    fun aPhoneThatStoppedIsNotSharedWithAgain() =
        runTest {
            couple.pair()
            couple.hisSharing.stop()
            couple.herSharing.sync()
            val second = anotherPhone().sharing.newCode()
            // The new one falls through, and leaves nothing of the old.
            relay.putPairing(pairingBox(JcaPhoneCrypto, second.keys.publicKey), Random.nextBytes(65))
            assertEquals(ShareResult.SOMEONE_ANSWERED, couple.herSharing.share(second.text))
            assertFalse(couple.herSharing.on)
            assertEquals(emptyList(), couple.hers.shareState.waitingNotes)
        }

    @Test
    fun theAppClosedWhileSheChangesPhonesLeavesNoPhoneBehind() =
        runTest {
            for (call in 1..CALLS_TO_ANSWER) {
                for (onceDone in listOf(false, true)) {
                    val closed = "closed at request $call, once done: $onceDone"
                    val couple = Couple()
                    couple.pair()
                    val code = SharingTestPhone(couple.clock) { couple.relay }.sharing.newCode()
                    couple.relay.stopBefore(call, onceDone)
                    assertFailsWith<AppStopped>(closed) { couple.herSharing.share(code.text) }
                    couple.herPhone.open()
                    repeat(2) { couple.herSharing.sync() }
                    couple.hisSharing.sync()
                    // The first phone still has the calendar only if hers still shares with it.
                    assertEquals(couple.sending.link.calendarBox == couple.his.shownBox(), couple.his.viewing, closed)
                }
            }
        }

    private fun LocalStore.shownBox() = (shareState.pairing as? Showing)?.link?.calendarBox

    @Test
    fun aCodeThatIsNoneSendsNothing() =
        runTest {
            // The last is a code's form, around a point that is not on the curve.
            val offCurve = ShareCode(byteArrayOf(4) + ByteArray(64) { 1 }, "").encode()
            for (text in listOf("", "https://example.org", "שלום", offCurve)) {
                assertEquals(ShareResult.NOT_A_CODE, couple.herSharing.share(text), text)
            }
            assertNothingWasSent()
        }

    @Test
    fun aNewerCodeSendsNothing() =
        runTest {
            val code = base64Url.decode(ShareCode(JcaPhoneCrypto.newKeyPair().publicKey, "").encode())
            code[0] = 2
            assertEquals(ShareResult.UPDATE_BOTH, couple.herSharing.share(base64Url.encode(code)))
            assertNothingWasSent()
        }

    @Test
    fun aCodeForAnotherServerSendsNothing() =
        runTest {
            assertTrue(couple.herSharing.useServer("https://one.example"))
            relay.calls.clear()
            for (server in listOf("", "https://two.example")) {
                val code = ShareCode(JcaPhoneCrypto.newKeyPair().publicKey, server).encode()
                assertEquals(ShareResult.OTHER_SERVER, couple.herSharing.share(code), server)
            }
            assertNothingWasSent()
        }

    private fun assertNothingWasSent() {
        assertEquals(emptyList(), relay.calls)
        assertFalse(couple.herSharing.on)
    }

    @Test
    fun aSecondAnswerIsRefused() =
        runTest {
            couple.pair()
            val his = couple.hers.shareState.pairing
            val code = anotherPhone().sharing.newCode()
            // Someone else's answer to it is there first.
            assertTrue(relay.putPairing(pairingBox(JcaPhoneCrypto, code.keys.publicKey), Random.nextBytes(65)))
            val files = relay.files.keys.toSet()
            assertEquals(ShareResult.SOMEONE_ANSWERED, couple.herSharing.share(code.text))
            assertEquals(files, relay.files.keys, "the file for it is deleted")
            assertEquals(his, couple.hers.shareState.pairing, "the earlier one is as it was")
            couple.sheAdds()
            couple.herSharing.sync()
            couple.hisSharing.sync()
            couple.herSharing.sync()
            assertBothMatch()

            val alone = Couple()
            val other = SharingTestPhone(alone.clock) { alone.relay }.sharing.newCode()
            alone.relay.putPairing(pairingBox(JcaPhoneCrypto, other.keys.publicKey), Random.nextBytes(65))
            assertEquals(ShareResult.SOMEONE_ANSWERED, alone.herSharing.share(other.text))
            assertFalse(alone.herSharing.on)
            assertEquals(0, alone.herPhone.lock.opens, "her key is forgotten")
            assertEquals(emptySet(), alone.relay.files.keys)
        }

    @Test
    fun aLostAnswerIsFoundOut() =
        runTest {
            val code = couple.hisSharing.newCode()
            relay.loseAnswerTo(Call.PUT_PAIRING)
            assertEquals(ShareResult.WAITING, couple.herSharing.share(code.text))
            assertTrue(couple.herSharing.on)
            assertEquals(SharingLine.WAITING, couple.herSharing.status().line)
            assertTrue(couple.herSharing.plan().soon)
            couple.herSharing.sync()
            assertEquals(SharingLine.SENT, couple.herSharing.status().line)
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
            couple.herSharing.sync()
            assertBothMatch()
        }

    @Test
    fun theSameCodeScannedAgainGoesOnWithIt() =
        runTest {
            val code = couple.hisSharing.newCode()
            relay.loseAnswerTo(Call.PUT_PAIRING)
            assertEquals(ShareResult.WAITING, couple.herSharing.share(code.text))
            assertEquals(ShareResult.SHARED, couple.herSharing.share(code.text))
            assertEquals(1, relay.files.size)
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
            couple.herSharing.sync()
            assertBothMatch()
        }

    @Test
    fun theSameCodeScannedOnceItIsSharedIsNoFailure() =
        runTest {
            val code = couple.hisSharing.newCode()
            relay.loseAnswerTo(Call.PUT_PAIRING)
            assertEquals(ShareResult.WAITING, couple.herSharing.share(code.text))
            couple.herSharing.sync()
            relay.down = true
            couple.herSharing.sync()
            relay.down = false
            relay.calls.clear()
            assertEquals(ShareResult.SHARED, couple.herSharing.share(code.text))
            assertEquals(emptyList(), relay.calls)
            assertEquals(Failure.NO_ANSWER, couple.herSharing.status().why, "nothing was tried that went well since")
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))

            couple.hisSharing.stop()
            couple.herSharing.sync()
            assertEquals(ShareResult.SOMEONE_ANSWERED, couple.herSharing.share(code.text))
            assertEquals(SharingLine.STOPPED_THERE, couple.herSharing.status().line)
        }

    @Test
    fun leavingThePageEndsALookUnderWay() =
        runTest {
            val own = heHasHisOwn()
            for (call in listOf(Call.PAIRING, Call.GET)) {
                val code = couple.hisSharing.newCode()
                couple.herSharing.share(code.text)
                relay.after = { if (it == call) code.forget() }
                assertEquals(ShowResult.NOTHING_YET, couple.hisSharing.lookForCalendar(code), "$call")
                relay.after = {}
                assertFalse(couple.hisSharing.on, "$call")
                assertEquals(listOf(own), hisEntries(), "$call")
                assertEquals(0, couple.hisPhone.arrived, "$call")
                assertTrue(couple.hisSharing.reportLines().none { "failure" in it }, "$call: its key was not used")
            }
            // Whatever the look would have said, he left first.
            val code = couple.hisSharing.newCode()
            couple.herSharing.share(code.text)
            relay.before = {
                if (it == Call.GET) {
                    code.forget()
                    relay.files.clear()
                }
            }
            assertEquals(ShowResult.NOTHING_YET, couple.hisSharing.lookForCalendar(code))
        }

    @Test
    fun leavingThePageWhileItsKeyIsUsedIsNoFailure() =
        runTest {
            for (busy in listOf(false, true)) {
                var leave = {}
                val crypto =
                    object : PhoneCrypto by JcaPhoneCrypto {
                        override fun agree(
                            privateKey: ByteArray,
                            theirPublicKey: ByteArray,
                        ): ByteArray? = leave().let { JcaPhoneCrypto.agree(privateKey, theirPublicKey) }
                    }
                val couple = Couple(crypto = crypto)
                val code = couple.hisSharing.newCode()
                couple.herSharing.share(code.text)
                leave = code::forget
                couple.hisPhone.lock.busy = busy
                assertEquals(ShowResult.NOTHING_YET, couple.hisSharing.lookForCalendar(code), "busy: $busy")
                assertFalse(couple.hisSharing.on)
                if (!busy) assertTrue(couple.hisSharing.reportLines().none { "failure" in it })
            }
        }

    @Test
    fun aLookCancelledAfterTheCalendarCameIsToldNext() =
        runTest {
            val code = couple.hisSharing.newCode()
            couple.herSharing.share(code.text)
            val look = launch { couple.hisSharing.lookForCalendar(code) }
            relay.before = { if (it == Call.PUT) look.cancel() }
            look.join()
            relay.before = {}
            assertTrue(couple.his.viewing)
            assertTrue(code.keys.privateKey.all { it == 0.toByte() }, "the code is used up")
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
        }

    @Test
    fun aFullPhonePairsWithNone() =
        runTest {
            val own = heHasHisOwn()
            val code = couple.hisSharing.newCode()
            for (room in 0..1) {
                couple.herPhone.room = room
                assertEquals(ShareResult.PHONE_FAILED, couple.herSharing.share(code.text), "room for $room")
                assertFalse(couple.herSharing.on)
            }
            couple.herPhone.room = null
            assertEquals(ShareResult.SHARED, couple.herSharing.share(code.text))
            for (room in 0..5) {
                couple.hisPhone.room = room
                assertEquals(ShowResult.PHONE_FAILED, couple.hisSharing.lookForCalendar(code), "room for $room")
                assertEquals(listOf(own), hisEntries())
            }
            couple.hisPhone.room = null
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
        }

    @Test
    fun anArrivalThatGoesWrongIsNoReasonToUpdate() =
        runTest {
            val own = heHasHisOwn()
            val code = couple.hisSharing.newCode()
            couple.herSharing.share(code.text)
            couple.hisPhone.onArrival = { error("Synthetic") }
            assertEquals(ShowResult.PHONE_FAILED, couple.hisSharing.lookForCalendar(code))
            assertEquals(listOf(own), hisEntries())
            assertEquals(emptyList(), couple.his.shareState.waitingNotes)
            couple.hisPhone.onArrival = {}
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
        }

    @Test
    fun aFalseKeyShowsNothing() =
        runTest {
            val own = heHasHisOwn()
            val keys = listOf(JcaPhoneCrypto.newKeyPair().publicKey, Random.nextBytes(65), ByteArray(0))
            for (key in keys) {
                val code = couple.hisSharing.newCode()
                relay.putPairing(pairingBox(JcaPhoneCrypto, code.keys.publicKey), key)
                assertEquals(ShowResult.SOMEONE_ANSWERED, couple.hisSharing.lookForCalendar(code))
                assertTrue(code.keys.privateKey.all { it == 0.toByte() }, "the code is used up")
                relay.calls.clear()
                assertEquals(ShowResult.SOMEONE_ANSWERED, couple.hisSharing.lookForCalendar(code), "and stays so")
                assertEquals(emptyList(), relay.calls)
            }
            assertEquals(listOf(own), hisEntries())
            assertFalse(couple.hisSharing.on)
        }

    @Test
    fun aCalendarHisAppCannotReadTellsHerPhone() =
        runTest {
            val own = heHasHisOwn()
            val code = couple.hisSharing.newCode()
            couple.herSharing.share(code.text)
            // What a newer app would send: a format this one does not know.
            val box = relay.files.keys.single()
            relay.files[box] = byteArrayOf(2) + relay.files.getValue(box).drop(1)
            assertEquals(ShowResult.UPDATE_THIS, couple.hisSharing.lookForCalendar(code))
            assertEquals(listOf(own), hisEntries())
            assertFalse(couple.hisSharing.on)
            assertEquals(0, couple.hisPhone.arrived)
            assertEquals(emptyList(), couple.his.shareState.waitingNotes, "his note is on the relay")
            couple.herSharing.sync()
            assertEquals(SharingLine.STOPPED_THERE, couple.herSharing.status().line)
        }

    @Test
    fun aRecordHisAppCannotReadTellsHerPhone() =
        runTest {
            val own = heHasHisOwn()
            val code = couple.hisSharing.newCode()
            couple.herSharing.share(code.text)
            couple.sendByHand(number = 1, couple.hers.currentCalendar().map { it.withUnknownType() })
            assertEquals(ShowResult.UPDATE_THIS, couple.hisSharing.lookForCalendar(code))
            assertEquals(listOf(own), hisEntries())
        }

    @Test
    fun sharingWithAnotherPhoneEndsTheFirst() =
        runTest {
            couple.pair()
            val second = anotherPhone()
            val code = second.sharing.newCode()
            relay.before = { if (it == Call.PUT_PAIRING) relay.down = true }
            assertEquals(ShareResult.WAITING, couple.herSharing.share(code.text))
            relay.down = false
            couple.hisSharing.sync()
            assertTrue(couple.his.viewing, "not before the relay took the new key")
            relay.before = {}
            couple.herSharing.sync()
            couple.herSharing.sync()
            couple.hisSharing.sync()
            assertFalse(couple.his.viewing)
            assertTrue(couple.hisSharing.endedThere)
            assertEquals(ShowResult.SHOWN, second.sharing.lookForCalendar(code))
            couple.herSharing.sync()
            assertBothMatch(second)
        }

    @Test
    fun aKeyStoreThatFailsWhilePairingSharesNothing() =
        runTest {
            val own = heHasHisOwn()
            val code = couple.hisSharing.newCode()
            relay.calls.clear()
            couple.herPhone.lock.busy = true
            assertEquals(ShareResult.PHONE_FAILED, couple.herSharing.share(code.text))
            assertNothingWasSent()
            assertNotNull(couple.hers.shareState.lastFailure)
            couple.herPhone.lock.busy = false
            assertEquals(ShareResult.SHARED, couple.herSharing.share(code.text))
            assertNull(couple.hers.shareState.lastFailure)

            couple.hisPhone.lock.busy = true
            assertEquals(ShowResult.PHONE_FAILED, couple.hisSharing.lookForCalendar(code))
            assertEquals(listOf(own), hisEntries())
            assertFalse(couple.hisSharing.on)
            couple.hisPhone.lock.busy = false
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
            couple.herSharing.sync()
            assertBothMatch()
        }

    @Test
    fun noConnectionBeforeHerKeySharesNothing() =
        runTest {
            val code = couple.hisSharing.newCode()
            relay.down = true
            assertEquals(ShareResult.NO_CONNECTION, couple.herSharing.share(code.text))
            assertEquals("no connection", couple.hers.shareState.lastFailure)
            relay.down = false
            relay.refuses = true
            assertEquals(ShareResult.SERVER_BUSY, couple.herSharing.share(code.text))
            assertEquals("status 503", couple.hers.shareState.lastFailure)
            assertFalse(couple.herSharing.on)
            assertTrue(assertFailsWith<RelayUnreachable> { couple.hisSharing.newCode() }.refused)
        }

    @Test
    fun noConnectionLeavesAnEarlierSharingAsItWas() =
        runTest {
            couple.pair()
            val before = couple.hers.shareState.pairing
            val code = anotherPhone().sharing.newCode()
            relay.down = true
            assertEquals(ShareResult.NO_CONNECTION, couple.herSharing.share(code.text))
            assertEquals(before, couple.hers.shareState.pairing)
            assertEquals(SharingLine.MATCHED, couple.herSharing.status().line)
        }

    @Test
    fun aCalendarThatIsTooBigIsNotShared() =
        runTest {
            val code = couple.hisSharing.newCode()
            relay.calls.clear()
            couple.sheAddsTooMuch()
            assertEquals(ShareResult.TOO_BIG, couple.herSharing.share(code.text))
            assertNothingWasSent()
        }

    @Test
    fun aForgottenPairingBoxStillPairs() =
        runTest {
            val code = couple.hisSharing.newCode()
            val box = pairingBox(JcaPhoneCrypto, code.keys.publicKey)
            relay.loseAnswerTo(Call.PUT_PAIRING)
            assertEquals(ShareResult.WAITING, couple.herSharing.share(code.text))
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
            relay.forget(box)
            couple.herSharing.sync()
            assertBothMatch()
        }

    @Test
    fun aCodeIsHiddenAfterFiveMinutesAndKeepsNothingOnThePhone() =
        runTest {
            val code = couple.hisSharing.newCode()
            assertEquals(couple.clock.now() + 5.minutes, code.until)
            assertEquals(ShareState(), couple.his.shareState)
            assertEquals(ShowResult.NOTHING_YET, couple.hisSharing.lookForCalendar(code))
        }

    @Test
    fun aFullCalendarFits() =
        runTest {
            val fiveYears = fiveYears()
            val text = fiveYears.currentCalendar().sumOf { it.contents.length }
            assertTrue(text > SealedFile.MAX_BYTES, "$text")
            couple.hers.changeLog.apply(fiveYears.changeLog.all())
            couple.pair()
            assertBothMatch()
        }

    private companion object {
        /** Her file, and her key. */
        const val CALLS_TO_ANSWER = 2
    }
}
