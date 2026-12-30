package app.fortyseah.data.sync

import app.fortyseah.data.KeyPair
import app.fortyseah.data.LocalStore
import app.fortyseah.data.PhoneCrypto
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlin.time.Duration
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

/** The code on his screen, to be hidden at [until]. Its private key is only here. */
class ShownCode internal constructor(
    val text: String,
    val until: Instant,
    internal val relay: String,
    internal val keys: KeyPair,
) {
    /** What came of it; null while it can still be used. */
    internal var outcome: ShowResult? = null
        private set

    /** Wipes its private key. For when he leaves the page, or a new code takes its place. */
    fun forget() {
        settled(ShowResult.NOTHING_YET)
    }

    /** The first [result] stays. */
    internal fun settled(result: ShowResult): ShowResult {
        keys.privateKey.fill(0)
        return outcome ?: result.also { outcome = it }
    }
}

enum class ShareResult {
    SHARED,

    /** Sharing, but whether the other phone's code took her answer is not known yet. */
    WAITING,
    NOT_A_CODE,
    UPDATE_THIS,
    OTHER_SERVER,
    SOMEONE_ANSWERED,

    /** She stopped before it was done. The page has nothing to say of it. */
    STOPPED,
    NO_CONNECTION,
    SERVER_BUSY,
    TOO_BIG,

    /** The phone itself failed: it is full, or its key store cannot answer. */
    PHONE_FAILED,
}

enum class ShowResult {
    NOTHING_YET,
    SHOWN,
    SOMEONE_ANSWERED,
    UPDATE_THIS,

    /** The phone itself failed: it is full, or its key store cannot answer. The code can still be used. */
    PHONE_FAILED,
}

/**
 * Shares this phone's calendar with one other phone, or shows another's. Call it on the main thread, as the [store].
 * [arrived] and [removed] run in the transaction in which another phone's calendar first comes, and goes.
 */
