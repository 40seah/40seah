package app.fortyseah.data.sync

import app.fortyseah.engine.Engine
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The one line the Sharing page shows, and the red [dot]; [at] is the time the line gives, if it gives one. */
class SharingStatus(
    val line: SharingLine,
    val dot: Boolean,
    val at: Instant? = null,
    /** For a line that says a try failed: the server refused, so it is not the connection. */
    val refused: Boolean = false,
)

enum class SharingLine {
    OFF,

    // On either phone.
    UPDATE_BOTH,
    UPDATE_THIS,

    // On the phone that shares.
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
    UPDATED,
}

/** What the phone should wake the app for: [soon], once it is online, and [every] so often; null for never. */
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
): SharingStatus =
    when (pairing) {
        is Sending -> {
            pairing.status(log, now)
        }

        is Showing -> {
            pairing.status(now)
        }

        null -> {
            val ending = waitingNotes.any { it.kind == Note.ENDED }
            SharingStatus(if (ending) SharingLine.ENDING else SharingLine.OFF, dot = ending)
        }
    }

private fun Sending.status(
    log: Long,
    now: Long,
): SharingStatus {
    val old = now - sentAt >= DAY
    val refused = failed == Failure.REFUSED
    return when {
        stoppedThere -> SharingStatus(SharingLine.STOPPED_THERE, dot = true)
        receipt != null && receipt.rules != Engine.RULES_NUMBER -> SharingStatus(SharingLine.UPDATE_BOTH, dot = true)
        receiptUnreadable -> SharingStatus(SharingLine.UPDATE_THIS, dot = true)
        withoutKey(now) || (otherChecksum && sentAgain) -> SharingStatus(SharingLine.SET_UP_AGAIN, dot = true)
        tooBig -> SharingStatus(SharingLine.TOO_BIG, dot = true)
        waits(log, now) && failed != null -> SharingStatus(SharingLine.WAITING, dot = true, refused = refused)
        waits(log, now) -> SharingStatus(SharingLine.SENDING, dot = false)
        failed != null -> SharingStatus(SharingLine.NOT_CHECKED, dot = !matched && old, refused = refused)
        receipt != null && matched -> SharingStatus(SharingLine.MATCHED, dot = false, at = receipt.takenAt.asTime())
        else -> SharingStatus(SharingLine.SENT, dot = old, at = sentAt.asTime())
    }
}

private fun Showing.status(now: Long): SharingStatus {
    val updated = sentAt.asTime()
    return when {
        stopping -> SharingStatus(SharingLine.REMOVING, dot = true)
        withoutKey(now) -> SharingStatus(SharingLine.SHOW_AGAIN, dot = true)
        unreadable -> SharingStatus(SharingLine.UPDATE_THIS, dot = true)
        noFileDays != null -> SharingStatus(SharingLine.MAY_BE_OLD, dot = noFileDays > 0, at = updated)
        theirRules != Engine.RULES_NUMBER -> SharingStatus(SharingLine.UPDATE_BOTH, dot = true, at = updated)
        failed != null -> SharingStatus(SharingLine.CHECK_FAILED, dot = true, updated, failed == Failure.REFUSED)
        else -> SharingStatus(SharingLine.UPDATED, dot = false, at = updated)
    }
}

internal fun ShareState.plan(
    log: Long,
    now: Long,
): SyncPlan {
    val waits =
        when (pairing) {
            is Sending -> pairing.waits(log, now)
            is Showing -> pairing.stopping || pairing.receiptSeen == null
            null -> false
        }
    val every =
        when (pairing) {
            is Sending -> 1.days.takeUnless { pairing.stoppedThere }
            is Showing -> everyMinutes.minutes
            null -> null
        }
    return SyncPlan(soon = waits || waitingNotes.isNotEmpty(), every)
}

/** His phone took the last file, and holds the same calendar. */
internal val Sending.matched: Boolean
    get() = receipt != null && receipt.number == number && receipt.checksum == checksum

/** His phone took the last file, and holds something else. */
internal val Sending.otherChecksum: Boolean
    get() = receipt != null && receipt.number == number && receipt.checksum != checksum

private fun Sending.waits(
    log: Long,
    now: Long,
) = !stoppedThere && (answer != null || fileDue(log, now))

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

/** A key store that fails for a day counts as a lost key. */
private fun Pairing.withoutKey(now: Long): Boolean = keyLost || busySince?.let { now - it >= DAY } == true

internal fun Long.asTime(): Instant = Instant.fromEpochMilliseconds(this)
