package app.fortyseah.data.sync

import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.recordJson
import app.fortyseah.engine.Engine

// Sending, on the phone that shares.

internal suspend fun SharingWork.syncHers(look: Boolean) {
    val sharing = state.pairing as Sending
    if (sharing.stoppedThere) return
    withKeys(sharing.link) { keys ->
        attempt {
            if (!answerTaken()) return@attempt
            if (look || fileDue()) lookForReceipt(keys.receipt)
            val now = state.pairing as Sending
            val send =
                when {
                    now.stoppedThere -> false
                    fileDue() -> true
                    now.tooBig -> false
                    else -> !ask(now.link.relay) { has(now.link.calendarBox) }
                }
            if (send) sendFile(keys.calendar)
        }
    }
}

private fun SharingWork.fileDue() = (state.pairing as Sending).fileDue(store.changeLog.size(), now())

private suspend fun SharingWork.sendFile(box: Box) {
    val last = state.pairing as Sending
    val file = sealCalendar(last.number + 1, box)
    if (file.tooBig) return change<Sending> { copy(tooBig = true, sentLog = file.log) }
    // Before it is sent, so that no number is ever used for two files, whatever becomes of this one.
    change<Sending> {
        copy(
            number = last.number + 1,
            checksum = file.checksum,
            sentAt = file.sentAt,
            sentLog = NOT_TAKEN,
            rules = Engine.RULES_NUMBER,
            sentAgain = sentAgain || otherChecksum,
            tooBig = false,
        )
    }
    ask(last.link.relay) { put(box.name, file.bytes) }
    change<Sending> { copy(sentLog = file.log) }
}

private suspend fun SharingWork.lookForReceipt(box: Box) {
    val link = (state.pairing as Sending).link
    val file = ask(link.relay) { get(box.name, tag = null) } as? Fetched.File ?: return
    when (val opened = open(file.bytes, box)) {
        is Opened.Over -> {
            ask(link.relay) { delete(link.calendarBox) }
            change<Sending> { copy(stoppedThere = true) }
            forgetKey()
        }

        else -> {
            val receipt = opened.receipt()
            change<Sending> {
                val read = copy(receipt = receipt ?: this.receipt, receiptUnreadable = receipt == null)
                read.copy(sentAgain = sentAgain && !read.matched)
            }
        }
    }
}

/** Leaves her key for his phone, if that is still to be done. When someone else's is there, this sharing is over. */
internal suspend fun SharingWork.answerTaken(): Boolean {
    val (link, answer) = state.pairing as Sending
    if (answer == null) return true
    val key = base64Url.decode(answer.publicKey)
    val taken =
        ask(link.relay) {
            // Her own key in the box: an earlier try got through, and only its answer was lost.
            putPairing(answer.box, key) ||
                (pairing(answer.box) ?: throw RelayUnreachable(refused = false)).contentEquals(key)
        }
    if (taken) {
        update {
            val sharing = pairing as Sending
            val ended = endedNotes(sharing.earlier)
            copy(pairing = sharing.copy(answer = null, earlier = null), waitingNotes = waitingNotes + ended)
        }
    } else {
        ask(link.relay) { delete(link.calendarBox) }
        update { copy(pairing = (pairing as Sending).earlier) }
        if (!on) forgetKey()
    }
    return taken
}

/** For this sharing and each it was to end, but for one that he stopped. */
internal fun SharingWork.endedNotes(sharing: Sending?): List<WaitingNote> =
    generateSequence(sharing) { it.earlier }
        .filterNot { it.stoppedThere }
        .map { it.link.waitingNote(it.link.calendarBox, Note.ENDED) }
        .toList()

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
    val records = store.currentCalendar()
    val sentAt = now()
    return inBackground {
        val text = RecordsFile.write(records, LocalStore.SYNC_FORMAT_VERSION)
        val file = CalendarFile(number, sentAt, Engine.RULES_NUMBER, text)
        val bytes = SealedFile.seal(recordJson.encodeToString(file), box, crypto)
        SealedCalendar(bytes, checksum(records, crypto), sentAt, log)
    }
}