class Sharing(
    store: LocalStore,
    phone: SharingPhone,
    clock: Clock,
    arrived: () -> Unit = {},
    removed: () -> Unit = {},
) {
    /** One at a time. Only [stop] saves something out of turn, so after a request the pairing may have ended. */
    private val turn = Mutex()
    private val work = SharingWork(store, phone, clock, arrived, removed)
    private val state get() = work.state

    /** Her shares that are not done, which a [stop] ends wherever they are. */
    private val shares = mutableSetOf<Job>()

    private suspend fun <T> inTurn(step: suspend SharingWork.() -> T): T = turn.withLock { work.timed(step) }

    /** [step] in its turn, as a try that says itself when it went well. True when anything is other than before. */
    private suspend fun tryInTurn(step: suspend SharingWork.() -> Unit): Boolean =
        inTurn {
            val before = shownState
            failureOf { step() }?.let(::ended)
            shownState != before
        }

    val on: Boolean get() = work.on

    /** Whether the two phones share, and neither stopped. */
    val goesOn: Boolean get() = state.pairing.goesOn

    /** Whether her answer to his code has yet to go, which it can only while the code shows. */
    val answering: Boolean get() = (state.pairing as? Sending)?.answer != null

    val endedThere: Boolean get() = state.endedThere

    fun sawEnded() = work.update { copy(endedThere = false) }

    fun sawNotReceived() = work.update { copy(notReceived = false) }

    /** The server in use, or to be used; "" is the standard one. */
    val server: String get() = state.pairing?.link?.relay ?: state.server

    /** How often the phone that shows the calendar checks for a new one, on either phone; set only on that one. */
    var every: Duration
        get() = ((state.pairing as? Sending)?.receipt?.everyMinutes ?: state.everyMinutes).minutes
        set(value) {
            work.update {
                changing<Showing> { copy(receiptSeen = null) }.copy(everyMinutes = value.inWholeMinutes.toInt())
            }
        }

    fun status(): SharingStatus = work.shownState.status(work.store.changeLog.size(), work.now())

    fun plan(): SyncPlan = state.plan(work.store.changeLog.size(), work.now())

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
            "Notes waiting: ${state.waitingNotes.count { it.left == null }}",
            work.shownState.lastFailure?.let { "Last failure: $it" },
        )
    }

    /** Sends her calendar to the phone whose code was [scanned]. */
    suspend fun share(scanned: String): ShareResult {
        var result = ShareResult.STOPPED
        val share =
            coroutineScope {
                launch(start = CoroutineStart.UNDISPATCHED) { result = inTurn { share(scanned) } }.also { share ->
                    shares += share
                    share.invokeOnCompletion { shares -= share }
                }
            }
        // A request that failed just as she stopped still gives a result of its own.
        return if (share.isCancelled) ShareResult.STOPPED else result
    }

    /** A code for her phone to scan. Throws [RelayUnreachable] with no connection, as his phone could not go on. */
    suspend fun newCode(): ShownCode = work.newCode()

    /** One look for the answer to [code], and then for the calendar, which takes the place of this phone's own. */
    suspend fun lookForCalendar(code: ShownCode): ShowResult = inTurn { lookForCalendar(code) }

    /**
     * Sends what waits, or on his phone asks for a new calendar. With [look], her phone looks for his receipt even when it
     * has nothing to send. [status] says if it failed. True when anything is other than before, the calendar here too.
     */
    suspend fun sync(look: Boolean = true): Boolean = tryInTurn { syncNow(look) }

    private suspend fun SharingWork.syncNow(look: Boolean) {
        store.cleanUpIfDue()
        if (!on) {
            if (state.waitingNotes.isEmpty()) return
            forgetKey()
        }
        beginTry()
        sendNotes()
        when (state.pairing) {
            is Sending -> syncHers(look)
            is Showing -> syncHis()
            null -> ended(failure = null)
        }
    }

    /**
     * Ends it from either phone, at once: the next [sync] does what is left if this is cancelled. If the phone cannot
     * save that, nothing ended: [on] stays as it was, and a [share] under way goes on and gives its own result, not STOPPED.
     */
    suspend fun stop() {
        if (work.attempt { work.end() } != null) return
        // Whatever a share was waiting for, it never goes on to save anything.
        shares.toList().forEach { it.cancel() }
        work.beginning = null
        tryInTurn { syncNow(look = false) }
    }

    private fun SharingWork.end() =
        update {
            when (pairing) {
                is Showing -> {
                    copy(pairing = pairing.copy(stopping = true))
                }

                is Sending? -> {
                    copy(
                        pairing = null,
                        waitingNotes = waitingNotes + endedNotes(pairing) + beginningNote(),
                        notReceived = false,
                    )
                }
            }
        }

    /** His phone: ends the wait for a relay that may be gone for good. Her phone is not told. */
    suspend fun removeNow() {
        tryInTurn { if ((state.pairing as? Showing)?.stopping == true) remove(endedThere = false) }
    }

    /** Tries [address] first, unless it is the standard server's; "" is that one too. */
    suspend fun useServer(address: String): Boolean =
        inTurn {
            check(!on) { "The server cannot change while sharing" }
            val chosen = if (address.isEmpty()) address else serverAddress(address) ?: return@inTurn false
            val own = chosen.takeUnless { it == STANDARD_RELAY }.orEmpty()
            beginTry()
            attempt {
                if (own.isNotEmpty()) ask(own) { tryOut() }
                update { copy(server = own) }
            } == null
        }

    private suspend fun Relay.tryOut() {
        val name = work.randomName()
        val written = work.crypto.random(PhoneCrypto.KEY)
        put(name, written)
        val read = get(name, tag = null) as? Fetched.File
        if (!written.contentEquals(read?.bytes)) throw RelayUnreachable(refused = false)
        delete(name)
    }
}
