package app.fortyseah.engine.rules

import app.fortyseah.places.Place
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * What the user recorded. Only entries are stored, and everything else is calculated from them, but for what ADR 0124
 * keeps.
 */
enum class EntryType {
    SIGHTING,
    HEFSEK,
    MIKVAH,

    /** Read where a rule asks for a bedikah: an onah's, uprooting a vest kavua, and the days of the seven. */
    BEDIKAH,

    /** Her answer that she did not check on a day of the seven days: by [MissedBedikahDay] it adds a day, or restarts. */
    MISSED_BEDIKAH,
    PREGNANCY,
    BIRTH,
    MISCARRIAGE,

    /** She stopped nursing after a birth: ordinary vestos from here, by [AfterBirth.WHILE_NURSING]. */
    STOPPED_NURSING,

    /**
     * A question for a rav. Pending, it keeps her separated or holds its bedikah; [ShailahOutcome.NIDDAH] counts as a
     * sighting at its time, and [ShailahOutcome.CONTINUE] about a bedikah counts as that bedikah. While she waits for a
     * hefsek, niddah begins nothing, and one about spotting is only a record (ADR 0129).
     */
    SHAILAH,
    ;

    /** A hefsek or mikvah: of a day or a night, with no time of its own, so it has its own date ([entryDate]). */
    val isOfADay: Boolean get() = this == HEFSEK || this == MIKVAH

    /** Her answer that she missed a day's bedikah is of that day, at no time to show: its moment only stands for it. */
    val hasTime: Boolean get() = this != MISSED_BEDIKAH
}

/** The rav's answer to a [EntryType.SHAILAH], saved on the same entry. */
enum class ShailahOutcome {
    PENDING,

    /** Nothing changes; the count carries on. */
    CONTINUE,

    /**
     * It counts as a sighting at the shailah's time: during the seven days, a new hefsek and seven days. Before a
     * hefsek, or on its day, a bedikah that was not clean moves the hefsek to the day after ([Cycle.failedTries]).
     */
    NIDDAH,
}

/**
 * [at] is always an actual moment; with [place] it decides the Hebrew date and onah. The engine skips [deleted]
 * rows.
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
     * a period of niddah; it only sets no vestos and is left out of every pattern.
     */
    val countsForVestos: Boolean = true,
    /** False for a sighting that sets its own vestos but is left out when looking for a vest kavua. */
    val countsForKavua: Boolean = true,
    /** Only read for [EntryType.SHAILAH]: about a bedikah. Answered OK it is that bedikah; niddah, [BedikahBlood]. */
    val aboutBedikah: Boolean = false,
    /** Only read for [EntryType.SHAILAH]: about a spot or a stain. One from before a hefsek asks nothing. */
    val aboutSpotting: Boolean = false,
    /** A hefsek or mikvah the app expects, for the days ahead: it shows nothing she has done or that time has passed. */
    val estimated: Boolean = false,
)

/** The civil date at [place] of the first of these, or [today] when there is none. */
internal fun List<Entry>.firstDate(
    place: Place,
    today: LocalDate,
): LocalDate = minOfOrNull { it.at }?.let(place::dateOf) ?: today

/** A bedikah, or a shailah about one that the rav answered OK: either one checks a bedikah off. */
val Entry.isBedikah: Boolean
    get() = (!deleted && type == EntryType.BEDIKAH) || asksAboutBedikah(ShailahOutcome.CONTINUE)

/** A shailah about a bedikah with the answer [outcome] (pending, until the rav answers). */
fun Entry.asksAboutBedikah(outcome: ShailahOutcome): Boolean =
    !deleted && type == EntryType.SHAILAH && aboutBedikah && this.outcome == outcome
