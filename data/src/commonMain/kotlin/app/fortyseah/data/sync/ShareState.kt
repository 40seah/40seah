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
)

/** The one sharing a phone has: it sends its calendar, or shows another phone's. */
@Serializable
internal sealed interface Pairing {
    val link: Link

    /** Why the last try failed. */
    val failed: Failure?

    /** The phone's key no longer opens the root. Not final: the root is kept and tried again. */
    val keyLost: Boolean

    /** When the key store began to fail; null while it answers. */
    val busySince: Long?
}

/** This pairing with what its last try found, the same on both phones. */
internal fun Pairing.tried(
    failed: Failure? = this.failed,
    keyLost: Boolean = this.keyLost,
    busySince: Long? = this.busySince,
): Pairing =
    when (this) {
        is Sending -> copy(failed = failed, keyLost = keyLost, busySince = busySince)
        is Showing -> copy(failed = failed, keyLost = keyLost, busySince = busySince)
    }

@Serializable
internal enum class Failure {
    @SerialName("no-answer")
    NO_ANSWER,

    @SerialName("refused")
    REFUSED,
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
    /** Until the relay takes it or refuses it. */
    val answer: Answer? = null,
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
    /** The last file went a second time, since his checksum was another. */
    val sentAgain: Boolean = false,
    override val failed: Failure? = null,
    val tooBig: Boolean = false,
    val receiptUnreadable: Boolean = false,
    override val keyLost: Boolean = false,
    override val busySince: Long? = null,
    /** His phone stopped showing it. */
    val stoppedThere: Boolean = false,
) : Pairing

/** For [Sending.sentLog] while a file is on its way, so that one whose sending was cut short is still due. */
internal const val NOT_TAKEN = -1L

/** Her answer to his code: her [publicKey], for the pairing [box]. */
@Serializable
internal data class Answer(
    val box: String,
    val publicKey: String,
)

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
    val noFileDays: Int? = null,
    /** When a day was last counted. */
    val noFileCounted: Long? = null,
    /** The relay holds a file this version cannot read. */
    val unreadable: Boolean = false,
    override val failed: Failure? = null,
    override val keyLost: Boolean = false,
    override val busySince: Long? = null,
) : Pairing

/** A note that has yet to get through to its [box], and when that began ([since]). */
@Serializable
internal data class WaitingNote(
    val relay: String,
    val box: String,
    /** Sealed. */
    val note: String,
    val kind: Note,
    val since: Long,
)
