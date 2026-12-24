package app.fortyseah.data.sync

import app.fortyseah.data.LocalStore
import app.fortyseah.data.PhoneCrypto
import app.fortyseah.data.recordJson
import app.fortyseah.engine.time.validOrNull
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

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

    /** One note that fails keeps back neither the next nor the sync. */
    suspend fun sendNotes() =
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
    ) = WaitingNote(relay, box, note, kind, since = now())

    /** Runs [use] with the pairing's keys, wiped after it; false when the key store does not give the root now. */
    suspend fun withKeys(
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

    /** Whether [work] got through to the relay. The status says so if not. */
    suspend fun attempt(work: suspend () -> Unit): Boolean {
        val failure = failureOf(work)
        change<Pairing> { tried(failed = failure) }
        return failure == null
    }

    suspend fun failureOf(work: suspend () -> Unit): Failure? =
        try {
            work()
            null
        } catch (e: RelayUnreachable) {
            keep(e)
            if (e.refused) Failure.REFUSED else Failure.NO_ANSWER
        }

    fun beginTry() = update { copy(lastFailure = null) }

    /** Keeps why a try failed, for a problem report: only its kind. */
    fun keep(e: Exception) {
        val kind =
            if (e is RelayUnreachable) {
                e.cause?.message ?: "no connection"
            } else {
                // The key store's own error.
                generateSequence<Throwable>(e) { it.cause }.last().toString()
            }
        update { copy(lastFailure = kind) }
    }

    suspend fun <T> ask(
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
        val NOTE_WAITS = 30.days.inWholeMilliseconds
    }
}
