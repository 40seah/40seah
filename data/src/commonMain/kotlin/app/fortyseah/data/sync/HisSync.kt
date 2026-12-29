package app.fortyseah.data.sync

import app.fortyseah.data.RecordsFile
import app.fortyseah.data.TIMES
import app.fortyseah.engine.Engine
import app.fortyseah.store.ChangeRecord
import app.fortyseah.store.recordJson
import app.fortyseah.zmanim.validOrNull
import kotlin.time.Duration.Companion.days

// Showing her calendar, on his phone.

/** What his phone shows, unless he stopped, which a request that was running then finds out by this. */
private val SharingWork.his get() = (state.pairing as? Showing)?.takeUnless { it.stopping }

internal suspend fun SharingWork.syncHis() {
    val link = his?.link ?: return leave()
    val opened =
        withKeys(link) { keys ->
            askForCalendar(keys.calendar)
            ended(failure = null)
            // A receipt that does not get through stays due, but what he sees is up to date.
            failureOf { sendReceipt(keys.receipt) }
        }
    if (opened) return
    // Without its key it still sees whether there is a file, so her stopping gets through in the end. That is no
    // success to say: a busy key store stays a failed try.
    if (ask(link.relay) { has(link.calendarBox) }) sawSameFile() else sawNoFile()
}

private suspend fun SharingWork.askForCalendar(box: Box) {
    val shown = state.pairing as Showing
    when (val file = ask(shown.link.relay) { get(box.name, shown.tag) }) {
        Fetched.Same -> {
            sawSameFile { copy(nothingNew = true) }
        }

        Fetched.Missing -> {
            sawNoFile()
        }

        is Fetched.File -> {
            when (take(file, box, shown) { his != null }) {
                Taken.SHOWN, Taken.UNWANTED -> {}

                Taken.SAME -> {
                    sawSameFile { copy(tag = file.tag, nothingNew = true) }
                }

                Taken.OVER -> {
                    remove(endedThere = true)
                }

                // No tag is kept, so it is asked for again, by an updated app too. The days without a file neither go
                // on nor begin again: it may be a newer app of hers, or rubbish that hides that she stopped.
                Taken.NEWER, Taken.NOT_HERS -> {
                    change<Showing> { copy(unreadable = true) }
                }

                Taken.OLDER -> {
                    sawSameFile()
                    throw RelayUnreachable(refused = false, IllegalStateException("an older file"))
                }
            }
        }
    }
}

internal enum class Taken { SHOWN, SAME, OLDER, OVER, NEWER, NOT_HERS, UNWANTED }

/** Shows the calendar in [file] in place of this phone's, when it is newer than what is [shown] and still [wanted]. */
internal suspend fun SharingWork.take(
    file: Fetched.File,
    box: Box,
    shown: Showing,
    wanted: () -> Boolean,
): Taken {
    val text =
        when (val opened = open(file.bytes, box)) {
            is Opened.Over -> return Taken.OVER
            Opened.Newer -> return Taken.NEWER
            Opened.Unreadable -> return Taken.NOT_HERS
            is Opened.Content -> opened.text
        }
    val calendar = inBackground { validOrNull { HerCalendar(recordJson.decodeFromString(text)) } }
    if (calendar == null) return Taken.NEWER
    val new = calendar.file.run { Showing(shown.link, number, file.tag, sentAt, rules) }
    return when {
        new.number < shown.number -> Taken.OLDER

        new.number == shown.number -> Taken.SAME

        // He stopped, or left the page of his code, while it came.
        !wanted() -> Taken.UNWANTED

        replaced(calendar, new) -> Taken.SHOWN

        else -> Taken.NEWER
    }
}

private class HerCalendar(
    val file: CalendarFile,
) {
    private val read = RecordsFile.read(file.records)
    val syncFormatVersion: Int = read.first
    val records: List<ChangeRecord> = read.second

    init {
        require(file.sentAt in TIMES)
    }
}

