package app.fortyseah.data.sync

import app.fortyseah.engine.Engine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The two tables of the Sharing page, a test for each row in their order: the line, the dot and the time. */
class SharingStatusTest {
    private val sent = Instant.parse("2026-12-14T12:00:00Z")
    private val taken = sent + 1.hours
    private val sentAt = sent.toEpochMilliseconds()
    private val link = Link("", lockedRoot = "root", calendarBox = "calendar", receiptBox = "receipt", note = "note")

    private val receipt =
        Receipt(number = 3, checksum = "sum", taken.toEpochMilliseconds(), Engine.RULES_NUMBER, everyMinutes = 240)
    private val matched = Sending(link, number = 3, checksum = "sum", sentAt = sentAt, sentLog = LOG, receipt = receipt)
    private val waitingForHim = matched.copy(receipt = receipt.copy(number = 2, checksum = "earlier"))
    private val shown =
        Showing(link, number = 3, tag = "tag", sentAt = sentAt, theirRules = Engine.RULES_NUMBER, receiptSeen = 0)

    private fun check(
        pairing: Pairing?,
        line: SharingLine,
        dot: Boolean,
        at: Instant? = null,
        refused: Boolean = false,
        later: Duration = 2.hours,
        log: Long = LOG,
        waiting: List<Note> = emptyList(),
    ) {
        val notes = waiting.map { WaitingNote("", "box", "note", it, since = sentAt) }
        val status = ShareState(pairing, notes).status(log, (sent + later).toEpochMilliseconds())
        assertEquals(listOf(line, dot, at, refused), status.run { listOf(this.line, this.dot, this.at, this.refused) })
    }

    @Test
    fun sharingIsOff() {
        check(null, SharingLine.OFF, dot = false)
        check(null, SharingLine.OFF, dot = false, waiting = listOf(Note.STOPPED))
    }

    @Test
    fun heStopped() = check(matched.copy(stoppedThere = true), SharingLine.STOPPED_THERE, dot = true)

    @Test
    fun sheStoppedAndTheNoteHasNotGotThrough() {
        check(null, SharingLine.ENDING, dot = true, waiting = listOf(Note.ENDED))
        check(matched, SharingLine.MATCHED, dot = false, at = taken, waiting = listOf(Note.ENDED))
    }

    @Test
    fun herRulesNumberIsAnother() {
        for (other in listOf(-1, 1)) {
            val rules = Engine.RULES_NUMBER + other
            check(matched.copy(receipt = receipt.copy(rules = rules)), SharingLine.UPDATE_BOTH, dot = true)
        }
    }

    @Test
    fun sheCannotReadHisReceipt() = check(matched.copy(receiptUnreadable = true), SharingLine.UPDATE_THIS, dot = true)

    @Test
    fun herSharingHasToBeSetUpAgain() {
        val other = matched.copy(receipt = receipt.copy(checksum = "other"))
        check(other.copy(sentAgain = true), SharingLine.SET_UP_AGAIN, dot = true)
        check(other, SharingLine.SENDING, dot = false)
        check(matched.copy(keyLost = true), SharingLine.SET_UP_AGAIN, dot = true)
        val busy = matched.copy(failed = Failure.NO_ANSWER, busySince = sentAt)
        check(busy, SharingLine.NOT_CHECKED, dot = false, later = 23.hours)
        check(busy, SharingLine.SET_UP_AGAIN, dot = true, later = 24.hours)
    }

    @Test
    fun herCalendarIsTooBig() {
        check(matched.copy(tooBig = true), SharingLine.TOO_BIG, dot = true)
        check(matched.copy(tooBig = true), SharingLine.TOO_BIG, dot = true, later = 8.days)
    }

    @Test
    fun somethingWaitsAndTheLastTryFailed() {
        check(matched.copy(failed = Failure.NO_ANSWER), SharingLine.WAITING, dot = true, log = LOG + 1)
        check(matched.copy(failed = Failure.REFUSED), SharingLine.WAITING, dot = true, refused = true, log = LOG + 1)
        val answering = matched.copy(answer = Answer("box", "key"), failed = Failure.NO_ANSWER)
        check(answering, SharingLine.WAITING, dot = true)
    }

    @Test
    fun somethingWaits() {
        check(matched, SharingLine.SENDING, dot = false, log = LOG + 1)
        check(matched.copy(answer = Answer("box", "key")), SharingLine.SENDING, dot = false)
        check(matched.copy(sentLog = NOT_TAKEN), SharingLine.SENDING, dot = false)
        check(matched, SharingLine.SENDING, dot = false, later = 7.days)
        check(matched, SharingLine.SENDING, dot = false, later = (-1).hours)
    }

