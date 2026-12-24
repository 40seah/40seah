package app.fortyseah.data.sync

import app.fortyseah.data.ChangeRecord
import app.fortyseah.data.KeyPair
import app.fortyseah.data.LocalStore
import app.fortyseah.data.NewerDataException
import app.fortyseah.data.PhoneCrypto
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.recordJson
import app.fortyseah.engine.Engine
import app.fortyseah.engine.time.validOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What sharing takes from the phone. Crypto, the key store and the network run in [background]. */
class SharingPhone(
    val crypto: PhoneCrypto,
    val lock: KeyLock,
    val relay: (String) -> Relay = ::httpRelay,
    val background: CoroutineContext = Dispatchers.Default,
)

/** This phone's, or null on the desktop, where sharing is not offered. */
expect fun sharingPhone(): SharingPhone?

/** The code on his screen, to be hidden at [until]. Its private key is only here, and gone once the code was used. */
class ShownCode internal constructor(
    val text: String,
    val until: Instant,
    internal val relay: String,
    internal val keys: KeyPair,
) {
    internal var used = false
        private set

    internal fun useUp() {
        used = true
        keys.privateKey.fill(0)
    }
}

enum class ShareResult {
    SHARED,

    /** Sharing, but whether the other phone's code took her answer is not known yet. */
    WAITING,
    NOT_A_CODE,
    UPDATE_BOTH,
    OTHER_SERVER,
    SOMEONE_ANSWERED,
    NO_CONNECTION,
    SERVER_BUSY,
    TOO_BIG,

    /** The phone's key store failed. */
    PHONE_FAILED,
}

enum class ShowResult {
    NOTHING_YET,
    SHOWN,
    SOMEONE_ANSWERED,
    UPDATE_THIS,

    /** The phone's key store failed. The code can still be used. */
    PHONE_FAILED,
}

/**
 * Shares this phone's calendar with one other phone, or shows another's. Call it on the main thread, as the [store].
 * [arrived] and [removed] run in the transaction in which another phone's calendar first comes, and goes.
 */