private fun SharingWork.replaced(
    calendar: HerCalendar,
    shown: Showing,
): Boolean {
    val first = !on
    val nothingNew = calendar.records == store.changeLog.current()
    var read = false
    try {
        store.replaceCalendar(calendar.records, calendar.syncFormatVersion) {
            read = true
            // With its time, as the app may be closed before the turn ends.
            val came = LastTry(now(), went = true)
            update {
                copy(
                    pairing = shown.copy(nothingNew = nothingNew),
                    endedThere = false,
                    lastTry = came,
                    notReceived = false,
                )
            }
            if (first) arrived()
        }
    } catch (e: RuntimeException) {
        // Only what the records themselves say is an app too old for them.
        if (read || !(e is IllegalStateException || e is IllegalArgumentException)) throw e
    }
    return read
}

/**
 * There is a file, but none newer than the one shown. Her phone sends one a week and a relay deletes each after 30 days,
 * so one that still has it after [FILE_LIVES] may be hiding that she stopped: that counts as no file.
 */
private suspend fun SharingWork.sawSameFile(also: Showing.() -> Showing = { this }) {
    if (now() - (state.pairing as Showing).sentAt > FILE_LIVES) sawNoFile() else sawFile(also)
}

private fun SharingWork.sawFile(also: Showing.() -> Showing = { this }) =
    change<Showing> { copy(noFile = null, unreadable = false).also() }

/** Only for a check that the relay answered: no connection counts no day. */
private suspend fun SharingWork.sawNoFile() {
    change<Showing> { copy(noFile = noFile.withTry(now()), unreadable = false) }
    val shown = state.pairing as Showing
    if (checkNotNull(shown.noFile).days < DAYS_WITHOUT_FILE) return
    remove(endedThere = true, shown.link.waitingNote(shown.link.receiptBox, Note.STOPPED))
    sendNotes()
}

/** Tells her phone what is shown here: at once, and again when the relay has lost it, which is asked once a day. */
internal suspend fun SharingWork.sendReceipt(box: Box) {
    val shown = his ?: return
    val before = shown.receipt?.let { open(base64Url.decode(it), box).receipt() }
    val receipt =
        Receipt(
            shown.number,
            // Over the records read back, so that it tells what this phone really holds.
            checksum = before?.checksum ?: store.changeLog.current().let { inBackground { checksum(it, crypto) } },
            takenAt = before?.takenAt ?: now(),
            Engine.RULES_NUMBER,
            state.everyMinutes,
        )
    if (receipt != before) {
        val sealed = inBackground { SealedFile.seal(recordJson.encodeToString(receipt), box, crypto) }
        change<Showing> { copy(receipt = base64Url.encode(sealed), receiptSeen = null) }
    }
    val kept = his ?: return
    val seen = kept.receiptSeen
    val now = now()
    if (seen != null && now - seen in 0..<DAY) return
    val sealed = base64Url.decode(checkNotNull(kept.receipt))
    ask(kept.link.relay) { if (seen == null || !has(box.name)) put(box.name, sealed) }
    // Unless he chose another time to check by while it was sent.
    if (state.everyMinutes == receipt.everyMinutes) change<Showing> { copy(receiptSeen = now) }
}

internal suspend fun SharingWork.leave() {
    val link = (state.pairing as Showing).link
    ask(link.relay) { leaveNote(link.receiptBox, link.note) }
    remove(endedThere = false, link.waitingNote(link.receiptBox, Note.STOPPED).copy(left = now()))
    ended(failure = null)
}

/** Removes her calendar from this phone. What the phone chose for sharing starts over, but for its server. */
internal suspend fun SharingWork.remove(
    endedThere: Boolean,
    note: WaitingNote? = null,
) {
    store.removeCalendar {
        update {
            copy(
                pairing = null,
                waitingNotes = waitingNotes + listOfNotNull(note),
                everyMinutes = ShareState().everyMinutes,
                endedThere = endedThere,
            )
        }
        removed()
    }
    forgetKey()
}

private const val DAYS_WITHOUT_FILE = 30

private val FILE_LIVES = 31.days.inWholeMilliseconds
