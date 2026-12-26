package app.fortyseah.data.sync

import app.fortyseah.data.LocalStore
import app.fortyseah.data.PhoneCrypto
import app.fortyseah.data.recordJson
import app.fortyseah.engine.time.validOrNull
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

/**
 * What pairing, syncing and stopping on either phone are made of: the [state], the relay, the keys, and what became of a
 * try. Only [Sharing] calls the steps built on it, one at a time.
 */
internal class SharingWork(
    val store: LocalStore,
    val phone: SharingPhone,
    val clock: Clock,
    val arrived: () -> Unit,
    val removed: () -> Unit,
) {
    val crypto get() = phone.crypto
    val state get() = store.shareState
    val on: Boolean get() = state.pairing != null

    /** Where her first file is on its way to, before that sharing is saved. */
    var beginning: Link? = null

    /** What went wrong on a phone too full to save even that; until a try ends otherwise, or the app closes. */
    private var unsaved: String? = null

    /** The last try's time on a phone too full to save it, which is no failure of the try. */
    private var unsavedTry: LastTry? = null

    /** The [state] for the pages: with what could not be saved. */
    val shownState: ShareState
        get() {
            val timed = state.copy(lastTry = unsavedTry ?: state.lastTry)
            val kind = unsaved ?: return timed
            return timed.copy(pairing = state.pairing?.tried(failed = Failure.PHONE), lastFailure = kind)
        }

    /** Whether this turn asked the relay anything about the sharing there is. */
    var asked = false

    /** Runs [step], and keeps when it was if it asked the relay anything, until all is sent after a stop. */
    suspend fun <T> timed(step: suspend SharingWork.() -> T): T {
        asked = false
        return step().also { keepTime() }
    }

    private fun keepTime() {
        val (pairing, notes) = shownState
        val last =
            when {
                pairing == null && notes.all { it.left != null } -> null
                asked -> LastTry(now(), went = pairing != null && pairing.failed == null)
                else -> shownState.lastTry
            }
        unsavedTry =
            try {
                update { copy(lastTry = last) }
                null
            } catch (_: Exception) {
                last
            }
    }

    /** One note that fails keeps back neither the next nor the sync. */
    suspend fun sendNotes() =
        state.waitingNotes.forEach { waiting ->
            // What was given up lands sooner than this, if at all.
            if (waiting.left != null && now() - waiting.left in 0..<HOUR) return@forEach
            var next: WaitingNote? = waiting
            failureOf {
                ask(waiting.relay) {
                    if (waiting.left != null && holds(waiting)) {
                        next = null
                    } else {
                        next = waiting.copy(left = null)
                        leaveNote(waiting.box, waiting.note)
                        next = waiting.copy(left = now())
                    }
                }
            }
            val waited = waiting.waited.withTry(now())
            val kept = next?.copy(waited = waited)?.takeIf { waited.days < NOTE_WAITS }
            update { copy(waitingNotes = waitingNotes.mapNotNull { if (it == waiting) kept else it }) }
        }

    private suspend fun Relay.holds(waiting: WaitingNote) =
        (get(waiting.box, tag = null) as? Fetched.File)?.bytes.contentEquals(base64Url.decode(waiting.note))

    /** In a new box, the last that a full relay forgets. */
    suspend fun Relay.leaveNote(
        box: String,
        note: String,
    ) {
        delete(box)
        put(box, base64Url.decode(note))
    }

    fun Link.waitingNote(
        box: String,
        kind: Note,
    ) = WaitingNote(relay, box, note, kind, CountedDays(counted = now()))

    fun Link.endedNote() = waitingNote(calendarBox, Note.ENDED)

    /** Runs [use] with the pairing's keys, wiped after it; false when the key store does not give the root now. */
    suspend fun withKeys(
        link: Link,
        use: suspend (ShareKeys) -> Unit,
    ): Boolean =
        wiping { secrets ->
            val keys =
                try {
                    inBackground {
                        phone.lock
                            .unlock(base64Url.decode(link.lockedRoot))
                            ?.let { secrets.keep(shareKeys(crypto, secrets.keep(it))) }
                    }
                } catch (e: KeyLockBusy) {
                    val failure = keep(e)
                    change<Pairing> { tried(failure, keyBusy = keyBusy.withTry(now())) }
                    return@wiping false
                }
            change<Pairing> { tried(failed.takeIf { keys != null }, keyLost = keys == null, keyBusy = null) }
            if (keys == null) update { copy(lastFailure = "key lost") } else use(keys)
            keys != null
        }

    /** A key that stays behind opens nothing, and the next pairing deletes it. */
    suspend fun forgetKey() =
        try {
            inBackground { phone.lock.forget() }
        } catch (e: KeyLockBusy) {
            keep(e)
        }

    fun randomName(): String = base64Url.encode(crypto.random(PhoneCrypto.KEY))

    suspend fun open(
        bytes: ByteArray,
        box: Box,
    ): Opened = inBackground { SealedFile.open(bytes, box, crypto) }

    fun Opened.receipt(): Receipt? =
        (this as? Opened.Content)?.let { validOrNull { recordJson.decodeFromString<Receipt>(it.text) } }

    /** Whether [work] went well. The status says so if not. */
    suspend fun attempt(work: suspend () -> Unit): Boolean = failureOf(work).also(::ended) == null

    /** For a try that has an [attempt] in it: whatever goes wrong around that is a failed try too. */
    suspend fun orFailed(work: suspend () -> Unit) {
        failureOf(work)?.let(::ended)
    }

    /** What went wrong in [work], if anything did; only that it was cancelled is thrown. */
    suspend fun failureOf(work: suspend () -> Unit): Failure? =
        try {
            work()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            keep(e)
        }

    fun beginTry() = record { copy(lastFailure = null) }

    /** For the status: this pairing's last try ended with [failure], or went well. */
    fun ended(failure: Failure?) {
        val kind = unsaved.takeIf { failure != null }
        unsaved = null
        record { copy(pairing = pairing?.tried(failed = failure), lastFailure = kind ?: lastFailure) }
    }

    /** Keeps the kind of [e] for a problem report. */
    fun keep(e: Exception): Failure {
        record { copy(lastFailure = kindOf(e)) }
        return when {
            e !is RelayUnreachable -> Failure.PHONE
            e.refused -> Failure.REFUSED
            else -> Failure.NO_ANSWER
        }
    }

    /** Never the message of an error that is not our own: a key store or a database writes what it likes there. */
    private fun kindOf(e: Exception): String =
        if (e is RelayUnreachable) {
            e.cause?.message ?: "no connection"
        } else {
            val root = generateSequence<Throwable>(e) { it.cause }.last()
            listOfNotNull(root::class.simpleName, (e as? KeyLockBusy)?.code).joinToString(" ")
        }

    /** [update] for what became of a try, which a full phone may not be able to save. */
    private fun record(change: ShareState.() -> ShareState) =
        try {
            update(change)
        } catch (e: Exception) {
            unsaved = kindOf(e)
        }

    suspend fun <T> ask(
        relay: String,
        request: suspend Relay.() -> T,
    ): T {
        asked = true
        return request(relay, request)
    }

    /** [ask], for what is no try of this turn. */
    suspend fun <T> request(
        relay: String,
        request: suspend Relay.() -> T,
    ): T = inBackground { phone.relay(relay.ifEmpty { STANDARD_RELAY }).request() }

    suspend fun <T> inBackground(work: suspend () -> T): T = withContext(phone.background) { work() }

    /** Always from the state as it is now, never from one read before a request. */
    fun update(change: ShareState.() -> ShareState) {
        val changed = state.change()
        if (changed != state) store.shareState = changed
    }

    inline fun <reified P : Pairing> change(crossinline change: P.() -> Pairing) =
        update { (pairing as? P)?.let { copy(pairing = it.change()) } ?: this }

    fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        const val NOTE_WAITS = 30
        val HOUR = 1.hours.inWholeMilliseconds
    }
}
