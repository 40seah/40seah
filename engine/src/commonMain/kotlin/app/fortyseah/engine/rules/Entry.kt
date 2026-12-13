package app.fortyseah.engine.rules

import app.fortyseah.engine.place.Place
import kotlin.time.Instant

/** What the user recorded. Only entries are stored; everything else is calculated from them. */
enum class EntryType {
    SIGHTING,
    HEFSEK,
    MIKVAH,

    /** A personal record only: bedikah entries never change any calculation. */
    BEDIKAH,
    PREGNANCY,
    BIRTH,
    MISCARRIAGE,

    /**
     * A question for a rav, such as a questionable bedikah during the seven days or a stain. It changes nothing
     * while [ShailahOutcome.PENDING] or [ShailahOutcome.CONTINUE]; [ShailahOutcome.NIDDAH] makes it count as a
     * sighting at its time.
     */
    SHAILAH,
}

/** The rav's answer to a [EntryType.SHAILAH], saved on the same entry. */
enum class ShailahOutcome {
    PENDING,

    /** Nothing changes; the count carries on. */
    CONTINUE,

    /** It counts as a sighting at the shailah's time: during the seven days, a new hefsek and seven days. */
    NIDDAH,
}

/**
 * One entry as the engine sees it: a stored row minus the storage and sync columns.
 *
 * [at] is always an actual moment, never just "day" or "night"; with [place] it decides the Hebrew date and the
 * onah. Deleted rows are filtered out before they reach the engine, and the engine also skips any with [deleted].
 */
data class Entry(
    val id: String,
    val type: EntryType,
    val at: Instant,
    val place: Place,
    val deleted: Boolean = false,
    /** Only read for [EntryType.SHAILAH]: the rav's answer, pending until one is saved. */
    val outcome: ShailahOutcome = ShailahOutcome.PENDING,
    /**
     * False for a sighting a rav said does not count for vestos, such as one from a medical cause. It still begins
     * a period of niddah; it only sets no veses and is left out of every pattern.
     */
    val countsForVestos: Boolean = true,
    /** False for a sighting that sets its own vestos but is left out when looking for a veses kavua. */
    val countsForKavua: Boolean = true,
    /** Only read for [EntryType.SHAILAH]: it is about a bedikah, so answered OK it counts as that bedikah. */
    val aboutBedikah: Boolean = false,
)

/** A bedikah, or a shailah about one that the rav answered OK: either one checks a bedikah off. */
val Entry.isBedikah: Boolean
    get() = (!deleted && type == EntryType.BEDIKAH) || asksAboutBedikah(ShailahOutcome.CONTINUE)

/** A shailah about a bedikah with the answer [outcome] (pending, until the rav answers). */
fun Entry.asksAboutBedikah(outcome: ShailahOutcome): Boolean =
    !deleted && type == EntryType.SHAILAH && aboutBedikah && this.outcome == outcome
