package app.fortyseah.data.sync

import app.fortyseah.engine.Engine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * The two tables of the Sharing page: the line, the dot and the time. A row both phones have is tested once, and
 * [theFirstRowThatAppliesWins] holds their order.
 */
class SharingStatusTest {
    private val sent = Instant.parse("2026-12-14T12:00:00Z")
    private val sentAt = sent.toEpochMilliseconds()
    private val link = Link("", lockedRoot = "root", calendarBox = "calendar", receiptBox = "receipt", note = "note")

    private val receipt =
        Receipt(number = 3, checksum = "sum", takenAt = sentAt + HOUR, Engine.RULES_NUMBER, everyMinutes = 240)
    private val matched =
        Sending(link, "box", number = 3, checksum = "sum", sentAt = sentAt, sentLog = LOG, receipt = receipt)
    private val waitingForHim =
        matched.copy(receipt = receipt.copy(number = 2, checksum = "earlier"), silentSince = sentAt)
    private val shown =
        Showing(link, number = 3, tag = "tag", sentAt = sentAt, theirRules = Engine.RULES_NUMBER, receiptSeen = 0)

    private fun check(
        pairing: Pairing?,
        line: SharingLine,
        dot: Boolean,
        at: Instant? = null,
        why: Failure? = null,
        later: Duration = 2.hours,
        log: Long = LOG,
        waiting: List<Note> = emptyList(),
    ) {
        val notes = waiting.map { WaitingNote("", "box", "note", it, CountedDays(counted = sentAt)) }
        val status = ShareState(pairing, notes).status(log, (sent + later).toEpochMilliseconds())
        assertEquals(listOf(line, dot, at, why), status.run { listOf(this.line, this.dot, this.at, this.why) })
    }

    @Test
    fun sharingIsOff() {
        check(null, SharingLine.OFF, dot = false)
        check(null, SharingLine.OFF, dot = false, waiting = listOf(Note.STOPPED))
    }

    @Test
    fun aNoteThatIsOutIsNoLongerOnThePage() {
        for (kind in Note.entries) {
            val out = WaitingNote("", "box", "note", kind, CountedDays(counted = sentAt), left = sentAt)
            val state = ShareState(waitingNotes = listOf(out))
            assertEquals(SharingLine.OFF to false, state.status(LOG, sentAt).lineAndDot)
            assertEquals(false to 1.days, state.plan(LOG, sentAt).run { soon to every }, "it is looked at once more")
        }
    }

    @Test
    fun sheHasYetToReadThatHisPhoneNeverGotIt() {
        for (pairing in listOf(null, matched, matched.copy(stoppedThere = true))) {
            val status = ShareState(pairing, notReceived = true).status(LOG, sentAt)
            assertEquals(SharingLine.NOT_RECEIVED to true, status.lineAndDot)
        }
    }

    @Test
    fun heStopped() = check(matched.copy(stoppedThere = true), SharingLine.STOPPED_THERE, dot = true)

    @Test
    fun sheStoppedAndTheNoteHasNotGotThrough() {
        check(null, SharingLine.ENDING, dot = true, waiting = listOf(Note.ENDED))
        check(matched, SharingLine.MATCHED, dot = false, waiting = listOf(Note.ENDED))
    }

    @Test
    fun sheCannotReadHisReceipt() = check(matched.copy(receiptUnreadable = true), SharingLine.UPDATE_THIS, dot = true)

    @Test
    fun thePhoneWithTheLowerRulesNumberIsTheOneToUpdate() {
        for ((other, line) in listOf(-1 to SharingLine.UPDATE_OTHER, 1 to SharingLine.UPDATE_THIS)) {
            val rules = Engine.RULES_NUMBER + other
            check(matched.copy(receipt = receipt.copy(rules = rules)), line, dot = true)
            check(shown.copy(theirRules = rules), line, dot = true, at = sent)
        }
    }

    @Test
    fun herSharingHasToBeSetUpAgain() {
        val other = matched.copy(receipt = receipt.copy(checksum = "other"))
        check(other.copy(sentAgain = true), SharingLine.SET_UP_AGAIN, dot = true)
        check(other, SharingLine.SENDING, dot = false)
        check(matched.copy(keyLost = true), SharingLine.SET_UP_AGAIN, dot = true)
        val busy = matched.copy(failed = Failure.PHONE, keyBusy = CountedDays(0, sentAt))
        check(busy, SharingLine.NOT_CHECKED, dot = false, why = Failure.PHONE, later = 2.days)
        check(busy.copy(keyBusy = CountedDays(1, sentAt)), SharingLine.SET_UP_AGAIN, dot = true)
    }

