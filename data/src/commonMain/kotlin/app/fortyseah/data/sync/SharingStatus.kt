package app.fortyseah.data.sync

import app.fortyseah.engine.Engine
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The one line the Sharing page shows, and the red [dot]. */
data class SharingStatus(
    val line: SharingLine,
    val dot: Boolean,
    /** When the calendar shown here was sent, for a line that says it may not be the latest. */
    val at: Instant? = null,
    /** For a line that says a try failed. */
    val why: Failure? = null,
    /** When the server was last asked anything, whatever the line says, and whether that try [went] well. */
    val tried: Instant? = null,
    val went: Boolean = true,
)

enum class SharingLine {
    OFF,

    // On either phone.
    UPDATE_OTHER,
    UPDATE_THIS,

    // On the phone that shares.
    NOT_RECEIVED,
    STOPPED_THERE,
    ENDING,
    SET_UP_AGAIN,
    TOO_BIG,
    WAITING,
    SENDING,
    NOT_CHECKED,
    SENT,
    MATCHED,

    // On the phone that shows.
    REMOVING,
    SHOW_AGAIN,
    MAY_BE_OLD,
    CHECK_FAILED,
    NO_CHANGES,
    UPDATED,
}

/**
 * What the phone should wake the app for: [soon], once it is online, and [every] so often until either phone stopped and
 * the notes that say so were seen on the relay; null for never.
 */
class SyncPlan(
    val soon: Boolean,
    val every: Duration?,
)

internal val DAY = 1.days.inWholeMilliseconds
private val WEEK = 7.days.inWholeMilliseconds

/** The first line that applies, with [log] as the change log's size: each phone's lines are in their order here. */
internal fun ShareState.status(
    log: Long,
    now: Long,
): SharingStatus {
    val status =
        when (pairing) {
            is Sending -> {
                pairing.status(log, now)
            }

            is Showing -> {
                pairing.status()
            }

            null -> {
                val ending = waitingNotes.any { it.kind == Note.ENDED && it.left == null }
                SharingStatus(if (ending) SharingLine.ENDING else SharingLine.OFF, dot = ending)
            }
        }
    return (if (notReceived) SharingStatus(SharingLine.NOT_RECEIVED, dot = true) else status)
        .copy(tried = lastTry?.at?.asTime(), went = lastTry?.went != false)
}

/** The phone with the older app is the one to update, since the rules number only goes up. */
private fun toUpdate(theirRules: Int) =
    if (theirRules > Engine.RULES_NUMBER) SharingLine.UPDATE_THIS else SharingLine.UPDATE_OTHER

private fun Sending.status(
    log: Long,
    now: Long,
): SharingStatus {
    val silent = silentSince != null && now - silentSince >= DAY
    return when {
        stoppedThere -> SharingStatus(SharingLine.STOPPED_THERE, dot = true)
        withoutKey -> SharingStatus(SharingLine.SET_UP_AGAIN, dot = true)
        receiptUnreadable -> SharingStatus(SharingLine.UPDATE_THIS, dot = true)
        receipt != null && receipt.rules != Engine.RULES_NUMBER -> SharingStatus(toUpdate(receipt.rules), dot = true)
        otherChecksum && sentAgain -> SharingStatus(SharingLine.SET_UP_AGAIN, dot = true)
        tooBig -> SharingStatus(SharingLine.TOO_BIG, dot = true)
        waits(log, now) && failed != null -> SharingStatus(SharingLine.WAITING, dot = true, why = failed)
        waits(log, now) -> SharingStatus(SharingLine.SENDING, dot = false)
        failed != null -> SharingStatus(SharingLine.NOT_CHECKED, dot = silent, why = failed)
        receipt != null && matched -> SharingStatus(SharingLine.MATCHED, dot = false)
        else -> SharingStatus(SharingLine.SENT, dot = silent)
    }
}

private fun Showing.status(): SharingStatus {
    val updated = sentAt.asTime()
    return when {
        stopping -> SharingStatus(SharingLine.REMOVING, dot = true)
        withoutKey -> SharingStatus(SharingLine.SHOW_AGAIN, dot = true)
        unreadable -> SharingStatus(SharingLine.UPDATE_THIS, dot = true)
        noFile != null -> SharingStatus(SharingLine.MAY_BE_OLD, dot = noFile.days > 0 || failed != null, at = updated)
        theirRules != Engine.RULES_NUMBER -> SharingStatus(toUpdate(theirRules), dot = true, at = updated)
        failed != null -> SharingStatus(SharingLine.CHECK_FAILED, dot = true, updated, failed)
        nothingNew -> SharingStatus(SharingLine.NO_CHANGES, dot = false)
        else -> SharingStatus(SharingLine.UPDATED, dot = false)
    }
}

internal fun ShareState.plan(
    log: Long,
    now: Long,
): SyncPlan {
    val waits =
        when (pairing) {
            is Sending -> pairing.waits(log, now)
            is Showing -> pairing.stopping || (!pairing.keyLost && pairing.receiptSeen == null)
            null -> false
        }
    val every =
        when {
            pairing is Showing && pairing.goesOn -> everyMinutes.minutes
            pairing.goesOn || waitingNotes.any { it.left != null } -> 1.days
            else -> null
        }
    return SyncPlan(soon = waits || waitingNotes.any { it.left == null }, every)
}

internal val Pairing?.goesOn: Boolean
    get() =
        when (this) {
            is Sending -> !stoppedThere
            is Showing -> !stopping
            null -> false
        }

/** His phone took the last file, and holds the same calendar. */
internal val Sending.matched: Boolean
    get() = receipt != null && receipt.number == number && receipt.checksum == checksum

/** His phone took the last file, and holds something else. */
internal val Sending.otherChecksum: Boolean
    get() = receipt != null && receipt.number == number && receipt.checksum != checksum

/** Without the key nothing can go out, so only the regular sync tries it again. */
private fun Sending.waits(
    log: Long,
    now: Long,
) = !stoppedThere && !keyLost && (answer != null || fileDue(log, now))

/** Whether to send the calendar again; the relay having lost it is the one other reason. */
internal fun Sending.fileDue(
    log: Long,
    now: Long,
): Boolean =
    when {
        log > sentLog -> true

        // Tried again only after a change.
        tooBig -> false

        rules != Engine.RULES_NUMBER -> true

        otherChecksum && !sentAgain -> true

        else -> now - sentAt !in 0..<WEEK
    }

/** A key store that failed again after a day counts as a lost key. */
private val Pairing.withoutKey: Boolean get() = keyLost || (keyBusy?.days ?: 0) > 0

internal fun Long.asTime(): Instant = Instant.fromEpochMilliseconds(this)
