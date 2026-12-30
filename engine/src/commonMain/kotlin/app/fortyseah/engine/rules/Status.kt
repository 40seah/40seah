package app.fortyseah.engine.rules

import app.fortyseah.places.Place
import app.fortyseah.zmanim.EngineOnly
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** What the round button offers next: its fill color. */
@EngineOnly
sealed interface NextEntry {
    /** Permitted: the next entry expected is a sighting. */
    data object Sighting : NextEntry

    /**
     * Niddah: a hefsek, possible from [earliestDate], its first deadline [earliestDeadline]. [nextDate] is the first
     * day it can still be done; [deadlineToday] is set from the earliest date on, until that deadline passes.
     */
    data class Hefsek(
        val earliestDate: LocalDate,
        val earliestDeadline: Instant,
        val deadlineToday: Instant?,
        val nextDate: LocalDate,
        /** The deadline on [nextDate]: always ahead. */
        val nextDeadline: Instant,
    ) : NextEntry

    /** The seven days or after them: the mikvah, from [night] until [until], dawn after it. */
    data class Mikvah(
        val night: Instant,
        val until: Instant,
    ) : NextEntry
}

/** Where things stand at one instant: the Today screen and the status ring. */
@EngineOnly
data class Status(
    val kind: PeriodKind,
    /** The day in progress ([HalachicClock.dayInProgress]). */
    val today: LocalDate,
    val period: Period,
    /** The cycle in progress, or the last one when permitted. */
    val cycle: Cycle?,
    /** Hebrew day of the niddah days, counting the sighting's day as 1. */
    val niddahDay: Int?,
    /**
     * Day n of the seven days by [day], 1 to 7: 0 from the hefsek until day 1 begins, 7 until nightfall after it, and
     * null after that while a moved mikvah night is still to come.
     */
    val sevenDaysDay: Int?,
    /** What keeps her separated now, if anything ([Timeline.separatedBy]). */
    val separatedBy: SeparatedBy?,
    /** When the latest onah before now ended: the permitted ring counts down from it. */
    val lastOnahEnd: Instant?,
    /** The onah in effect now, if any; of several, the one that ends last. */
    val onah: VesesOnah?,
    /** The next onah to begin after [at], within the look-ahead. */
    val nextOnah: VesesOnah?,
    val next: NextEntry,
    /** Mikvah night is on [today]'s evening, or its nightfall, after 12 AM, is still ahead. */
    val mikvahTonight: Boolean,
    /**
     * What paused vestos, a pregnancy, a birth or a miscarriage; null when they are not paused, or when a vest kavua of
     * a date or a weekday is kept all the same.
     */
    val vestosPausedBy: EntryType?,
    /** In the 24 months after a birth, under [AfterBirth.WHILE_NURSING], with no "stopped nursing" entered yet. */
    val nursing: Boolean = false,
    /**
     * An onah that has ended, calls for a bedikah and has none recorded: a required one before any reminder, then the
     * latest. With [BedikahOnOnah.REQUIRED] (its [VesesOnah.bedikah]) she stays separated until one is.
     */
    val bedikahNeeded: VesesOnah? = null,
    /** The onah in effect that asks only for a bedikah, with none in it yet ([Timeline.checksAsked]). */
    val bedikahFirst: VesesOnah? = null,
    /** The days of the seven before the Hebrew day now that have no bedikah that counts, also one made up for since. */
    val missingBedikos: List<MissingBedikah> = emptyList(),
    /** What her rav is to be asked each time, from the notices up to now in the timeline's look-back (ADR 0162). */
    val ravQuestions: List<RavQuestion> = emptyList(),
    /**
     * The latest shailah waiting for the rav's answer. She is separated meanwhile, even when permitted (Code of
     * Jewish Family Purity, p. 24), and mikvah night holds only if it is OK. Entries go on as usual.
     */
    val pendingShailah: PendingShailah? = null,
    /**
     * The flags of the period in progress since its latest hefsek (since its start before one), oldest first: what she
     * may need to ask about. None when permitted.
     */
    val warnings: List<Flag> = emptyList(),
) {
    /**
     * The one of [missingBedikos] to say: the first she is asked about or checks for before the mikvah, then the latest
     * counted as missed, for her rav, or between.
     */
    val missingBedikah: MissingBedikah?
        get() {
            val missing = missingBedikos.filterNot { it.madeUp }
            return missing.firstOrNull { it.asked } ?: missing.firstOrNull { it.checkFirst }
                ?: missing.lastOrNull { it.countedAsMissed }
                ?: missing.lastOrNull { it.forRav } ?: missing.lastOrNull()
        }
}

/** The hefsek's deadline on [NextEntry.Hefsek.nextDate] and on each day after it, at [place], with its date. */
internal fun NextEntry.Hefsek.deadlines(
    clock: HalachicClock,
    place: Place,
): Sequence<Pair<LocalDate, Instant>> =
    generateSequence(nextDate to nextDeadline) { (date, _) ->
        date.plusDays(1).let { it to clock.hefsekDeadline(it, place) }
    }

/**
 * Day [day] of the seven days had no bedikah that counts: said and no more, unless the count needs it (ADR 0103).
 * Then she is [asked] whether she checked, if none is recorded (BB 16:1 to 2), or it is [forRav].
 */
data class MissingBedikah(
    val day: Int,
    val asked: Boolean,
    val date: LocalDate,
    /** One is recorded, but too early or too late for the day. */
    val recorded: Boolean = false,
    /** Day 1 or the last whose bedikos all counted for no day, so it counts as missed ([Cycle.countedAsMissed]). */
    val countedAsMissed: Boolean = false,
    /** The count needs one on this day, and what to do without it is for her rav. */
    val forRav: Boolean = false,
    /** Where she is [asked]: without one the seven days start again; if not, mikvah night only moves. */
    val startsAgain: Boolean = false,
    /** The seven days start again without one on day 7, but for a bedikah of another day: she is told to enter it. */
    val byOtherDays: Boolean = false,
    /** Mikvah night stays without one, and she checks before it ([WithoutBedikah.NIGHT_STAYS]). */
    val checkFirst: Boolean = false,
    /** One made since makes up for it, so nothing is missing. */
    val madeUp: Boolean = false,
    /** Until when one after its sunset counted; null where none did. */
    val countedUntil: Instant? = null,
)