    @Test
    fun herCalendarIsTooBig() {
        check(matched.copy(tooBig = true), SharingLine.TOO_BIG, dot = true)
        check(matched.copy(tooBig = true), SharingLine.TOO_BIG, dot = true, later = 8.days)
    }

    @Test
    fun somethingWaitsAndTheLastTryFailed() {
        for (why in Failure.entries) {
            check(matched.copy(failed = why), SharingLine.WAITING, dot = true, why = why, log = LOG + 1)
        }
        val answering = matched.copy(answer = "key", failed = Failure.NO_ANSWER)
        check(answering, SharingLine.WAITING, dot = true, why = Failure.NO_ANSWER)
    }

    @Test
    fun somethingWaits() {
        check(matched, SharingLine.SENDING, dot = false, log = LOG + 1)
        check(matched.copy(answer = "key"), SharingLine.SENDING, dot = false)
        check(matched.copy(sentLog = NOT_TAKEN), SharingLine.SENDING, dot = false)
        check(matched, SharingLine.SENDING, dot = false, later = 7.days)
        check(matched, SharingLine.SENDING, dot = false, later = (-1).hours)
    }

    @Test
    fun nothingWaitsAndTheLastTryFailed() {
        for (why in Failure.entries) {
            check(matched.copy(failed = why), SharingLine.NOT_CHECKED, dot = false, why = why, later = 2.days)
            val unmatched = waitingForHim.copy(failed = why)
            check(unmatched, SharingLine.NOT_CHECKED, dot = false, why = why, later = 23.hours)
            check(unmatched, SharingLine.NOT_CHECKED, dot = true, why = why, later = 24.hours)
        }
    }

    @Test
    fun sentWithNoReceiptYet() {
        for (waiting in listOf(waitingForHim, waitingForHim.copy(receipt = null))) {
            check(waiting, SharingLine.SENT, dot = false, later = 23.hours)
            check(waiting, SharingLine.SENT, dot = true, later = 24.hours)
        }
        val lately = waitingForHim.copy(sentAt = sentAt + DAY)
        check(lately, SharingLine.SENT, dot = true, later = 25.hours)
    }

    @Test
    fun theReceiptMatches() = check(matched, SharingLine.MATCHED, dot = false, later = 6.days)

    @Test
    fun heStoppedAndTheNoteHasNotGotThrough() = check(shown.copy(stopping = true), SharingLine.REMOVING, dot = true)

    @Test
    fun hisPhoneLostItsKey() {
        check(shown.copy(keyLost = true), SharingLine.SHOW_AGAIN, dot = true)
        val busy = shown.copy(failed = Failure.PHONE, keyBusy = CountedDays(0, sentAt))
        check(busy, SharingLine.CHECK_FAILED, dot = true, at = sent, why = Failure.PHONE, later = 2.days)
        check(busy.copy(keyBusy = CountedDays(1, sentAt)), SharingLine.SHOW_AGAIN, dot = true)
    }

    @Test
    fun heCannotReadTheFile() = check(shown.copy(unreadable = true), SharingLine.UPDATE_THIS, dot = true)

    @Test
    fun thereIsNoFile() {
        val none = shown.copy(noFile = CountedDays(0, sentAt))
        check(none, SharingLine.MAY_BE_OLD, dot = false, at = sent, later = 2.days)
        check(none.copy(noFile = CountedDays(1, sentAt)), SharingLine.MAY_BE_OLD, dot = true, at = sent)
        check(none.copy(failed = Failure.NO_ANSWER), SharingLine.MAY_BE_OLD, dot = true, at = sent)
    }

    @Test
    fun hisLastCheckFailed() {
        for (why in Failure.entries) {
            check(shown.copy(failed = why), SharingLine.CHECK_FAILED, dot = true, at = sent, why = why)
        }
    }

    @Test
    fun hisLastCheckFoundNothingNew() =
        check(shown.copy(nothingNew = true), SharingLine.NO_CHANGES, dot = false, later = 20.days)

    @Test
    fun otherwiseItIsUpdated() = check(shown, SharingLine.UPDATED, dot = false, later = 20.days)