    @Test
    fun nothingWaitsAndTheLastTryFailed() {
        val failed = matched.copy(failed = Failure.NO_ANSWER)
        check(failed, SharingLine.NOT_CHECKED, dot = false, later = 2.days)
        check(failed.copy(failed = Failure.REFUSED), SharingLine.NOT_CHECKED, dot = false, refused = true)
        val unmatched = waitingForHim.copy(failed = Failure.NO_ANSWER)
        check(unmatched, SharingLine.NOT_CHECKED, dot = false, later = 23.hours)
        check(unmatched, SharingLine.NOT_CHECKED, dot = true, later = 24.hours)
    }

    @Test
    fun sentWithNoReceiptYet() {
        for (waiting in listOf(waitingForHim, matched.copy(receipt = null))) {
            check(waiting, SharingLine.SENT, dot = false, at = sent, later = 23.hours)
            check(waiting, SharingLine.SENT, dot = true, at = sent, later = 24.hours)
        }
    }

    @Test
    fun theReceiptMatches() = check(matched, SharingLine.MATCHED, dot = false, at = taken, later = 6.days)

    @Test
    fun heStoppedAndTheNoteHasNotGotThrough() = check(shown.copy(stopping = true), SharingLine.REMOVING, dot = true)

    @Test
    fun hisPhoneLostItsKey() {
        check(shown.copy(keyLost = true), SharingLine.SHOW_AGAIN, dot = true)
        val busy = shown.copy(failed = Failure.NO_ANSWER, busySince = sentAt)
        check(busy, SharingLine.CHECK_FAILED, dot = true, at = sent, later = 23.hours)
        check(busy, SharingLine.SHOW_AGAIN, dot = true, later = 24.hours)
    }

    @Test
    fun heCannotReadTheFile() = check(shown.copy(unreadable = true), SharingLine.UPDATE_THIS, dot = true)

    @Test
    fun thereIsNoFile() {
        check(shown.copy(noFileDays = 0, noFileCounted = 0), SharingLine.MAY_BE_OLD, dot = false, at = sent)
        check(shown.copy(noFileDays = 1, noFileCounted = 0), SharingLine.MAY_BE_OLD, dot = true, at = sent)
    }

    @Test
    fun hisRulesNumberIsAnother() =
        check(shown.copy(theirRules = Engine.RULES_NUMBER + 1), SharingLine.UPDATE_BOTH, dot = true, at = sent)

    @Test
    fun hisLastCheckFailed() {
        check(shown.copy(failed = Failure.NO_ANSWER), SharingLine.CHECK_FAILED, dot = true, at = sent)
        check(shown.copy(failed = Failure.REFUSED), SharingLine.CHECK_FAILED, dot = true, at = sent, refused = true)
    }

    @Test
    fun otherwiseItIsUpdated() = check(shown, SharingLine.UPDATED, dot = false, at = sent, later = 20.days)

    @Test
    fun theFirstRowThatAppliesWins() {
        // Everything at once, and then without the first of them, one row after another.
        val other = receipt.copy(rules = Engine.RULES_NUMBER + 1, checksum = "other")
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
            without: Sending.() -> Sending,
        ) {
            check(hers, line, dot = true, waiting = listOf(Note.ENDED), later = 2.days)
            hers = hers.without()
        }
        hers(SharingLine.STOPPED_THERE) { copy(stoppedThere = false) }
        hers(SharingLine.UPDATE_BOTH) { copy(receipt = waitingForHim.receipt) }
        hers(SharingLine.UPDATE_THIS) { copy(receiptUnreadable = false) }
        hers(SharingLine.SET_UP_AGAIN) { copy(keyLost = false) }
        hers(SharingLine.TOO_BIG) { copy(tooBig = false) }
        hers(SharingLine.WAITING) { copy(sentLog = LOG) }
        hers(SharingLine.NOT_CHECKED) { copy(failed = null) }
        check(hers, SharingLine.SENT, dot = true, at = sent, later = 2.days)

        var his =
            shown.copy(
                stopping = true,
                keyLost = true,
                unreadable = true,
                noFileDays = 1,
                theirRules = Engine.RULES_NUMBER + 1,
                failed = Failure.NO_ANSWER,
            )

        fun his(
            line: SharingLine,
            at: Instant? = null,
            without: Showing.() -> Showing,
        ) {
            check(his, line, dot = true, at = at)
            his = his.without()
        }
        his(SharingLine.REMOVING) { copy(stopping = false) }
        his(SharingLine.SHOW_AGAIN) { copy(keyLost = false) }
        his(SharingLine.UPDATE_THIS) { copy(unreadable = false) }
        his(SharingLine.MAY_BE_OLD, sent) { copy(noFileDays = null) }
        his(SharingLine.UPDATE_BOTH, sent) { copy(theirRules = Engine.RULES_NUMBER) }
        his(SharingLine.CHECK_FAILED, sent) { copy(failed = null) }
        check(his, SharingLine.UPDATED, dot = false, at = sent)
    }

    private companion object {
        const val LOG = 10L
    }
}
