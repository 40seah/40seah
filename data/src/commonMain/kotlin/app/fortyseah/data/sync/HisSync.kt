package app.fortyseah.data.sync

import app.fortyseah.data.ChangeRecord
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.recordJson
import app.fortyseah.engine.Engine
import app.fortyseah.engine.time.validOrNull

// Showing her calendar, on his phone.

internal suspend fun SharingWork.syncHis() {
    val shown = state.pairing as Showing
    if (shown.stopping) return leave()
    val opened =
        withKeys(shown.link) { keys ->
            attempt {
                askForCalendar(keys.calendar)
                if (on) sendReceipt(keys.receipt)
            }
        }
    // Without its key it still sees whether there is a file, so her stopping gets through in the end.
    if (!opened) {
        val failure =
            failureOf { if (ask(shown.link.relay) { has(shown.link.calendarBox) }) sawFile() else sawNoFile() }
        if (failure != null) change<Pairing> { tried(failed = failure) }
    }
}

private suspend fun SharingWork.askForCalendar(box: Box) {
    val shown = state.pairing as Showing
    when (val file = ask(shown.link.relay) { get(box.name, shown.tag) }) {
        Fetched.Same -> {
            sawFile()
        }

        Fetched.Missing -> {
            sawNoFile()
        }

        is Fetched.File -> {
            when (take(file, box, shown)) {
                Taken.SHOWN -> {}

                Taken.SAME -> {
                    sawFile { copy(tag = file.tag) }
                }

                Taken.OVER -> {
                    remove(endedThere = true)
                }

                // No tag is kept, so it is asked for again, by an updated app too.
                Taken.NEWER, Taken.NOT_HERS -> {
                    sawFile { copy(unreadable = true) }
                }

                Taken.OLDER -> {
                    sawFile()
                    throw RelayUnreachable(refused = false, IllegalStateException("an older file"))
                }
            }
        }
    }
}

internal enum class Taken { SHOWN, SAME, OLDER, OVER, NEWER, NOT_HERS }

/** Shows the calendar in [file] in place of this phone's, when it is newer than what is [shown]. */
internal suspend fun SharingWork.take(
    file: Fetched.File,
    box: Box,
    shown: Showing,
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
}

private fun SharingWork.replaced(
    calendar: HerCalendar,
    shown: Showing,
): Boolean {
    val first = !on
    try {
        store.replaceCalendar(calendar.records, calendar.syncFormatVersion) {
            update { copy(pairing = shown, endedThere = false) }
            if (first) arrived()
        }
        return true
    } catch (e: IllegalStateException) {
        return false
    } catch (e: IllegalArgumentException) {
        return false
    }
}

private fun SharingWork.sawFile(also: Showing.() -> Showing = { this }) =
    change<Showing> { copy(noFileDays = null, noFileCounted = null, unreadable = false).also() }

/** Counts at most one day a day, by checks that the relay answered, so a wrong clock or no connection adds none. */
private suspend fun SharingWork.sawNoFile() {
    val now = now()
    change<Showing> {
        val since = noFileCounted
        when {
            noFileDays == null || since == null -> copy(noFileDays = 0, noFileCounted = now)
            since > now -> copy(noFileCounted = now)
            now - since >= DAY -> copy(noFileDays = noFileDays + 1, noFileCounted = now)
            else -> this
        }.copy(unreadable = false)
    }
    val shown = state.pairing as Showing
    if ((shown.noFileDays ?: 0) < DAYS_WITHOUT_FILE) return
    remove(endedThere = true, shown.link.waitingNote(shown.link.receiptBox, Note.STOPPED))
    sendNotes()
}

/** Tells her phone what is shown here: at once, and again when the relay has lost it, which is asked once a day. */
internal suspend fun SharingWork.sendReceipt(box: Box) {
    val shown = state.pairing as Showing
    val before = shown.receipt?.let { open(base64Url.decode(it), box).receipt() }
    val receipt =
        Receipt(
            shown.number,
            // Over the records read back, so that it tells what this phone really holds.
            checksum = before?.checksum ?: store.currentCalendar().let { inBackground { checksum(it, crypto) } },
            takenAt = before?.takenAt ?: now(),
            Engine.RULES_NUMBER,
            state.everyMinutes,
        )
    if (receipt != before) {
        val sealed = inBackground { SealedFile.seal(recordJson.encodeToString(receipt), box, crypto) }
        change<Showing> { copy(receipt = base64Url.encode(sealed), receiptSeen = null) }
    }
    val kept = state.pairing as Showing
    val seen = kept.receiptSeen
    val now = now()
    if (seen != null && now - seen in 0..<DAY) return
    val sealed = base64Url.decode(checkNotNull(kept.receipt))
    ask(kept.link.relay) { if (seen == null || !has(box.name)) put(box.name, sealed) }
    change<Showing> { copy(receiptSeen = now) }
}

internal suspend fun SharingWork.leave() {
    val link = (state.pairing as Showing).link
    attempt {
        ask(link.relay) { leaveNote(link.receiptBox, link.note) }
        remove(endedThere = false)
    }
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
