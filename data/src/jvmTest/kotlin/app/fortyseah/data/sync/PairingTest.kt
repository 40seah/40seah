package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.data.LocalStore
import app.fortyseah.data.PhoneCrypto
import app.fortyseah.data.replay
import app.fortyseah.testing.AppStopped
import app.fortyseah.testing.Couple
import app.fortyseah.testing.MemoryRelay.Call
import app.fortyseah.testing.fiveYears
import app.fortyseah.testing.inANewerFormat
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
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

class PairingTest {
    private val couple = Couple()
    private val relay = couple.relay

    @Test
    fun herCalendarAppearsOnHisPhone() =
        runTest {
            couple.heHasHisOwn()
            couple.pair()
            val now = couple.clock.now()
            assertEquals(couple.hers.workings(now), couple.his.workings(now))
            couple.assertBothMatch()
            assertTrue(couple.his.viewing && couple.hers.canEdit)
            assertEquals(1, couple.hisPhone.arrived)

            couple.sheAdds()
            couple.bothSync()
            couple.assertBothMatch()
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
                        couple.assertBothMatch(message = closed)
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
            val second = couple.anotherPhone().sharing.newCode()
            // The new one falls through, and leaves nothing of the old.
            relay.someoneAnswers(second)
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
                    val code = couple.anotherPhone().sharing.newCode()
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
            val code = couple.anotherPhone().sharing.newCode()
            // Someone else's answer to it is there first.
            assertTrue(relay.someoneAnswers(code))
            val files = relay.files.keys.toSet()
            assertEquals(ShareResult.SOMEONE_ANSWERED, couple.herSharing.share(code.text))
            assertEquals(files, relay.files.keys, "the file for it is deleted")
            assertEquals(his, couple.hers.shareState.pairing, "the earlier one is as it was")
            couple.herPhone.open()
            assertEquals(SharingLine.NOT_RECEIVED, couple.herSharing.status().line, "though the app closed at once")
            couple.herSharing.sawNotReceived()
            couple.sheAdds()
            couple.bothSync()
            couple.assertBothMatch()

            val alone = Couple()
            val other = alone.anotherPhone().sharing.newCode()
            alone.relay.someoneAnswers(other)
            assertEquals(ShareResult.SOMEONE_ANSWERED, alone.herSharing.share(other.text))
            assertFalse(alone.herSharing.on)
            assertEquals(0, alone.herPhone.lock.opens, "her key is forgotten")
            assertEquals(emptySet(), alone.relay.files.keys)
        }

    @Test
    fun aLostAnswerIsFoundOut() =
        runTest {
            val code = couple.shareUnheard()
            assertTrue(couple.herSharing.on)
            assertEquals(SharingLine.WAITING, couple.herSharing.status().line)
            assertTrue(couple.herSharing.plan().soon)
            couple.herSharing.sync()
            assertEquals(SharingLine.SENT, couple.herSharing.status().line)
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
            couple.herSharing.sync()
            couple.assertBothMatch()
        }

    @Test
    fun theSameCodeScannedAgainGoesOnWithIt() =
        runTest {
            val code = couple.shareUnheard()
            assertEquals(ShareResult.SHARED, couple.herSharing.share(code.text))
            assertEquals(1, relay.files.size)
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
            couple.herSharing.sync()
            couple.assertBothMatch()
        }

