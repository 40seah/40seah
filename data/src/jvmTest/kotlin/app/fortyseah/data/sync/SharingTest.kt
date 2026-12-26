package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.SettingsRepository.Companion.BEDIKOS_KEY
import app.fortyseah.data.recordJson
import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.testing.AppStopped
import app.fortyseah.testing.Couple
import app.fortyseah.testing.DELETED_ENTRY
import app.fortyseah.testing.MemoryRelay.Call
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.inANewerFormat
import app.fortyseah.testing.withUnknownField
import app.fortyseah.testing.withUnknownType
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class SharingTest {
    private val couple = Couple()
    private val relay = couple.relay
    private val clock = couple.clock
    private val hers get() = couple.herSharing.status()
    private val his get() = couple.hisSharing.status()

    /** The requests made by [work]. */
    private suspend fun asked(work: suspend () -> Unit): List<Call> {
        relay.calls.clear()
        work()
        return relay.calls.toList()
    }

    private suspend fun bothTry() = couple.herSharing.sync().also { couple.hisSharing.sync() }

    @Test
    fun nothingButTheCalendarIsSent() =
        couple.paired {
            val text = assertIs<Opened.Content>(couple.opened(couple.keys().calendar)).text
            val file = recordJson.decodeFromString<CalendarFile>(text)
            val (_, records) = RecordsFile.read(file.records)
            assertEquals(couple.hers.currentCalendar(), records)
            for (never in listOf(DELETED_ENTRY, "first wording", "synthetic-place", "Melbourne", "start-none")) {
                assertFalse(never in text, never)
            }
            assertTrue("second wording" in text)
            // His receipt says no more than its few numbers.
            val receipt = assertIs<Opened.Content>(couple.opened(couple.keys().receipt)).text
            assertEquals(couple.sending.receipt, recordJson.decodeFromString<Receipt>(receipt))
        }

    @Test
    fun noBedikosIsSaid() =
        runTest {
            couple.hers.settings.remove(BEDIKOS_KEY)
            couple.hers.settings.startsWithNone(true)
            couple.pair()
            assertEquals(BedikahPlan.NONE, couple.his.settings.bedikahPlan())
        }

    @Test
    fun anOlderFileNeverReplacesANewerOne() =
        couple.paired {
            val first = relay.files.toMap()
            repeat(2) {
                couple.sheAdds()
                couple.bothSync()
            }
            val shown = couple.his.currentCalendar()
            relay.files.putAll(first)
            couple.hisSharing.sync()
            assertEquals(shown, couple.his.currentCalendar())
            assertEquals(SharingLine.CHECK_FAILED to true, his.line to his.dot)
            assertEquals(3, couple.showing.number)
        }

    /** Each day the relay gives [stale] after she stopped, and never her note. */
    private suspend fun assertFoundOut(
        how: String,
        losesHisKey: Boolean = false,
        stale: Box.(last: ByteArray, first: ByteArray) -> ByteArray,
    ) {
        val couple = Couple()
        couple.pair()
        val calendar = couple.keys().calendar
        val first = couple.relay.files.getValue(calendar.name)
        couple.sheAdds()
        couple.herSharing.sync()
        couple.hisSharing.sync()
        val last = couple.relay.files.getValue(calendar.name)
        couple.herSharing.stop()
        couple.hisPhone.lock.lost = losesHisKey

        suspend fun dayLater() {
            couple.clock.advance(1.days)
            couple.relay.files[calendar.name] = calendar.stale(last, first)
            couple.hisSharing.sync()
        }
        repeat(31) { dayLater() }
        assertNull(couple.showing.noFile, "$how: an honest relay may still have it")
        dayLater()
        assertNotNull(couple.showing.noFile, how)
        if (!losesHisKey) assertEquals(SharingLine.MAY_BE_OLD, couple.hisSharing.status().line, how)
        repeat(29) { dayLater() }
        assertTrue(couple.his.viewing, how)
        dayLater()
        assertFalse(couple.his.viewing, how)
        assertTrue(couple.hisSharing.endedThere, how)
    }

    @Test
    fun aRelayThatHidesThatSheStoppedIsFoundOut() =
        runTest {
            assertFoundOut("the last file") { last, _ -> last }
            assertFoundOut("its copy under another tag") { last, _ ->
                val text = assertIs<Opened.Content>(SealedFile.open(last, this, JcaPhoneCrypto)).text
                SealedFile.seal(text, this, JcaPhoneCrypto)
            }
            assertFoundOut("an older file") { _, first -> first }
            assertFoundOut("the last file, without his key", losesHisKey = true) { last, _ -> last }
        }

    @Test
    fun rubbishNowAndThenDoesNotHideThatSheStopped() =
        runTest {
            val rubbish =
                mapOf<String, ByteArray.() -> ByteArray>(
                    "newer" to { inANewerFormat() },
                    "torn" to { copyOf(9) },
                )
            for ((kind, spoiled) in rubbish) {
                val couple = Couple()
                couple.pair()
                val box = couple.keys().calendar.name
                val last = couple.relay.files.getValue(box)

                suspend fun dayLater(file: ByteArray) {
                    couple.clock.advance(1.days)
                    couple.relay.files[box] = file
                    couple.hisSharing.sync()
                }
                repeat(100) { dayLater(last.spoiled()) }
                assertTrue(couple.his.viewing, "$kind: this may be a newer app of hers")
                // Every second day the last file, too old by now to be all that an honest relay has.
                repeat(29) {
                    dayLater(last)
                    dayLater(last.spoiled())
                }
                assertTrue(couple.his.viewing, kind)
                repeat(2) { dayLater(last) }
                assertFalse(couple.his.viewing, kind)
                assertTrue(couple.hisSharing.endedThere, kind)
            }
        }

    @Test
    fun aClockOfHersThatIsBehindEndsNothing() =
        runTest {
            val couple = Couple(hisClock = TestClock(clock.now() + 40.days))
            couple.pair()
            repeat(80) { day ->
                couple.clock.advance(1.days)
                couple.hisClock.advance(1.days)
                val number = couple.sending.number
                couple.herSharing.sync()
                couple.hisSharing.sync()
                assertTrue(couple.his.viewing, "day $day")
                val isNew = couple.sending.number > number
                if (isNew) assertNull(couple.showing.noFile, "a new file starts the days again")
            }
        }

    @Test
    fun anOldReceiptIsNoSignOfLife() =
        couple.paired {
            val box = couple.keys().receipt.name
            val old = mutableListOf(relay.files.getValue(box))
            repeat(2) {
                couple.sheAdds()
                couple.bothSync()
                old += relay.files.getValue(box)
            }
            couple.sheAdds()
            couple.herSharing.sync()
            repeat(4) {
                clock.advance(6.hours)
                relay.files[box] = old[it % 2]
                couple.herSharing.sync()
                assertEquals(3, couple.sending.receipt?.number)
            }
            assertEquals(SharingLine.SENT to true, hers.line to hers.dot)
        }

    @Test
    fun aFileThatCannotBeReadChangesNothing() =
        couple.paired {
            val box = couple.keys().calendar
            val good = relay.files.getValue(box.name)
            val records = couple.hers.currentCalendar()
            val bad =
                mapOf<String, () -> Unit>(
                    "cut" to { relay.files[box.name] = good.copyOf(good.size - 1) },
                    "empty" to { relay.files[box.name] = ByteArray(0) },
                    "changed" to { relay.files[box.name] = good.copyOf().also { it[it.size / 2]++ } },
                    "a newer format" to { relay.files[box.name] = good.inANewerFormat() },
                    "no calendar" to { couple.putByHand(box, "{}") },
                    "records of a newer format" to { couple.sendByHand(number = 2, records, format = 2) },
                    "an unknown type" to { couple.sendByHand(number = 2, records.map { it.withUnknownType() }) },
                    "a time no phone gives" to {
                        val text =
                            recordJson.encodeToString(
                                CalendarFile(2, Long.MIN_VALUE, 1, RecordsFile.write(records, 1)),
                            )
                        couple.putByHand(box, text)
                    },
                    "another table" to { couple.sendByHand(number = 2, records.map { it.copy(table = "other") }) },
                )
            for ((name, put) in bad) {
                put()
                couple.hisSharing.sync()
                assertEquals(records, couple.his.currentCalendar(), name)
                assertEquals(SharingLine.UPDATE_THIS to true, his.line to his.dot, name)
                assertEquals(Call.GET, asked { couple.hisSharing.sync() }.first(), "$name is asked for again")
                assertEquals(SharingLine.UPDATE_THIS, his.line, name)
            }
            couple.sheAdds()
            couple.bothSync()
            couple.assertBothMatch()
        }

    @Test
    fun whatSheDeletesIsGoneAtTheNextSync() =
        couple.paired {
            val deleted =
                couple.hers.entries
                    .active()
                    .last()
                    .id
            couple.hers.entries.delete(deleted)
            couple.bothSync()
            couple.assertBothMatch()
            assertFalse(
                deleted in
                    couple.his.entries
                        .allRecords()
                        .map { it.id },
            )
        }

    @Test
    fun withNoChangeSheSendsOnceAWeek() =
        couple.paired {
            repeat(6) {
                clock.advance(1.days)
                assertEquals(listOf(Call.HAS), asked { couple.herSharing.sync(look = false) }, "day ${it + 1}")
                assertFalse(couple.herSharing.plan().soon)
            }
            clock.advance(1.days)
            assertTrue(couple.herSharing.plan().soon)
            assertEquals(listOf(Call.GET, Call.PUT), asked { couple.herSharing.sync(look = false) })
            assertEquals(2, couple.sending.number)
            assertEquals(listOf(Call.HAS), asked { couple.herSharing.sync(look = false) })
        }

    @Test
    fun aForgottenFileIsPutBack() =
        couple.paired {
            val before = couple.his.currentCalendar()
            relay.forget(couple.sending.link.calendarBox)
            couple.herSharing.sync(look = false)
            couple.hisSharing.sync()
            assertEquals(SharingLine.NO_CHANGES, his.line)
            couple.herSharing.sync()
            couple.assertBothMatch()
            assertEquals(before, couple.his.currentCalendar())
        }

    @Test
    fun aForgottenReceiptIsPutBack() =
        couple.paired {
            val box = couple.showing.link.receiptBox
            val receipt = relay.files.getValue(box)
            relay.forget(box)
            clock.advance(23.hours)
            assertEquals(listOf(Call.GET), asked { couple.hisSharing.sync() }, "within the day")
            clock.advance(1.hours)
            assertEquals(listOf(Call.GET, Call.HAS, Call.PUT), asked { couple.hisSharing.sync() })
            assertContentEquals(receipt, relay.files[box])
            clock.advance(1.days)
            assertEquals(listOf(Call.GET, Call.HAS), asked { couple.hisSharing.sync() }, "it is there")
            clock.advance((-10).days)
            assertEquals(listOf(Call.GET, Call.HAS), asked { couple.hisSharing.sync() }, "the clock was set back")
            assertEquals(listOf(Call.GET), asked { couple.hisSharing.sync() })
            couple.bothSync()
            couple.assertBothMatch()
        }

    @Test
    fun theDotWaitsADayWithoutAFile() =
        couple.paired {
            val box = couple.showing.link.calendarBox
            val file = relay.files.getValue(box)

            suspend fun check() = couple.hisSharing.sync().let { his.line to his.dot }

            relay.forget(box)
            assertEquals(SharingLine.MAY_BE_OLD to false, check())
            clock.advance(23.hours)
            assertEquals(SharingLine.MAY_BE_OLD to false, check())
            relay.files[box] = file
            assertEquals(SharingLine.NO_CHANGES to false, check())
            relay.forget(box)
            clock.advance(23.hours)
            assertEquals(SharingLine.MAY_BE_OLD to false, check(), "it starts from none again")
            clock.advance(1.days)
            assertEquals(SharingLine.MAY_BE_OLD to true, check())
        }

    @Test
    fun onlyAnsweredChecksCountDays() =
        couple.paired {
            relay.forget(couple.showing.link.calendarBox)
            couple.hisSharing.sync()
            relay.down = true
            repeat(40) {
                clock.advance(1.days)
                couple.hisSharing.sync()
            }
            assertEquals(0, couple.showing.noFile?.days)
            relay.down = false
            couple.hisSharing.sync()
            assertEquals(1, couple.showing.noFile?.days, "40 days without an answer, and then one")
            // They were the clock's own, and it is set right.
            clock.advance((-40).days)
            repeat(3) {
                couple.hisSharing.sync()
                clock.advance(1.hours)
            }
            assertEquals(1, couple.showing.noFile?.days)
            clock.advance(1.days)
            couple.hisSharing.sync()
            assertEquals(2, couple.showing.noFile?.days, "it counts on from there")
            assertTrue(couple.his.viewing)
        }

    @Test
    fun aCalendarOverTheLimitSaysSo() =
        couple.paired {
            val before = couple.sending
            couple.sheAddsTooMuch()
            assertFalse(Call.PUT in asked { couple.herSharing.sync() })
            assertEquals(SharingLine.TOO_BIG to true, hers.line to hers.dot)
            assertFalse(couple.herSharing.plan().soon)
            clock.advance(8.days)
            assertFalse(couple.herSharing.plan().soon)
            assertEquals(emptyList(), asked { couple.herSharing.sync(look = false) })
            assertEquals(before.number, couple.sending.number)
            val big =
                couple.hers.entries
                    .active()
                    .maxBy { it.note.orEmpty().length }
            couple.hers.entries.delete(big.id)
            couple.bothSync()
            couple.assertBothMatch()
        }

    @Test
    fun aFailedCheckIsSaidOnHerPhone() =
        couple.paired {
            relay.down = true
            couple.herSharing.sync()
            assertEquals(SharingLine.NOT_CHECKED to false, hers.line to hers.dot)
            relay.down = false
            couple.herSharing.sync()
            assertEquals(SharingLine.MATCHED, hers.line)

            couple.sheAdds()
            couple.herSharing.sync()
            clock.advance(1.days)
            assertEquals(SharingLine.SENT to true, hers.line to hers.dot)
            relay.down = true
            couple.herSharing.sync()
            assertEquals(SharingLine.NOT_CHECKED to true, hers.line to hers.dot, "a day with no receipt")
            relay.down = false
            couple.bothSync()
            couple.assertBothMatch()
        }

    @Test
    fun aRefusalIsNotBlamedOnTheConnection() =
        couple.paired {
            relay.refuses = true
            couple.herSharing.sync()
            couple.hisSharing.sync()
            assertEquals(SharingLine.NOT_CHECKED to Failure.REFUSED, hers.line to hers.why)
            assertEquals(SharingLine.CHECK_FAILED to Failure.REFUSED, his.line to his.why)
            assertEquals("status 503", couple.his.shareState.lastFailure)
            couple.sheAdds()
            assertEquals(SharingLine.WAITING to Failure.REFUSED, hers.line to hers.why)

            relay.refuses = false
            relay.down = true
            couple.herSharing.sync()
            couple.hisSharing.sync()
            assertEquals(Failure.NO_ANSWER to Failure.NO_ANSWER, hers.why to his.why)
            assertEquals("no connection", couple.hers.shareState.lastFailure)
            relay.down = false
            couple.bothSync()
            couple.assertBothMatch()
            assertNull(couple.hers.shareState.lastFailure ?: couple.his.shareState.lastFailure)
        }

    @Test
    fun aFullPhoneIsAFailedTry() =
        couple.paired {
            couple.sheAdds()
            val before = couple.his.currentCalendar()
            // Full from the first write, and with room for a few: what failed cannot be saved, and then it can.
            couple.herPhone.room = 0
            couple.herSharing.sync()
            assertEquals(SharingLine.WAITING to true, hers.line to hers.dot)
            assertFalse(Call.PUT in relay.calls, "no number is sent that was not saved")
            assertTrue(couple.herSharing.reportLines().any { "PhoneFull" in it })
            couple.herPhone.room = null
            couple.herSharing.sync()
            // Up to where the calendar fits, and only the receipt after it does not.
            for (room in 0..5) {
                couple.hisPhone.room = room
                couple.hisSharing.sync()
                assertEquals(before, couple.his.currentCalendar())
                assertEquals(SharingLine.CHECK_FAILED to true, his.line to his.dot, "room for $room")
                assertTrue(couple.hisSharing.reportLines().any { "PhoneFull" in it }, "room for $room")
            }
            couple.hisPhone.room = null
            couple.bothSync()
            couple.assertBothMatch()
        }

    @Test
    fun aFullPhoneStillSaysThatACheckFoundNothingNew() =
        couple.paired {
            couple.bothSync()
            for (phone in listOf(couple.herPhone, couple.hisPhone)) {
                clock.advance(1.minutes)
                val before = phone.sharing.status()
                phone.room = 0
                phone.sharing.sync()
                assertEquals(before.copy(tried = clock.now()), phone.sharing.status(), "only the time is not saved")
                phone.room = null
            }
        }

    @Test
    fun theTimeOfTheLastTryIsOfOneThatAskedTheRelay() =
        couple.paired {
            couple.bothSync()
            val asked = clock.now()
            clock.advance(1.minutes)
            couple.herPhone.lock.lost = true
            couple.hisPhone.lock.lost = true
            couple.herSharing.sync()
            assertEquals(asked, hers.tried, "without her key she asks for nothing")
            relay.down = true
            couple.hisSharing.sync()
            assertEquals(clock.now() to false, his.tried to his.went)
            relay.down = false
            couple.hisSharing.sync()
            assertEquals(clock.now() to true, his.tried to his.went, "he still asks whether there is a file")

            relay.before = { throw AppStopped() }
            clock.advance(1.minutes)
            assertFailsWith<AppStopped> { couple.hisSharing.stop() }
            assertEquals(SharingLine.REMOVING to clock.now() - 1.minutes, his.line to his.tried)
            relay.before = {}

            relay.down = true
            couple.herSharing.stop()
            assertEquals(SharingLine.ENDING, hers.line)
            assertEquals(clock.now() to false, hers.tried to hers.went)
        }

    @Test
    fun aCodeThatCameToNothingIsNoCheckOfTheSharingThereWas() =
        couple.paired {
            couple.bothSync()
            val before = hers
            assertEquals(clock.now(), before.tried)
            clock.advance(1.minutes)
            val code = couple.anotherPhone().sharing.newCode()
            relay.down = true
            assertEquals(ShareResult.NO_CONNECTION, couple.herSharing.share(code.text))
            assertEquals(before, hers)
            relay.down = false
            relay.someoneAnswers(code)
            assertEquals(ShareResult.SOMEONE_ANSWERED, couple.herSharing.share(code.text))
            assertEquals(before.copy(tried = null), hers)

            // The same, but found out only by a later sync.
            couple.bothSync()
            val lost = couple.anotherPhone().sharing.newCode()
            relay.before = { relay.down = it == Call.PUT_PAIRING }
            assertEquals(ShareResult.WAITING, couple.herSharing.share(lost.text))
            relay.before = {}
            relay.down = false
            relay.someoneAnswers(lost)
            couple.herSharing.sync()
            assertEquals(before.copy(tried = null), hers)
            couple.herSharing.sync()
            assertEquals(before.copy(tried = clock.now()), hers)
        }

    @Test
    fun aCalendarThatCameHasItsTimeThoughTheAppClosesAfterIt() =
        couple.paired {
            couple.sheAdds()
            couple.herSharing.sync()
            clock.advance(1.minutes)
            relay.before = { if (it == Call.PUT) throw AppStopped() }
            assertFailsWith<AppStopped> { couple.hisSharing.sync() }
            couple.hisPhone.open()
            assertEquals(SharingLine.UPDATED to clock.now(), his.line to his.tried)
        }

    @Test
    fun aFileSentAgainWithNoChangeIsNoChangeOnHisPage() =
        couple.paired {
            couple.sheAdds()
            couple.bothSync()
            assertEquals(SharingLine.UPDATED, his.line)
            clock.advance(7.days)
            val number = couple.showing.number
            couple.bothSync()
            assertEquals(number + 1, couple.showing.number)
            assertEquals(SharingLine.NO_CHANGES, his.line)
        }

    @Test
    fun aFailedCheckPutsTheDotOnACalendarThatMayBeOld() =
        couple.paired {
            relay.forget(couple.showing.link.calendarBox)
            couple.hisSharing.sync()
            assertEquals(SharingLine.MAY_BE_OLD to false, his.line to his.dot)
            relay.down = true
            couple.hisSharing.sync()
            assertEquals(SharingLine.MAY_BE_OLD to true, his.line to his.dot)
        }

    @Test
    fun aSyncWithNothingNewIsSeenOnlyInTheTimeOfTheLastTry() =
        couple.paired {
            // Her phone has yet to read the receipt, and his to ask for the first time since.
            for (phone in listOf(couple.herPhone, couple.hisPhone)) {
                phone.sharing.sync()
                val before = phone.sharing.status()
                clock.advance(1.hours)
                assertFalse(phone.sharing.sync(), "nothing is other than before")
                assertEquals(before.copy(tried = clock.now()), phone.sharing.status())
                phone.open()
                assertEquals(clock.now(), phone.sharing.status().tried, "it is kept")

                relay.down = true
                clock.advance(1.hours)
                phone.sharing.sync()
                assertEquals(clock.now() to false, phone.sharing.status().run { tried to went })
                relay.down = false
                phone.sharing.sync()
                assertEquals(before.copy(tried = clock.now()), phone.sharing.status())
            }
        }

    @Test
    fun sendingEveryDayDoesNotHideThatNoReceiptComes() =
        couple.paired {
            couple.sheAdds()
            couple.herSharing.sync()
            assertFalse(hers.dot)
            repeat(3) {
                clock.advance(1.days)
                couple.sheAdds()
                couple.herSharing.sync()
                assertEquals(Triple(SharingLine.SENT, true, clock.now()), Triple(hers.line, hers.dot, hers.tried))
            }
            couple.hisSharing.sync()
            couple.herSharing.sync()
            couple.assertBothMatch()
            couple.sheAdds()
            couple.herSharing.sync()
            assertFalse(hers.dot, "a day from his last sign of life")
            // His receipt for it is seen only when the next one goes out.
            couple.hisSharing.sync()
            clock.advance(23.hours)
            couple.sheAdds()
            couple.herSharing.sync()
            clock.advance(23.hours)
            assertFalse(hers.dot)
            clock.advance(1.hours)
            assertTrue(hers.dot)
        }

    @Test
    fun aClockThatWasAheadDoesNotHideThatNoReceiptComes() =
        couple.paired {
            clock.advance(40.days)
            couple.sheAdds()
            couple.herSharing.sync()
            clock.advance((-40).days)
            couple.herSharing.sync()
            assertEquals(SharingLine.SENT to false, hers.line to hers.dot)
            clock.advance(1.days)
            assertEquals(SharingLine.SENT to true, hers.line to hers.dot)
        }

    @Test
    fun aClockSetBackDoesNotStopTheSending() =
        couple.paired {
            clock.advance((-40).days)
            assertTrue(Call.PUT in asked { couple.herSharing.sync(look = false) })
            couple.hisSharing.sync()
            couple.herSharing.sync()
            couple.assertBothMatch()
        }

    @Test
    fun noNumberIsUsedTwice() =
        couple.paired {
            couple.sheAdds()
            relay.loseAnswerTo(Call.PUT)
            couple.herSharing.sync()
            assertEquals(2, couple.sending.number)
            assertEquals(SharingLine.WAITING, hers.line, "it may not have got through")
            couple.hisSharing.sync()
            assertEquals(2, couple.showing.number, "though it did")
            couple.sheAdds()
            couple.herSharing.sync()
            assertEquals(3 to 2L, couple.sending.number.toInt() to couple.sending.receipt?.number)
            assertEquals(SharingLine.SENT, hers.line)
            couple.hisSharing.sync()
            couple.herSharing.sync()
            couple.assertBothMatch()
        }

    @Test
    fun aFileCutShortWithItsAppIsSentAgain() =
        couple.paired {
            couple.sheAdds()
            // Before the receipt, and before the file.
            relay.stopBefore(call = 2)
            assertFailsWith<AppStopped> { couple.herSharing.sync() }
            couple.herPhone.open()
            assertEquals(SharingLine.SENDING, hers.line)
            assertTrue(couple.herSharing.plan().soon)
            couple.bothSync()
            couple.assertBothMatch()
            assertEquals(3, couple.sending.number)
        }

    @Test
    fun aChangeMadeDuringASendIsSentNext() =
        couple.paired {
            couple.sheAdds()
            relay.before = { if (it == Call.PUT) couple.sheAdds().also { relay.before = {} } }
            couple.herSharing.sync()
            assertEquals(SharingLine.SENDING, hers.line)
            couple.bothSync()
            couple.assertBothMatch()
        }

    @Test
    fun aDifferentChecksumSendsOnceMore() =
        couple.paired {
            val wrong = assertNotNull(couple.sending.receipt).copy(checksum = "synthetic")
            couple.answerByHand(wrong)
            assertEquals(listOf(Call.GET, Call.PUT), asked { couple.herSharing.sync() })
            assertEquals(SharingLine.SENT, hers.line)
            couple.answerByHand(wrong.copy(number = 2))
            assertEquals(listOf(Call.GET, Call.HAS), asked { couple.herSharing.sync() })
            assertEquals(SharingLine.SET_UP_AGAIN to true, hers.line to hers.dot)
            couple.hisSharing.sync()
            couple.herSharing.sync()
            couple.assertBothMatch()
            assertFalse(couple.sending.sentAgain, "a match puts it right")
        }

    @Test
    fun aFieldHisAppDoesNotKnowStillMatches() =
        runTest {
            val newer = couple.hers.currentCalendar().map { it.withUnknownField() }
            couple.hers.replaceCalendar(newer, LocalStore.SYNC_FORMAT_VERSION) {}
            couple.pair()
            couple.assertBothMatch()
            assertEquals(newer, couple.his.currentCalendar())
        }

    @Test
    fun aLostReceiptIsSentAgain() =
        couple.paired {
            couple.sheAdds()
            couple.herSharing.sync()
            relay.before = { if (it == Call.PUT) relay.down = true }
            couple.hisSharing.sync()
            assertEquals(2, couple.showing.number)
            assertEquals(SharingLine.UPDATED to false, his.line to his.dot, "the calendar did come")
            assertEquals("no connection", couple.his.shareState.lastFailure)
            assertTrue(couple.hisSharing.plan().soon)
            relay.before = {}
            relay.down = false
            couple.herSharing.sync()
            assertEquals(SharingLine.SENT, hers.line)
            assertEquals(listOf(Call.GET, Call.PUT), asked { couple.hisSharing.sync() })
            assertFalse(couple.hisSharing.plan().soon)
            couple.herSharing.sync()
            couple.assertBothMatch()
        }

    @Test
    fun differentRulesNumbersNeverMatch() =
        couple.paired {
            val receipt = assertNotNull(couple.sending.receipt)
            couple.answerByHand(receipt.copy(rules = Engine.RULES_NUMBER + 1))
            couple.herSharing.sync()
            assertEquals(SharingLine.UPDATE_BOTH to true, hers.line to hers.dot)
            couple.sheAdds()
            couple.herSharing.sync()
            couple.hisSharing.sync()
            couple.sendByHand(number = 3, rules = Engine.RULES_NUMBER + 1)
            couple.hisSharing.sync()
            assertEquals(SharingLine.UPDATE_BOTH to true, his.line to his.dot)
            assertEquals(3, couple.showing.number)
        }

    @Test
    fun anUpdateOfEitherAppIsToldToTheOther() =
        couple.paired {
            // As the versions before left them.
            val older = Engine.RULES_NUMBER - 1
            couple.hers.shareState = ShareState(couple.sending.copy(rules = older))
            assertEquals(listOf(Call.GET, Call.PUT), asked { couple.herSharing.sync(look = false) })
            val box = couple.keys().receipt
            val receipt = assertNotNull(couple.sending.receipt).copy(rules = older)
            val sealed = SealedFile.seal(recordJson.encodeToString(receipt), box, JcaPhoneCrypto)
            couple.his.shareState =
                ShareState(couple.showing.copy(receipt = base64Url.encode(sealed)))
            relay.files[box.name] = sealed
            // No new file for him, only his own update.
            relay.files -= couple.keys().calendar.name
            couple.hisSharing.sync()
            val told = recordJson.decodeFromString<Receipt>(assertIs<Opened.Content>(couple.opened(box)).text)
            assertEquals(receipt.copy(rules = Engine.RULES_NUMBER), told)
        }

    @Test
    fun aKeyThatComesBackPutsSharingRight() =
        couple.paired {
            couple.sheAdds()
            couple.herPhone.lock.lost = true
            couple.hisPhone.lock.lost = true
            assertEquals(emptyList(), asked { couple.herSharing.sync() })
            assertEquals(listOf(Call.HAS), asked { couple.hisSharing.sync() })
            assertEquals(SharingLine.SET_UP_AGAIN to true, hers.line to hers.dot)
            assertEquals(SharingLine.SHOW_AGAIN to true, his.line to his.dot)
            assertEquals("key lost", couple.hers.shareState.lastFailure)
            couple.herPhone.lock.lost = false
            couple.hisPhone.lock.lost = false
            couple.bothSync()
            couple.assertBothMatch()
        }

    @Test
    fun aKeyStoreThatFailsForADayHasToBeSetUpAgain() =
        couple.paired {
            couple.herPhone.lock.busy = true
            couple.hisPhone.lock.busy = true

            repeat(24) {
                bothTry()
                assertEquals(SharingLine.NOT_CHECKED to SharingLine.CHECK_FAILED, hers.line to his.line, "hour $it")
                clock.advance(1.hours)
            }
            assertEquals(Failure.PHONE to Failure.PHONE, hers.why to his.why)
            bothTry()
            assertEquals(SharingLine.SET_UP_AGAIN to SharingLine.SHOW_AGAIN, hers.line to his.line)
            couple.herPhone.lock.busy = false
            couple.hisPhone.lock.busy = false
            couple.bothSync()
            couple.assertBothMatch()
        }

    @Test
    fun aBusyKeyStoreIsAFailedTryAndNotALostKey() =
        couple.paired {
            couple.sheAdds()
            couple.herPhone.lock.busy = true
            couple.hisPhone.lock.busy = true
            couple.herSharing.sync()
            couple.hisSharing.sync()
            assertEquals(SharingLine.WAITING to SharingLine.CHECK_FAILED, hers.line to his.line)
            // The clock is put right while it lasts: the day is counted from there.
            clock.advance((-40).days)
            couple.hisSharing.sync()
            clock.advance(23.hours)
            couple.hisSharing.sync()
            assertEquals(SharingLine.CHECK_FAILED, his.line)
            clock.advance(1.hours)
            couple.hisSharing.sync()
            assertEquals(SharingLine.SHOW_AGAIN, his.line)
            couple.herPhone.lock.busy = false
            couple.hisPhone.lock.busy = false
            couple.bothSync()
            couple.assertBothMatch()
        }

    @Test
    fun aPhoneThatDoesNotShareAsksNothing() =
        runTest {
            val store = freshStore()
            val phone =
                SharingPhone(
                    JcaPhoneCrypto,
                    couple.herPhone.lock,
                    { error("No relay is asked") },
                    EmptyCoroutineContext,
                )
            val sharing = Sharing(store, phone, TestClock())
            sharing.sync()
            sharing.stop()
            sharing.removeNow()
            assertFalse(sharing.on || sharing.plan().soon)
            assertNull(sharing.plan().every)
            assertEquals(SharingLine.OFF, sharing.status().line)
            assertEquals(ShareState(), store.shareState)
        }

    @Test
    fun howOftenHeChecksIsOnHerPageToo() =
        couple.paired {
            assertEquals(240.minutes to 1.days, couple.hisSharing.plan().every to couple.herSharing.plan().every)
            val taken = couple.sending.receipt?.takenAt
            clock.advance(5.minutes)
            couple.hisSharing.every = 15.minutes
            assertEquals(15.minutes, couple.hisSharing.plan().every)
            assertTrue(couple.hisSharing.plan().soon)
            couple.bothSync()
            assertEquals(15.minutes, couple.herSharing.every)
            assertEquals(taken, couple.sending.receipt?.takenAt, "when he took the calendar has not changed")
            couple.assertBothMatch()
        }

    @Test
    fun aChoiceMadeWhileTheReceiptIsSentIsToldNext() =
        couple.paired {
            couple.sheAdds()
            couple.herSharing.sync()
            relay.before = { if (it == Call.PUT) couple.hisSharing.every = 15.minutes }
            couple.hisSharing.sync()
            relay.before = {}
            assertTrue(couple.hisSharing.plan().soon)
            couple.bothSync()
            assertEquals(15.minutes, couple.herSharing.every)
        }

    @Test
    fun aForgottenFileIsNotPutBackForAPhoneThatStopped() =
        couple.paired {
            couple.hisSharing.stop()
            relay.forget(couple.sending.link.calendarBox)
            assertEquals(listOf(Call.HAS, Call.GET, Call.DELETE), asked { couple.herSharing.sync(look = false) })
            assertEquals(SharingLine.STOPPED_THERE, hers.line)
        }

    @Test
    fun oneBusyTryLongAgoIsNoLostKey() =
        couple.paired {
            couple.herPhone.lock.busy = true
            couple.hisPhone.lock.busy = true

            bothTry()
            clock.advance(2.days)
            assertEquals(SharingLine.NOT_CHECKED to SharingLine.CHECK_FAILED, hers.line to his.line)
            bothTry()
            assertEquals(SharingLine.SET_UP_AGAIN to SharingLine.SHOW_AGAIN, hers.line to his.line)
        }

    @Test
    fun aFailureIsKeptWithoutThePhonesOwnWords() =
        couple.paired {
            couple.herPhone.lock.busy = true
            couple.herSharing.sync()
            assertEquals("IllegalStateException 7", couple.hers.shareState.lastFailure)
        }

    @Test
    fun aServerOfOnesOwnIsTriedFirst() =
        runTest {
            val sharing = couple.hisSharing
            assertFalse(sharing.useServer("http://sync.example"))
            assertEquals(emptyList(), relay.calls)
            relay.down = true
            assertFalse(sharing.useServer("https://sync.example"))
            assertEquals("", sharing.server)
            relay.down = false
            assertTrue(sharing.useServer("https://sync.example/"))
            assertEquals("https://sync.example", sharing.server)
            assertEquals(emptySet(), relay.files.keys, "what it wrote is gone again")
            assertEquals("https://sync.example", ShareCode.decode(sharing.newCode().text)?.relay)
            relay.down = true
            assertTrue(sharing.useServer(STANDARD_RELAY), "the standard one is taken as it is")
            assertEquals("", sharing.server)
        }

    @Test
    fun aReportHoldsNoSecret() =
        couple.paired {
            relay.refuses = true
            couple.herSharing.sync()
            couple.hisSharing.sync()
            val lines = couple.herSharing.reportLines() + couple.hisSharing.reportLines()
            assertTrue(lines.any { "status 503" in it } && lines.any { "NOT_CHECKED" in it }, "$lines")
            for (link in listOf(couple.sending.link, couple.showing.link)) {
                for (secret in listOf(link.lockedRoot, link.calendarBox, link.receiptBox, link.note)) {
                    assertTrue(lines.none { secret in it })
                }
            }
            assertTrue(lines.none { "42seah" in it || couple.sending.checksum in it })
        }

    @Test
    fun aServerTakenWithRoomAgainClearsTheFailure() =
        runTest {
            couple.herPhone.room = 0
            assertFalse(couple.herSharing.useServer("https://sync.example"))
            assertTrue("Last failure: PhoneFull" in couple.herSharing.reportLines())
            couple.herPhone.room = null
            assertTrue(couple.herSharing.useServer("https://sync.example"))
            assertTrue(couple.herSharing.reportLines().none { "failure" in it })
        }
}
