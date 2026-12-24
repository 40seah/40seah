package app.fortyseah.data.sync

import app.fortyseah.data.KeyPair
import app.fortyseah.data.LocalStore
import app.fortyseah.data.PhoneCrypto
import kotlinx.coroutines.Dispatchers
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
    store: LocalStore,
    phone: SharingPhone,
    clock: Clock,
    arrived: () -> Unit = {},
    removed: () -> Unit = {},
) {
    /** One at a time: whoever holds it finds the pairing after a request as it was before. */
    private val turn = Mutex()
    private val work = SharingWork(store, phone, clock, arrived, removed)
    private val state get() = work.state

    private suspend fun <T> inTurn(step: suspend SharingWork.() -> T): T = turn.withLock { work.step() }

    val on: Boolean get() = work.on

    val endedThere: Boolean get() = state.endedThere

    fun sawEnded() = work.update { copy(endedThere = false) }

    /** The server in use, or to be used; "" is the standard one. */
    val server: String get() = state.pairing?.link?.relay ?: state.server

    /** How often the phone that shows the calendar checks for a new one, on either phone; set only on that one. */
    var every: Duration
        get() = ((state.pairing as? Sending)?.receipt?.everyMinutes ?: state.everyMinutes).minutes
        set(value) {
            work.update { copy(everyMinutes = value.inWholeMinutes.toInt()) }
            work.change<Showing> { copy(receiptSeen = null) }
        }

    fun status(): SharingStatus = state.status(work.store.changeLog.size(), work.now())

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
            "Notes waiting: ${state.waitingNotes.size}",
            state.lastFailure?.let { "Last failure: $it" },
        )
    }

    /** Sends her calendar to the phone whose code was [scanned]. */
    suspend fun share(scanned: String): ShareResult = inTurn { share(scanned) }

    /** A code for her phone to scan. Throws [RelayUnreachable] with no connection, as his phone could not go on. */
    suspend fun newCode(): ShownCode = work.newCode()

    /** One look for the answer to [code], and then for the calendar, which takes the place of this phone's own. */
    suspend fun lookForCalendar(code: ShownCode): ShowResult = inTurn { lookForCalendar(code) }

    /**
     * Sends what waits, or on his phone asks for a new calendar; true when the calendar here changed. With [look], her
     * phone looks for his receipt even when it has nothing to send.
     */
    suspend fun sync(look: Boolean = true): Boolean =
        inTurn {
            store.cleanUpIfDue()
            if (!on && state.waitingNotes.isEmpty()) return@inTurn false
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

    /** Ends it from either phone. Hers forgets the key at once; his keeps the calendar until his note got through. */
    suspend fun stop() =
        inTurn {
            beginTry()
            when (val pairing = state.pairing) {
                is Sending -> {
                    update { copy(pairing = null, waitingNotes = waitingNotes + endedNotes(pairing)) }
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
        inTurn {
            if ((state.pairing as? Showing)?.stopping == true) remove(endedThere = false)
        }

    /** Tries [address] first, unless it is the standard server's; "" is that one too. */
    suspend fun useServer(address: String): Boolean =
        inTurn {
            check(!on) { "The server cannot change while sharing" }
            val chosen = if (address.isEmpty()) address else serverAddress(address) ?: return@inTurn false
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
                if (failure != null) return@inTurn false
            }
            update { copy(server = own) }
            true
        }
}