    @Test
    fun theSameCodeScannedOnceItIsSharedIsNoFailure() =
        runTest {
            val code = couple.shareUnheard()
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
            val own = couple.heHasHisOwn()
            for (call in listOf(Call.PAIRING, Call.GET)) {
                val code = couple.hisSharing.newCode()
                couple.herSharing.share(code.text)
                relay.after = { if (it == call) code.forget() }
                assertEquals(ShowResult.NOTHING_YET, couple.hisSharing.lookForCalendar(code), "$call")
                relay.after = {}
                assertFalse(couple.hisSharing.on, "$call")
                assertEquals(listOf(own), couple.hisEntries(), "$call")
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
            val own = couple.heHasHisOwn()
            val code = couple.hisSharing.newCode()
            couple.herPhone.room = 0
            assertEquals(ShareResult.PHONE_FAILED, couple.herSharing.share(code.text))
            assertFalse(couple.herSharing.on)
            couple.herPhone.room = null
            assertEquals(ShareResult.SHARED, couple.herSharing.share(code.text))
            for (room in 0..5) {
                couple.hisPhone.room = room
                assertEquals(ShowResult.PHONE_FAILED, couple.hisSharing.lookForCalendar(code), "room for $room")
                assertEquals(listOf(own), couple.hisEntries())
            }
            couple.hisPhone.room = null
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
        }

    @Test
    fun anArrivalThatGoesWrongIsNoReasonToUpdate() =
        runTest {
            val own = couple.heHasHisOwn()
            val code = couple.hisSharing.newCode()
            couple.herSharing.share(code.text)
            couple.hisPhone.onArrival = { error("Synthetic") }
            assertEquals(ShowResult.PHONE_FAILED, couple.hisSharing.lookForCalendar(code))
            assertEquals(listOf(own), couple.hisEntries())
            assertEquals(emptyList(), couple.his.shareState.waitingNotes)
            couple.hisPhone.onArrival = {}
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
        }

    @Test
    fun aFalseKeyShowsNothing() =
        runTest {
            val own = couple.heHasHisOwn()
            val keys = listOf(JcaPhoneCrypto.newKeyPair().publicKey, Random.nextBytes(65), ByteArray(0))
            for (key in keys) {
                val code = couple.hisSharing.newCode()
                relay.someoneAnswers(code, key)
                assertEquals(ShowResult.SOMEONE_ANSWERED, couple.hisSharing.lookForCalendar(code))
                assertTrue(code.keys.privateKey.all { it == 0.toByte() }, "the code is used up")
                relay.calls.clear()
                assertEquals(ShowResult.SOMEONE_ANSWERED, couple.hisSharing.lookForCalendar(code), "and stays so")
                assertEquals(emptyList(), relay.calls)
            }
            assertEquals(listOf(own), couple.hisEntries())
            assertFalse(couple.hisSharing.on)
        }

    @Test
    fun aCalendarHisAppCannotReadTellsHerPhone() =
        runTest {
            val own = couple.heHasHisOwn()
            val code = couple.hisSharing.newCode()
            couple.herSharing.share(code.text)
            val box = relay.files.keys.single()
            relay.files[box] = relay.files.getValue(box).inANewerFormat()
            assertEquals(ShowResult.UPDATE_THIS, couple.hisSharing.lookForCalendar(code))
            assertEquals(listOf(own), couple.hisEntries())
            assertFalse(couple.hisSharing.on)
            assertEquals(0, couple.hisPhone.arrived)
            couple.assertNotesAreOut(couple.hisPhone)
            couple.herSharing.sync()
            assertEquals(SharingLine.STOPPED_THERE, couple.herSharing.status().line)
        }

    @Test
    fun aRecordHisAppCannotReadTellsHerPhone() =
        runTest {
            val own = couple.heHasHisOwn()
            val code = couple.hisSharing.newCode()
            couple.herSharing.share(code.text)
            couple.sendByHand(
                number = 1,
                couple.hers.changeLog
                    .current()
                    .map { it.withUnknownType() },
            )
            assertEquals(ShowResult.UPDATE_THIS, couple.hisSharing.lookForCalendar(code))
            assertEquals(listOf(own), couple.hisEntries())
        }

    @Test
    fun sharingWithAnotherPhoneEndsTheFirst() =
        runTest {
            couple.pair()
            val second = couple.anotherPhone()
            val code = couple.shareUnsent(second)
            couple.hisSharing.sync()
            assertTrue(couple.his.viewing, "not before the relay took the new key")
            repeat(2) { couple.herSharing.sync() }
            couple.hisSharing.sync()
            assertFalse(couple.his.viewing)
            assertTrue(couple.hisSharing.endedThere)
            assertEquals(ShowResult.SHOWN, second.sharing.lookForCalendar(code))
            couple.herSharing.sync()
            couple.assertBothMatch(second)
        }

    @Test
    fun herAnswerIsNotLeftOnceHisCodeIsOver() =
        runTest {
            couple.shareTooLate()
            assertEquals(1, relay.calls.count { it == Call.PUT_PAIRING }, "nobody looks for it any more")
            assertEquals(SharingLine.NOT_RECEIVED to true, couple.herSharing.status().lineAndDot)
            assertFalse(couple.herSharing.on)
            assertEquals(0, couple.herPhone.lock.opens, "her key is forgotten")
            couple.herPhone.open()
            assertEquals(SharingLine.NOT_RECEIVED, couple.herSharing.status().line, "until she read it")
            couple.herSharing.sawNotReceived()
            assertEquals(SharingLine.OFF to false, couple.herSharing.status().lineAndDot)
            couple.assertNotesAreOut(couple.herPhone)
        }

    @Test
    fun herAnswerIsLeftWhileHisCodeMayStillShow() =
        runTest {
            val code = couple.shareUnsent()
            couple.clock.time = code.until - 1.minutes
            couple.herSharing.sync()
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
        }

    @Test
    fun aClockTurnedBackEndsTheTryEarlyAndSaysSo() =
        runTest {
            val code = couple.shareUnsent()
            couple.clock.advance((-1).minutes)
            couple.herSharing.sync()
            assertEquals(SharingLine.NOT_RECEIVED to true, couple.herSharing.status().lineAndDot)
            assertEquals(ShowResult.NOTHING_YET, couple.hisSharing.lookForCalendar(code))
        }

    @Test
    fun someoneElsesAnswerFoundOnceTheCodeIsOverEndsTheSharing() =
        runTest {
            val code = couple.shareUnsent()
            relay.someoneAnswers(code)
            couple.clock.time = code.until
            couple.herSharing.sync()
            assertEquals(SharingLine.NOT_RECEIVED to true, couple.herSharing.status().lineAndDot)
            couple.assertNotesAreOut(couple.herPhone, rest = ShareState(notReceived = true))
        }

    @Test
    fun anotherPhoneWhoseCodeIsOverLeavesTheFirstAsItWas() =
        runTest {
            couple.pair()
            val second = couple.anotherPhone()
            couple.shareTooLate(second)
            couple.sheAdds()
            couple.bothSync()
            assertTrue(couple.his.viewing)
            couple.herSharing.sawNotReceived()
            couple.assertBothMatch()

            couple.shareTooLate(second)
            val code = second.sharing.newCode()
            assertEquals(ShareResult.SHARED, couple.herSharing.share(code.text))
            assertEquals(SharingLine.SENT, couple.herSharing.status().line, "a new code says no more of the last")
        }

    @Test
    fun whatSheWasToldIsNotSaidAgainOnceEitherIsOver() =
        runTest {
            couple.pair()
            couple.shareTooLate(couple.anotherPhone())
            couple.herSharing.stop()
            assertEquals(SharingLine.OFF, couple.herSharing.status().line, "she stopped")

            couple.shareTooLate(couple.anotherPhone())
            val other = Couple(couple.clock, relay)
            val code = couple.herSharing.newCode()
            assertEquals(ShareResult.SHARED, other.herSharing.share(code.text))
            assertEquals(ShowResult.SHOWN, couple.herSharing.lookForCalendar(code))
            assertEquals(SharingLine.UPDATED, couple.herSharing.status().line, "this phone shows another's")
        }

    @Test
    fun anAnswerThatGotThroughCountsThoughTheCodeIsOver() =
        runTest {
            for (relayForgot in listOf(false, true)) {
                val couple = Couple()
                val code = couple.shareUnheard()
                assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
                if (relayForgot) couple.relay.forget(code.box)
                couple.clock.advance(3.days)
                couple.herSharing.sync()
                couple.assertBothMatch(message = "forgotten: $relayForgot")
            }
        }

    @Test
    fun aCalendarThatNobodyHeardCameIsTakenOffHisPhone() =
        runTest {
            val code = couple.shareUnheard()
            relay.loseRequest(Call.PUT)
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
            relay.forget(code.box)
            couple.clock.advance(2.days)
            couple.herSharing.sync()
            assertEquals(SharingLine.NOT_RECEIVED, couple.herSharing.status().line)
            couple.hisSharing.sync()
            assertFalse(couple.his.viewing, "at its next check")
        }

    @Test
    fun aNewCodeLeavesWhatAnotherCallKeepsAlone() =
        runTest {
            couple.pair()
            relay.down = true
            couple.herSharing.stop()
            val before = couple.hers.shareState
            assertNotNull(before.lastFailure)
            relay.down = false
            couple.herSharing.newCode()
            assertEquals(before, couple.hers.shareState)
        }

    @Test
    fun aKeyStoreThatFailsWhilePairingSharesNothing() =
        runTest {
            val own = couple.heHasHisOwn()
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
            assertEquals(listOf(own), couple.hisEntries())
            assertFalse(couple.hisSharing.on)
            couple.hisPhone.lock.busy = false
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
            couple.herSharing.sync()
            couple.assertBothMatch()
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
            val code = couple.anotherPhone().sharing.newCode()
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
            val code = couple.shareUnheard()
            assertEquals(ShowResult.SHOWN, couple.hisSharing.lookForCalendar(code))
            relay.forget(code.box)
            couple.herSharing.sync()
            couple.assertBothMatch()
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
            val text = fiveYears.changeLog.current().sumOf { it.contents.length }
            assertTrue(text > SealedFile.MAX_BYTES, "$text")
            couple.hers.replay(fiveYears.changeLog.all())
            couple.pair()
            couple.assertBothMatch()
        }

    private companion object {
        /** Her file, and her key. */
        const val CALLS_TO_ANSWER = 2
    }
}