class Sharing(
    private val store: LocalStore,
    private val phone: SharingPhone,
    private val clock: Clock,
    private val arrived: () -> Unit = {},
    private val removed: () -> Unit = {},
) {
    /** One at a time: whoever holds it finds the pairing after a request as it was before. */
    private val turn = Mutex()

    private val crypto get() = phone.crypto
    private val state get() = store.shareState

    val on: Boolean get() = state.pairing != null

    val endedThere: Boolean get() = state.endedThere

    fun sawEnded() = update { copy(endedThere = false) }

    /** The server in use, or to be used; "" is the standard one. */
    val server: String get() = state.pairing?.link?.relay ?: state.server

    /** How often the phone that shows the calendar checks for a new one, on either phone; set only on that one. */
    var every: Duration
        get() = ((state.pairing as? Sending)?.receipt?.everyMinutes ?: state.everyMinutes).minutes
        set(value) {
            update { copy(everyMinutes = value.inWholeMinutes.toInt()) }
            change<Showing> { copy(receiptSeen = null) }
        }

    fun status(): SharingStatus = state.status(store.changeLog.size(), now())

    fun plan(): SyncPlan = state.plan(store.changeLog.size(), now())

    /** For a problem report: never a key, a box's name or an address. */
    fun reportLines(): List<String> {
        val status = status()
        val pairing = state.pairing
        return listOfNotNull(
            "Status: ${status.line}, ${if (status.dot) "dot" else "no dot"}",
            "Server: ${if (server.isEmpty()) "standard" else "own"}",
            (pairing as? Sending)?.let { "File ${it.number} sent ${it.sentAt.asTime()}" },
            (pairing as? Sending)?.receipt?.let { "File ${it.number} taken ${it.takenAt.asTime()}" },
            (pairing as? Showing)?.let { "File ${it.number} shown, sent ${it.sentAt.asTime()}" },
            (pairing as? Showing)?.receiptSeen?.let { "Receipt on the server ${it.asTime()}" },
            "Notes waiting: ${state.waitingNotes.size}",
            state.lastFailure?.let { "Last failure: $it" },
        )
    }

    /** Sends her calendar to the phone whose code was [scanned]. */
    suspend fun share(scanned: String): ShareResult =
        turn.withLock {
            store.checkCanEdit()
            val code =
                try {
                    ShareCode.decode(scanned) ?: return ShareResult.NOT_A_CODE
                } catch (e: NewerDataException) {
                    return ShareResult.UPDATE_BOTH
                }
            if (state.server.isNotEmpty() && state.server != code.relay) return ShareResult.OTHER_SERVER
            val mine = inBackground { crypto.newKeyPair() }
            val agreed =
                try {
                    agree(mine, code.publicKey) ?: return ShareResult.NOT_A_CODE
                } finally {
                    mine.privateKey.fill(0)
                }
            beginTry()
            try {
                withNewLink(code.relay, agreed, code.publicKey, mine.publicKey, Note.ENDED) { link, keys ->
                    val box = inBackground { pairingBox(crypto, code.publicKey) }
                    begin(link, keys, Answer(box, base64Url.encode(mine.publicKey)))
                }
            } catch (e: KeyLockBusy) {
                keep(e)
                ShareResult.PHONE_FAILED
            } catch (e: RelayUnreachable) {
                keep(e)
                if (e.refused) ShareResult.SERVER_BUSY else ShareResult.NO_CONNECTION
            }
        }

    private suspend fun begin(
        link: Link,
        keys: ShareKeys,
        answer: Answer,
    ): ShareResult {
        // On a phone where she ticked none, "none" is a setting of the phone, which the other would read as every one.
        store.settings.saveBedikahPlan(store.settings.bedikahPlan())
        val file = sealCalendar(number = 1, keys.calendar)
        if (file.tooBig) return ShareResult.TOO_BIG
        ask(link.relay) { put(link.calendarBox, file.bytes) }
        // Before the answer, so that his phone never shows her calendar while hers says that nothing is shared.
        update {
            val earlier = (pairing as? Sending)?.takeUnless { it.stoppedThere }
            val sending = Sending(link, answer, earlier, number = 1, file.checksum, file.sentAt, sentLog = file.log)
            copy(pairing = sending, endedThere = false)
        }
        var taken = false
        val sent = attempt { taken = answerTaken() }
        return when {
            !sent -> ShareResult.WAITING
            taken -> ShareResult.SHARED
            else -> ShareResult.SOMEONE_ANSWERED
        }
    }

    /** Leaves her key for his phone, if that is still to be done. When someone else's is there, this sharing is over. */
    private suspend fun answerTaken(): Boolean {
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
                val ended = sharing.earlier.endedNotes()
                copy(pairing = sharing.copy(answer = null, earlier = null), waitingNotes = waitingNotes + ended)
            }
        } else {
            ask(link.relay) { delete(link.calendarBox) }
            update { copy(pairing = (pairing as Sending).earlier) }
            if (!on) forgetKey()
        }
        return taken
    }

    /** A code for her phone to scan. Throws [RelayUnreachable] with no connection, as his phone could not go on. */
    suspend fun newCode(): ShownCode {
        check(!on) { "This phone shares already" }
        beginTry()
        val relay = state.server
        try {
            ask(relay) { has(randomName()) }
        } catch (e: RelayUnreachable) {
            keep(e)
            throw e
        }
        val keys = inBackground { crypto.newKeyPair() }
        return ShownCode(ShareCode(keys.publicKey, relay).encode(), clock.now() + CODE_SHOWN, relay, keys)
    }

    /** One look for the answer to [code], and then for the calendar, which takes the place of this phone's own. */
    suspend fun lookForCalendar(code: ShownCode): ShowResult =
        turn.withLock {
            if (code.used) return ShowResult.NOTHING_YET
            check(!on) { "This phone shares already" }
            beginTry()
            val result =
                try {
                    look(code)
                } catch (e: KeyLockBusy) {
                    keep(e)
                    ShowResult.PHONE_FAILED
                } catch (e: RelayUnreachable) {
                    keep(e)
                    ShowResult.NOTHING_YET
                }
            if (result != ShowResult.NOTHING_YET && result != ShowResult.PHONE_FAILED) code.useUp()
            if (result == ShowResult.UPDATE_THIS) sendNotes()
            result
        }

    private suspend fun look(code: ShownCode): ShowResult {
        val mine = code.keys.publicKey
        val hers = ask(code.relay) { pairing(pairingBox(crypto, mine)) } ?: return ShowResult.NOTHING_YET
        val agreed = agree(code.keys, hers) ?: return ShowResult.SOMEONE_ANSWERED
        return withNewLink(code.relay, agreed, mine, hers, Note.STOPPED) { link, keys ->
            val file = ask(link.relay) { get(link.calendarBox, tag = null) }
            val nothingYet = Showing(link, number = 0, tag = "", sentAt = 0, theirRules = 0)
            when (if (file is Fetched.File) take(file, keys.calendar, nothingYet) else Taken.NOT_HERS) {
                Taken.SHOWN -> {
                    attempt { sendReceipt(keys.receipt) }
                    ShowResult.SHOWN
                }

                // She stopped before he looked. His code runs out by itself.
                Taken.OVER -> {
                    ShowResult.NOTHING_YET
                }

                Taken.NEWER -> {
                    update { copy(waitingNotes = waitingNotes + link.waitingNote(link.receiptBox, Note.STOPPED)) }
                    ShowResult.UPDATE_THIS
                }

                Taken.NOT_HERS, Taken.SAME, Taken.OLDER -> {
                    ShowResult.SOMEONE_ANSWERED
                }
            }
        }
    }

    /**
     * Sends what waits, or on his phone asks for a new calendar; true when the calendar here changed. With [look], her
     * phone looks for his receipt even when it has nothing to send.
     */
    suspend fun sync(look: Boolean = true): Boolean =
        turn.withLock {
            store.cleanUpIfDue()
            if (!on && state.waitingNotes.isEmpty()) return false
            beginTry()
            sendNotes()
            val before = shownNumber
            when (state.pairing) {
                is Sending -> syncHers(look)
                is Showing -> syncHis()
                null -> Unit
            }
            shownNumber != before
        }

    private val shownNumber get() = (state.pairing as? Showing)?.number

    private suspend fun syncHers(look: Boolean) {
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

    private fun fileDue() = (state.pairing as Sending).fileDue(store.changeLog.size(), now())

    private suspend fun sendFile(box: Box) {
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

    private suspend fun lookForReceipt(box: Box) {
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

    private suspend fun syncHis() {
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

    private suspend fun askForCalendar(box: Box) {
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

    private enum class Taken { SHOWN, SAME, OLDER, OVER, NEWER, NOT_HERS }

    /** Shows the calendar in [file] in place of this phone's, when it is newer than what is [shown]. */
    private suspend fun take(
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

    private fun replaced(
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

    private fun sawFile(also: Showing.() -> Showing = { this }) =
        change<Showing> { copy(noFileDays = null, noFileCounted = null, unreadable = false).also() }

    /** Counts at most one day a day, by checks that the relay answered, so a wrong clock or no connection adds none. */
    private suspend fun sawNoFile() {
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
    private suspend fun sendReceipt(box: Box) {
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

    /** Ends it from either phone. Hers forgets the key at once; his keeps the calendar until his note got through. */
    suspend fun stop() =
        turn.withLock {
            beginTry()
            when (val pairing = state.pairing) {
                is Sending -> {
                    update { copy(pairing = null, waitingNotes = waitingNotes + pairing.endedNotes()) }
                    forgetKey()
                    sendNotes()
                }

                is Showing -> {
                    change<Showing> { copy(stopping = true) }
                    leave()
                }

                null -> {}
            }
        }

    /** His phone: ends the wait for a relay that may be gone for good. Her phone is not told. */
    suspend fun removeNow() =
        turn.withLock {
            if ((state.pairing as? Showing)?.stopping == true) remove(endedThere = false)
        }

    private suspend fun leave() {
        val link = (state.pairing as Showing).link
        attempt {
            ask(link.relay) { leaveNote(link.receiptBox, link.note) }
            remove(endedThere = false)
        }
    }

    /** Tries [address] first, unless it is the standard server's; "" is that one too. */
    suspend fun useServer(address: String): Boolean =
        turn.withLock {
            check(!on) { "The server cannot change while sharing" }
            val chosen = if (address.isEmpty()) address else serverAddress(address) ?: return false
            val own = chosen.takeUnless { it == STANDARD_RELAY }.orEmpty()
            if (own.isNotEmpty()) {
                beginTry()
                val failure =
                    failureOf {
                        ask(own) {
                            val name = randomName()
                            val written = crypto.random(PhoneCrypto.KEY)
                            put(name, written)
                            val read = get(name, tag = null) as? Fetched.File
                            if (!written.contentEquals(read?.bytes)) throw RelayUnreachable(refused = false)
                            delete(name)
                        }
                    }
                if (failure != null) return false
            }
            update { copy(server = own) }
            true
        }

    /** The calendar as it is now, sealed to be sent; [log] is the change log's size with it. */
    private class SealedCalendar(
        val bytes: ByteArray,
        val checksum: String,
        val sentAt: Long,
        val log: Long,
    ) {
        val tooBig get() = bytes.size > SealedFile.MAX_BYTES
    }

    private suspend fun sealCalendar(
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

    /** Removes her calendar from this phone. What the phone chose for sharing starts over, but for its server. */
    private suspend fun remove(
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

    /** One note that fails keeps back neither the next nor the sync. */
    private suspend fun sendNotes() =
        state.waitingNotes.forEach { waiting ->
            val failure = failureOf { ask(waiting.relay) { leaveNote(waiting.box, waiting.note) } }
            val now = now()
            update {
                copy(
                    waitingNotes =
                        waitingNotes.mapNotNull {
                            when {
                                it != waiting -> it

                                failure == null || now - it.since >= NOTE_WAITS -> null

                                // A clock set back does not make it wait longer.
                                else -> it.copy(since = minOf(it.since, now))
                            }
                        },
                )
            }
        }

    /** In a new box, the last that a full relay forgets. */
    private suspend fun Relay.leaveNote(
        box: String,
        note: String,
    ) {
        delete(box)
        put(box, base64Url.decode(note))
    }

    private fun Link.waitingNote(
        box: String,
        kind: Note,
    ) = WaitingNote(relay, box, note, kind, since = now())

    /** For this sharing and each it was to end, but for one that he stopped. */
    private fun Sending?.endedNotes(): List<WaitingNote> =
        generateSequence(this) { it.earlier }
            .filterNot { it.stoppedThere }
            .map { it.link.waitingNote(it.link.calendarBox, Note.ENDED) }
            .toList()

    /**
     * Runs [use] with what the two public keys give, wiped after it, and the link to keep. Throws [KeyLockBusy] when the
     * key store cannot lock the root, before [use] runs.
     */
    private suspend fun <T> withNewLink(
        relay: String,
        agreed: ByteArray,
        hisPublicKey: ByteArray,
        herPublicKey: ByteArray,
        mine: Note,
        use: suspend (Link, ShareKeys) -> T,
    ): T {
        // The iPhone keeps the key of an app that was deleted.
        val leftOver = (state.pairing as? Sending)?.stoppedThere ?: true
        var made: ShareKeys? = null
        try {
            val link =
                inBackground {
                    val root = shareRoot(crypto, agreed, hisPublicKey, herPublicKey)
                    try {
                        val keys = shareKeys(crypto, root).also { made = it }
                        if (leftOver) phone.lock.forget()
                        val noteBox = if (mine == Note.ENDED) keys.calendar else keys.receipt
                        Link(
                            relay,
                            base64Url.encode(phone.lock.lock(root)),
                            keys.calendar.name,
                            keys.receipt.name,
                            base64Url.encode(SealedFile.seal(mine, noteBox, crypto)),
                        )
                    } finally {
                        root.fill(0)
                        agreed.fill(0)
                    }
                }
            return use(link, checkNotNull(made))
        } finally {
            made?.wipe()
        }
    }

    /** Runs [use] with the pairing's keys, wiped after it; false when the key store does not give the root now. */
    private suspend fun withKeys(
        link: Link,
        use: suspend (ShareKeys) -> Unit,
    ): Boolean {
        // Set inside, so that they are wiped also when this is cancelled on the way back.
        var opened: ShareKeys? = null
        try {
            inBackground {
                phone.lock.unlock(base64Url.decode(link.lockedRoot))?.let { root ->
                    opened = shareKeys(crypto, root)
                    root.fill(0)
                }
            }
            val keys = opened
            change<Pairing> { tried(keyLost = keys == null, busySince = null) }
            if (keys == null) update { copy(lastFailure = "key lost") } else use(keys)
            return keys != null
        } catch (e: KeyLockBusy) {
            keep(e)
            val now = now()
            change<Pairing> { tried(Failure.NO_ANSWER, busySince = busySince?.takeIf { it <= now } ?: now) }
            return false
        } finally {
            opened?.wipe()
        }
    }

    /** A key that stays behind opens nothing, and the next pairing deletes it. */
    private suspend fun forgetKey() =
        try {
            inBackground { phone.lock.forget() }
        } catch (e: KeyLockBusy) {
            keep(e)
        }

    private suspend fun agree(
        mine: KeyPair,
        theirs: ByteArray,
    ): ByteArray? = inBackground { crypto.agree(mine.privateKey, theirs) }

    private fun randomName(): String = base64Url.encode(crypto.random(PhoneCrypto.KEY))

    private suspend fun open(
        bytes: ByteArray,
        box: Box,
    ): Opened = inBackground { SealedFile.open(bytes, box, crypto) }

    private fun Opened.receipt(): Receipt? =
        (this as? Opened.Content)?.let { validOrNull { recordJson.decodeFromString<Receipt>(it.text) } }

    /** Whether [work] got through to the relay. The status says so if not. */
    private suspend fun attempt(work: suspend () -> Unit): Boolean {
        val failure = failureOf(work)
        change<Pairing> { tried(failed = failure) }
        return failure == null
    }

    private suspend fun failureOf(work: suspend () -> Unit): Failure? =
        try {
            work()
            null
        } catch (e: RelayUnreachable) {
            keep(e)
            if (e.refused) Failure.REFUSED else Failure.NO_ANSWER
        }

    private fun beginTry() = update { copy(lastFailure = null) }

    /** Keeps why a try failed, for a problem report: only its kind. */
    private fun keep(e: Exception) {
        val kind =
            if (e is RelayUnreachable) {
                e.cause?.message ?: "no connection"
            } else {
                // The key store's own error.
                generateSequence<Throwable>(e) { it.cause }.last().toString()
            }
        update { copy(lastFailure = kind) }
    }

    private suspend fun <T> ask(
        relay: String,
        request: suspend Relay.() -> T,
    ): T = inBackground { phone.relay(relay.ifEmpty { STANDARD_RELAY }).request() }

    private suspend fun <T> inBackground(work: suspend () -> T): T = withContext(phone.background) { work() }

    /** Always from the state as it is now, never from one read before a request. */
    private fun update(change: ShareState.() -> ShareState) {
        val changed = state.change()
        if (changed != state) store.shareState = changed
    }

    private inline fun <reified P : Pairing> change(crossinline change: P.() -> Pairing) =
        update { (pairing as? P)?.let { copy(pairing = it.change()) } ?: this }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        val CODE_SHOWN = 5.minutes
        const val DAYS_WITHOUT_FILE = 30
        val NOTE_WAITS = 30.days.inWholeMilliseconds
    }
}