    @Test
    fun anyLineSaysWhenTheLastTryWasAndHowItWent() {
        val ending = WaitingNote("", "box", "note", Note.ENDED, CountedDays(counted = sentAt))
        for (went in listOf(true, false)) {
            for (pairing in listOf(null, matched, matched.copy(tooBig = true), shown, shown.copy(stopping = true))) {
                val state = ShareState(pairing, listOf(ending), lastTry = LastTry(sentAt, went))
                assertEquals(sent to went, state.status(LOG, sentAt + DAY).run { tried to this.went })
            }
        }
        assertEquals(null, ShareState(matched).status(LOG, sentAt).tried)
    }

    @Test
    fun theFirstRowThatAppliesWins() {
        // Everything at once, and then without the first of them, one row after another.
        val other = receipt.copy(rules = Engine.RULES_NUMBER - 1, checksum = "other")
        var hers =
            matched.copy(
                stoppedThere = true,
                receipt = other,
                receiptUnreadable = true,
                keyLost = true,
                tooBig = true,
                sentLog = NOT_TAKEN,
                failed = Failure.NO_ANSWER,
            )

        fun hers(
            line: SharingLine,
            why: Failure? = null,
            without: Sending.() -> Sending,
        ) {
            check(hers, line, dot = true, why = why, waiting = listOf(Note.ENDED), later = 2.days)
            hers = hers.without()
        }
        hers(SharingLine.STOPPED_THERE) { copy(stoppedThere = false) }
        hers(SharingLine.SET_UP_AGAIN) { copy(keyLost = false) }
        hers(SharingLine.UPDATE_THIS) { copy(receiptUnreadable = false) }
        hers(SharingLine.UPDATE_OTHER) { copy(receipt = waitingForHim.receipt, silentSince = sentAt) }
        hers(SharingLine.TOO_BIG) { copy(tooBig = false) }
        hers(SharingLine.WAITING, Failure.NO_ANSWER) { copy(sentLog = LOG) }
        hers(SharingLine.NOT_CHECKED, Failure.NO_ANSWER) { copy(failed = null) }
        check(hers, SharingLine.SENT, dot = true, later = 2.days)

        var his =
            shown.copy(
                stopping = true,
                keyLost = true,
                unreadable = true,
                noFile = CountedDays(1, sentAt),
                theirRules = Engine.RULES_NUMBER - 1,
                failed = Failure.NO_ANSWER,
                nothingNew = true,
            )

        fun his(
            line: SharingLine,
            at: Instant? = null,
            why: Failure? = null,
            without: Showing.() -> Showing,
        ) {
            check(his, line, dot = true, at = at, why = why)
            his = his.without()
        }
        his(SharingLine.REMOVING) { copy(stopping = false) }
        his(SharingLine.SHOW_AGAIN) { copy(keyLost = false) }
        his(SharingLine.UPDATE_THIS) { copy(unreadable = false) }
        his(SharingLine.MAY_BE_OLD, sent) { copy(noFile = null) }
        his(SharingLine.UPDATE_OTHER, sent) { copy(theirRules = Engine.RULES_NUMBER) }
        his(SharingLine.CHECK_FAILED, sent, Failure.NO_ANSWER) { copy(failed = null) }
        check(his, SharingLine.NO_CHANGES, dot = false)
        check(his.copy(nothingNew = false), SharingLine.UPDATED, dot = false)
    }

    @Test
    fun aLostKeyWakesThePhoneOnlyAsOftenAsEver() {
        val note = WaitingNote("", "box", "note", Note.ENDED, CountedDays(counted = sentAt))

        fun plan(
            pairing: Pairing,
            vararg notes: WaitingNote,
        ) = ShareState(pairing, notes.toList()).plan(LOG, sentAt)
        val hers = listOf(matched.copy(sentLog = NOT_TAKEN), matched.copy(answer = "key"))
        for (due in hers + shown.copy(receiptSeen = null)) {
            assertTrue(plan(due).soon, "$due")
            val lost = due.tried(keyLost = true)
            assertFalse(plan(lost).soon, "$due")
            assertEquals(plan(due).every, plan(lost).every, "it still tries the key")
            assertTrue(plan(lost, note).soon, "a note needs no key")
        }
        assertTrue(plan(shown.copy(stopping = true, keyLost = true)).soon, "nor does his own")
    }

    private companion object {
        const val LOG = 10L
        val HOUR = 1.hours.inWholeMilliseconds
    }
}
