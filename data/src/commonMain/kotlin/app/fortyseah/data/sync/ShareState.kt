package app.fortyseah.data.sync

import app.fortyseah.engine.Engine
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What sharing keeps between runs. Here and below, bytes (a sealed note, the locked root) are base64url text, times are
 * epoch milliseconds, and a stored name never changes meaning once released.
 */
@Serializable
internal data class ShareState(
    val pairing: Pairing? = null,
    val waitingNotes: List<WaitingNote> = emptyList(),
    /** A relay of one's own; "" is the standard one. */
    val server: String = "",
    /** How often a phone that shows a calendar checks for a new one. */
    val everyMinutes: Int = 240,
    /** Welcome has yet to say that the other phone stopped. */
    val endedThere: Boolean = false,
    /** Its kind, for a problem report; never a name or a key. */
    val lastFailure: String? = null,
    /** Null when not sharing and no note that it ended still waits to go out. */
    val lastTry: LastTry? = null,
    /** She has yet to read that the other phone never got her calendar. */
    val notReceived: Boolean = false,
)

/** This state with its pairing changed, if that is a [P]. */
internal inline fun <reified P : Pairing> ShareState.changing(change: P.() -> Pairing): ShareState =
    (pairing as? P)?.let { copy(pairing = it.change()) } ?: this

/** When the relay was last asked anything, and whether that try [went] well. */
@Serializable
internal data class LastTry(
    val at: Long,
    val went: Boolean,
)

/** The one sharing a phone has: it sends its calendar, or shows another phone's. */
@Serializable
internal sealed interface Pairing {
    val link: Link

    /** Why the last try failed. */
    val failed: Failure?

    /** The phone's key no longer opens the root. Not final: the root is kept and tried again. */
    val keyLost: Boolean

    /** The days that the key store failed; null once it answers. */
    val keyBusy: CountedDays?
}

/**
 * Days counted by tries, at most one a day: a phone that is off counts none, and a wrong clock one at most. [counted] is
 * when the last was, or the first try.
 */
@Serializable
internal data class CountedDays(
    val days: Int = 0,
    val counted: Long,
)

/** With one more try at [now], or the first. */
internal fun CountedDays?.withTry(now: Long): CountedDays =
    when {
        this == null -> CountedDays(counted = now)
        counted > now -> copy(counted = now)
        now - counted >= DAY -> CountedDays(days + 1, now)
        else -> this
    }

/** This pairing with what its last try found, the same on both phones. */
internal fun Pairing.tried(
    failed: Failure? = this.failed,
    keyLost: Boolean = this.keyLost,
    keyBusy: CountedDays? = this.keyBusy,
): Pairing =
    when (this) {
        is Sending -> copy(failed = failed, keyLost = keyLost, keyBusy = keyBusy)
        is Showing -> copy(failed = failed, keyLost = keyLost, keyBusy = keyBusy)
    }

/** Why a try failed. */
@Serializable
enum class Failure {
    /** No answer of the relay came. */
    @SerialName("no-answer")
    NO_ANSWER,

    /** The relay refused, so it is not the connection. */
    @SerialName("refused")
    REFUSED,

    /** The phone itself: it is full, or its key store failed. */
    @SerialName("phone")
    PHONE,
}

/** What reaches the other phone, the same on both but for the [note]. */
@Serializable
internal data class Link(
    val relay: String,
    /** The root key, sealed by [KeyLock]. */
    val lockedRoot: String,
    val calendarBox: String,
    val receiptBox: String,
    /** This phone's own note that sharing is over, sealed at pairing so that it needs no key later. */
    val note: String,
)

/** Her phone. The last file is described by [number], [checksum], [sentAt] and [rules], saved before it is sent. */
@Serializable
@SerialName("sending")
internal data class Sending(
    override val link: Link,
    /** The one of his code. */
    val pairingBox: String,
    /** Her public key, her answer to his code, until the relay takes it or refuses it, or his code is over. */
    val answer: String? = null,
    /** The sharing this one ends, once the relay has taken the [answer]. */
    val earlier: Sending? = null,
    val number: Long,
    val checksum: String,
    val sentAt: Long,
    /** The change log's size as of the last file the relay took, or [NOT_TAKEN]: more changes than that wait to be sent. */
    val sentLog: Long,
    /** This app's rules number then. */
    val rules: Int = Engine.RULES_NUMBER,
    /** The last one she has from his phone. */
    val receipt: Receipt? = null,
    /** When the first file went out since a receipt of a later file came; null while the receipt is of the last file. */
    val silentSince: Long? = null,
    /** The last file went a second time, since his checksum was another. */
    val sentAgain: Boolean = false,
    override val failed: Failure? = null,
    val tooBig: Boolean = false,
    /** One came after [receipt] that this version cannot read. */
    val receiptUnreadable: Boolean = false,
    override val keyLost: Boolean = false,
    override val keyBusy: CountedDays? = null,
    /** His phone stopped showing it. */
    val stoppedThere: Boolean = false,
) : Pairing

/** Only a [receipt] of a later file than the last is a new sign of life, and one of an earlier file is an old copy. */
internal fun Sending.withReceipt(
    receipt: Receipt,
    now: Long,
): Sending {
    val last = this.receipt?.number ?: 0
    if (receipt.number < last) return this
    val read = copy(receipt = receipt, receiptUnreadable = false)
    return read.copy(
        silentSince = if (read.matched) null else silentSince.takeIf { receipt.number == last } ?: now,
        sentAgain = sentAgain && !read.matched,
    )
}

/** For [Sending.sentLog] while a file is on its way, so that one whose sending was cut short is still due. */
internal const val NOT_TAKEN = -1L

/** His phone. [number], [sentAt] and [theirRules] are of the file it shows. */
@Serializable
@SerialName("showing")
internal data class Showing(
    override val link: Link,
    val number: Long,
    /** The relay's tag of that file, to ask only for another. */
    val tag: String,
    val sentAt: Long,
    /** Her app's rules number. */
    val theirRules: Int,
    /** His receipt, sealed, kept to be sent again. */
    val receipt: String? = null,
    /** When the relay last had it; null until it is sent. */
    val receiptSeen: Long? = null,
    /** He stopped, and his note has not got through. */
    val stopping: Boolean = false,
    /** The days without a file; null while there is one. */
    val noFile: CountedDays? = null,
    /** The last check that found a file found no change in it. */
    val nothingNew: Boolean = false,
    /** The relay holds a file this version cannot read. */
    val unreadable: Boolean = false,
    override val failed: Failure? = null,
    override val keyLost: Boolean = false,
    override val keyBusy: CountedDays? = null,
) : Pairing

/**
 * A note for its [box], and for how long it was tried. It is kept until it was seen there: something sent before it and
 * given up may still land over it.
 */
@Serializable
internal data class WaitingNote(
    val relay: String,
    val box: String,
    /** Sealed. */
    val note: String,
    val kind: Note,
    val waited: CountedDays,
    /** When the relay took it; null while it has yet to get through. */
    val left: Long? = null,
)
