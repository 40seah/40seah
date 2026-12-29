package app.fortyseah.data.sync

import app.fortyseah.data.RecordsFile
import app.fortyseah.engine.Engine
import app.fortyseah.store.Store
import app.fortyseah.store.recordJson

// Sending, on the phone that shares.

/** Her sharing, unless he stopped, or she did, which a request that was running then finds out by this. */
private val SharingWork.hers get() = (state.pairing as? Sending)?.takeUnless { it.stoppedThere }

internal suspend fun SharingWork.syncHers(look: Boolean) {
    val link = hers?.link ?: return
    withKeys(link) { keys ->
        if (answerTaken(scanned = false)) sendWhatIsDue(keys, look)
        ended(failure = null)
    }
}

private suspend fun SharingWork.sendWhatIsDue(
    keys: ShareKeys,
    look: Boolean,
) {
    if (look) lookForReceipt(keys.receipt)
    if (!fileDue() && !fileForgotten()) return
    // Always before a file is sent, as he may have stopped.
    if (!look) lookForReceipt(keys.receipt)
    sendFile(keys.calendar)
}

private fun SharingWork.fileDue() = hers?.fileDue(store.changeLog.size(), now()) == true

private suspend fun SharingWork.fileForgotten() =
    hers?.run { !tooBig && !ask(link.relay) { has(link.calendarBox) } } == true

private suspend fun SharingWork.sendFile(box: Box) {
    val number = (hers ?: return).number + 1
    val file = sealCalendar(number, box)
    val link = hers?.link ?: return
    if (file.tooBig) return change<Sending> { copy(tooBig = true, sentLog = file.log) }
    // Before it is sent, so that no number is ever used for two files, whatever becomes of this one.
    change<Sending> {
        copy(
            number = number,
            checksum = file.checksum,
            sentAt = file.sentAt,
            sentLog = NOT_TAKEN,
            rules = Engine.RULES_NUMBER,
            silentSince = minOf(silentSince ?: file.sentAt, file.sentAt),
            sentAgain = sentAgain || otherChecksum,
            tooBig = false,
        )
    }
    ask(link.relay) { put(box.name, file.bytes) }
    change<Sending> { copy(sentLog = file.log) }
}

private suspend fun SharingWork.lookForReceipt(box: Box) {
    val link = hers?.link ?: return
    val file = ask(link.relay) { get(box.name, tag = null) } as? Fetched.File ?: return
    when (val opened = open(file.bytes, box)) {
        is Opened.Over -> {
            ask(link.relay) { delete(link.calendarBox) }
            change<Sending> { copy(stoppedThere = true) }
            forgetKey()
        }

        else -> {
            val found = opened.receipt()
            change<Sending> { if (found == null) copy(receiptUnreadable = true) else withReceipt(found, now()) }
        }
    }
}

/**
 * Leaves her key for his phone, if that is still to be done. This sharing is over when someone else's is there, or when
 * his code is, which it is not if she [scanned] it just now. Then she has yet to be told.
 */
internal suspend fun SharingWork.answerTaken(scanned: Boolean): Boolean {
    val sharing = hers ?: return false
    val link = sharing.link
    val key = base64Url.decode(sharing.answer ?: return true)
    // His phone no longer looks, and only an earlier try can still have reached it.
    val late = !scanned && now() - sharing.sentAt !in 0..<CODE_SHOWN.inWholeMilliseconds
    val taken =
        ask(link.relay) {
            // Her own key in the box: an earlier try got through, and only its answer was lost.
            val there = if (!late && putPairing(sharing.pairingBox, key)) key else pairing(sharing.pairingBox)
            when {
                there != null -> there.contentEquals(key)

                // A relay keeps his receipt for longer than her key.
                late -> has(link.receiptBox)

                else -> throw RelayUnreachable(refused = false)
            }
        }
    if (!taken && !late) ask(link.relay) { delete(link.calendarBox) }
    update {
        when (pairing) {
            is Sending if taken -> {
                val ended = endedNotes(pairing.earlier)
                copy(pairing = pairing.copy(answer = null, earlier = null), waitingNotes = waitingNotes + ended)
            }

            is Sending -> {
                // The last try was not of this one.
                copy(
                    pairing = pairing.earlier,
                    // His phone may have it after all, if both the relay and his receipt were lost.
                    waitingNotes = waitingNotes + listOfNotNull(link.endedNote().takeIf { late }),
                    lastTry = null,
                    notReceived = true,
                )
            }

            else -> {
                this
            }
        }
    }
    if (!taken) {
        if (late) sendNotes()
        asked = false
    }
    if (!on) forgetKey()
    return taken
}

/** For this sharing and each it was to end, but for one that he stopped. */
internal fun SharingWork.endedNotes(sharing: Sending?): List<WaitingNote> =
    generateSequence(sharing) { it.earlier }
        .filterNot { it.stoppedThere }
        .map { it.link.endedNote() }
        .toList()

/** For a first file on its way as she stops, whose sharing is never saved. */
internal fun SharingWork.beginningNote(): List<WaitingNote> = listOfNotNull(beginning?.endedNote())

/** The calendar as it is now, sealed to be sent; [log] is the change log's size with it. */
internal class SealedCalendar(
    val bytes: ByteArray,
    val checksum: String,
    val sentAt: Long,
    val log: Long,
) {
    val tooBig get() = bytes.size > SealedFile.MAX_BYTES
}

internal suspend fun SharingWork.sealCalendar(
    number: Long,
    box: Box,
): SealedCalendar {
    val log = store.changeLog.size()
    val records = store.changeLog.current()
    val sentAt = now()
    return inBackground {
        val text = RecordsFile.write(records, Store.SYNC_FORMAT_VERSION)
        val file = CalendarFile(number, sentAt, Engine.RULES_NUMBER, text)
        val bytes = SealedFile.seal(recordJson.encodeToString(file), box, crypto)
        SealedCalendar(bytes, checksum(records, crypto), sentAt, log)
    }
}
