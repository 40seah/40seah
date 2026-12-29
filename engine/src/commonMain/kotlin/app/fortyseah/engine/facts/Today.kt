package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.FlagKind
import app.fortyseah.engine.rules.MikvahPreparation
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.VesesOnah
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.RestWindow
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.roundedEarlier
import app.fortyseah.zmanim.roundedLater
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.time.Instant

/** What the round button records next. Its fill color is the entry type's color. */
enum class Action(
    /** The entry type the button records, preselected on the entry screen. */
    val type: EntryType,
) {
    SIGHTING(EntryType.SIGHTING),
    HEFSEK(EntryType.HEFSEK),
    MIKVAH(EntryType.MIKVAH),
}

/**
 * What Today names of the period in progress, by any of its [flags] and by [with] too if it has one: first a mikvah too
 * early or a hefsek that was none, then what a rav is asked, then the rest.
 */
enum class Caution(
    vararg val flags: FlagKind,
    private val with: FlagKind? = null,
    /** It is about mikvah night itself. */
    val onMikvahNight: Boolean = false,
    /** Said that night only once its flag's time has come. */
    val onlyWhenFlaggedTonight: Boolean = false,
) {
    MIKVAH_EARLY(FlagKind.MIKVAH_EARLY),
    HEFSEK_NOT_CLEAN(FlagKind.HEFSEK_NOT_CLEAN),
    HEFSEK_TOO_EARLY(FlagKind.HEFSEK_TOO_EARLY),
    SEVEN_DAYS_END_SOONER_HERE(
        FlagKind.SEVEN_DAYS_END_SOONER_HERE,
        onMikvahNight = true,
        onlyWhenFlaggedTonight = true,
    ),
    HEFSEK_LATE_ASK_RAV(FlagKind.HEFSEK_AFTER_SUNSET_ASK_RAV),
    MOVED_ONTO_DAY_31(
        FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH,
        FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH_ASK_RAV,
        with = FlagKind.DAY_31_ON_MIKVAH_NIGHT,
        onMikvahNight = true,
    ),
    DAY_31_ON_MIKVAH_NIGHT(FlagKind.DAY_31_ON_MIKVAH_NIGHT, onMikvahNight = true),
    ONAH_ON_MIKVAH_NIGHT(FlagKind.ONAH_ON_MIKVAH_NIGHT, onMikvahNight = true),
    VEST_ON_MIKVAH_NIGHT_ASK_RAV(FlagKind.VEST_ON_MIKVAH_NIGHT_ASK_RAV, onMikvahNight = true),
    TISHA_BAV_ON_MIKVAH_NIGHT(FlagKind.TISHA_BAV_ON_MIKVAH_NIGHT, onMikvahNight = true),
    MOVED_FOR_ONAH_ASK_RAV(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH_ASK_RAV),
    BEIN_HASHMASHOS_ASK_RAV(FlagKind.BEIN_HASHMASHOS_SIGHTING_ASK_RAV),
    HEFSEK_AGAIN(FlagKind.HEFSEK_AGAIN),
    OR_ZARUA_BEDIKAH(FlagKind.OR_ZARUA_ON_MIKVAH_NIGHT_BEDIKAH, onMikvahNight = true),
    VEST_ON_MIKVAH_NIGHT(FlagKind.VEST_ON_MIKVAH_NIGHT, onMikvahNight = true),
    HEFSEK_LATE(FlagKind.HEFSEK_AFTER_SUNSET),
    MOVED_FOR_ONAH(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH),
    BEIN_HASHMASHOS(FlagKind.BEIN_HASHMASHOS_SIGHTING),
    MISSING_ENTRIES(FlagKind.MISSING_ENTRIES),
    ;

    internal fun calledFor(flags: List<Flag>): Boolean {
        val kinds = flags.map { it.kind }
        return this.flags.any(kinds::contains) && (with == null || with in kinds)
    }

    companion object {
        /** The first caution, in this order, that [flags] call for. */
        fun of(flags: List<Flag>): Caution? = entries.firstOrNull { it.calledFor(flags) }

        /** The first caution about mikvah night at [night] that [flags] call for. */
        fun aboutTonight(
            flags: List<Flag>,
            night: Instant,
        ): Caution? =
            entries.firstOrNull { c ->
                c.onMikvahNight && c.calledFor(flags.filter { !c.onlyWhenFlaggedTonight || it.at == night })
            }
    }
}

/** Status colors of the ring and the calendar tints. */
enum class Tone {
    NIDDAH,
    SEVEN_DAYS,
    ONAH,
    PERMITTED,

    /**
     * A shailah asked while permitted, or still open once she entered the mikvah, keeps her separated until its answer
     * (the booklet, p. 24): a quiet ring with the word Apart.
     */
    SHAILAH_HELD,
}

/** The status ring around the round button: where things stand now. */
sealed interface Ring {
    /** [count] segments, the first [filled] in full color, the rest as a light track. */
    data class Segments(
        val tone: Tone,
        val count: Int,
        val filled: Int,
    ) : Ring

    /** One solid ring: an onah is in effect, or a shailah waits for its answer. */
    data class Solid(
        val tone: Tone,
    ) : Ring

    /** Permitted: a green ring that empties as the next onah approaches. [remaining] runs from 1 down to 0. */
    data class Countdown(
        val remaining: Float,
    ) : Ring
}

/** The status the ring shows. Permitted is the only tone that is not separated. */
val Ring.tone: Tone
    get() =
        when (this) {
            is Ring.Segments -> tone
            is Ring.Solid -> tone
            is Ring.Countdown -> Tone.PERMITTED
        }

/** The rule an onah comes from, for its short reason on Today, in order: a vest kavua, then as a rav lists them. */
enum class OnahReason {
    VESES_KAVUA,
    ONAH_BEINONIS,
    HAFLAGAH,
    YOM_HACHODESH,
    OR_ZARUA,
    BEDIKAH_ONAH,
}

/**
 * One line of status, whose times are to the minute on their strict side (ADR 0126); the screen turns it into text.
 * Whether she is permitted or separated is not a line: the status word above the button says it, from [Ring.tone].
 */
sealed interface StatusLine {
    /** Separated, Hebrew day [day] of the niddah days. */
    data class Separated(
        val day: Int,
    ) : StatusLine

    /** A line about a day ahead, [date], which tapping it opens in the calendar. */
    sealed interface Dated : StatusLine {
        val date: LocalDate
    }

    data class EarliestHefsek(
        override val date: LocalDate,
    ) : Dated

    /** The first deadline for a hefsek has passed with none entered. */
    data object AwaitingHefsek : StatusLine

    /** The next day a hefsek can be done, [date], and its [deadline] then. */
    data class NextHefsek(
        val deadline: Instant,
        override val date: LocalDate,
    ) : Dated

    data object HefsekToday : StatusLine

    /** The hefsek must be done by [deadline] today: sunset, or candle lighting before Shabbos or Yom Tov. */
    data class HefsekBy(
        val deadline: Instant,
        override val date: LocalDate,
    ) : Dated

    /** After the hefsek, until day 1 begins at sunset. */
    data object SevenDaysBegin : StatusLine

    /** Day [day] of the seven clean days, from the sunset that begins day 1 until nightfall after day 7. */
    data class DayOfSeven(
        val day: Int,
    ) : StatusLine

    /** Mikvah night is on the evening of [date]. */
    data class MikvahNight(
        override val date: LocalDate,
    ) : Dated

    data object MikvahTonight : StatusLine

    data class AfterNightfall(
        val at: Instant,
        override val date: LocalDate,
    ) : Dated

    /** The mikvah is entered for tonight, the evening of [date], and counts from nightfall, [at]. */
    data class MikvahEntered(
        val at: Instant,
        override val date: LocalDate,
    ) : Dated

    /** After mikvah night, before a mikvah is entered. */
    data object BeforeMikvah : StatusLine

    data class OnahNow(
        val onah: Onah,
    ) : StatusLine

    data class OnahTimes(
        val start: Instant,
        val end: Instant,
        val reason: OnahReason?,
    ) : StatusLine

    data class NextOnahToday(
        val onah: Onah,
        val start: Instant,
        override val date: LocalDate,
    ) : Dated

    /** The next onah begins on the evening or day of [date], a day or more from now. */
    data class NextOnah(
        val onah: Onah,
        override val date: LocalDate,
    ) : Dated

    /** The shailah [entryId], asked on [date], waits for its answer. */
    data class ShailahPending(
        val entryId: String,
        val date: LocalDate,
    ) : StatusLine

    /** Vestos are paused [by] a pregnancy, a birth or a miscarriage. */
    data class PredictionsPaused(
        val by: EntryType,
    ) : StatusLine

    /** An onah that needs a bedikah ended with none recorded: separated until one is. */
    data object BedikahNeeded : StatusLine

    /** As [BedikahNeeded], where it is best made by day on [date], still ahead; one made sooner is enough. */
    data class BedikahBestOn(
        override val date: LocalDate,
    ) : Dated

    /** The day asks for a bedikah: when it is clean, she is permitted. */
    data object BedikahFirst : StatusLine

    /** Mikvah night is on Shabbos or Yom Tov, or after one: today is the day to prepare for it. */
    data class PrepareMikvah(
        val preparation: MikvahPreparation,
    ) : StatusLine

    /** A day of the seven days with no bedikah that counts: she is asked until she answers, else to ask a rav. */
    data class BedikahMissing(
        val missing: MissingBedikah,
    ) : StatusLine

    /** A pattern looks like a vest kavua and waits for her answer, in Settings. */
    data object KavuaSuggested : StatusLine

    /** Something in the entries of this period she may need to fix or ask about. */
    data class Cautioned(
        val caution: Caution,
    ) : StatusLine
}

/** The day a line points ahead to, which tapping it opens in the calendar; null for how things stand now. */
val StatusLine.day: LocalDate? get() = (this as? StatusLine.Dated)?.date

/** Everything the Today screen shows below the date line. */
data class TodayView(
    val action: Action,
    val ring: Ring,
    /** At most two lines. */
    val lines: List<StatusLine>,
    /** Days left until the next onah, under the word "Permitted"; null when separated or none is due. */
    val permittedDays: Int? = null,
    /** Permitted only once the bedikah that an onah asks for is clean ([Status.bedikahFirst]), said under the word. */
    val afterBedikah: Boolean = false,
    /** Where things stand, before a note took its place: the day card's line. */
    val standing: StatusLine? = lines.firstOrNull(),
    /** The app took the stricter side of a question her rav has not answered (ADR 0087): a mark asks her to ask him. */
    val askRav: Boolean = false,
) {
    /** The status word and the glow behind the button: permitted, or separated in the color of why. */
    val tone: Tone get() = ring.tone
}

/** What Today shows at [now], from the engine's [status] then, with a mikvah already [entered] for tonight, if any. */
internal fun todayView(
    status: Status,
    now: Instant,
    entered: StatusLine.MikvahEntered? = null,
): TodayView {
    val today = status.today
    val cycle = status.cycle
    val action =
        when (status.next) {
            is NextEntry.Sighting -> Action.SIGHTING
            is NextEntry.Hefsek -> Action.HEFSEK
            is NextEntry.Mikvah -> Action.MIKVAH
        }

    var ring: Ring
    var permittedDays: Int? = null
    val lines = mutableListOf<StatusLine>()
    val shailah = status.pendingShailah?.let { StatusLine.ShailahPending(it.entryId, it.date) }
    when (status.kind) {
        PeriodKind.NIDDAH -> {
            // The engine begins every niddah period with its cycle, and counts its day.
            val day = checkNotNull(status.niddahDay)
            val segments = checkNotNull(cycle).daysBeforeHefsek
            ring = Ring.Segments(Tone.NIDDAH, segments, day.coerceIn(0, segments))
            val next = status.next as NextEntry.Hefsek
            if (next.deadlineToday != null) {
                lines += StatusLine.HefsekToday
                lines += StatusLine.HefsekBy(next.deadlineToday.roundedEarlier(), next.nextDate)
            } else if (status.separatedBy == SeparatedBy.AWAITING_HEFSEK) {
                lines += StatusLine.AwaitingHefsek
                lines += StatusLine.NextHefsek(next.nextDeadline.roundedEarlier(), next.nextDate)
            } else {
                lines += StatusLine.Separated(day)
                lines += StatusLine.EarliestHefsek(next.nextDate)
            }
        }

        PeriodKind.SEVEN_DAYS -> {
            val day = status.sevenDaysDay
            val days = checkNotNull(cycle).sevenDays.size
            ring = Ring.Segments(Tone.SEVEN_DAYS, days, day ?: days)
            val count =
                when (day) {
                    null -> StatusLine.BeforeMikvah
                    0 -> StatusLine.SevenDaysBegin
                    else -> StatusLine.DayOfSeven(day)
                }
            lines += mikvahLines(status, count, entered)
        }

        PeriodKind.BEFORE_MIKVAH -> {
            val days = checkNotNull(cycle).sevenDays.size
            ring = Ring.Segments(Tone.SEVEN_DAYS, days, days)
            lines += mikvahLines(status, StatusLine.BeforeMikvah, entered)
        }

        PeriodKind.PERMITTED -> {
            val next = status.nextOnah
            val onahDate = next?.slot?.startDate
            when {
                status.separatedBy == SeparatedBy.ONAH -> {
                    ring = Ring.Solid(Tone.ONAH)
                    // Past its end she is held only by the bedikah it requires.
                    val onah = status.onah
                    if (onah != null) {
                        lines += StatusLine.OnahNow(onah.slot.onah)
                        lines += StatusLine.OnahTimes(onah.told.start, onah.told.endExclusive, mainReason(onah))
                    } else {
                        val best = status.bedikahNeeded?.bedikahBest?.takeIf { now < it.from }
                        lines += best?.let { StatusLine.BedikahBestOn(it.date) } ?: StatusLine.BedikahNeeded
                    }
                }

                status.separatedBy == SeparatedBy.SHAILAH -> {
                    // Separated until the rav answers.
                    ring = Ring.Solid(Tone.SHAILAH_HELD)
                    lines += listOfNotNull(shailah)
                }

                status.vestosPausedBy != null || next == null || onahDate == null -> {
                    ring = Ring.Countdown(1f)
                    status.vestosPausedBy?.let { lines += StatusLine.PredictionsPaused(it) }
                }

                else -> {
                    val from = listOfNotNull(status.period.start, status.lastOnahEnd).max()
                    val days = today.daysUntil(onahDate)
                    ring = Ring.Countdown(fractionRemaining(from, next.start, now))
                    if (days <= 0) {
                        lines += StatusLine.NextOnahToday(next.slot.onah, next.told.start, onahDate)
                    } else {
                        permittedDays = days
                        lines += StatusLine.NextOnah(next.slot.onah, onahDate)
                    }
                }
            }
        }
    }

    val standing = lines.firstOrNull()
    val notClean = StatusLine.Cautioned(Caution.HEFSEK_NOT_CLEAN)

    /**
     * Shows [line] in place of the detail line, or of the first line when the detail is today's deadline or time, or
     * [line] says why the hefsek the detail names is needed.
     */
    fun second(line: StatusLine) {
        val keepsDetail =
            when (lines.getOrNull(1)) {
                is StatusLine.HefsekBy, is StatusLine.AfterNightfall, is StatusLine.MikvahEntered -> true
                is StatusLine.NextHefsek, is StatusLine.EarliestHefsek -> line == notClean
                else -> false
            }
        if (keepsDetail) {
            lines[0] = line
            return
        }
        if (lines.size > 1) lines.subList(1, lines.size).clear()
        lines += line
    }
    if (status.kind == PeriodKind.PERMITTED && status.kavuaSuggestions.isNotEmpty()) {
        // Her answer is needed before the onahs can be right.
        second(StatusLine.KavuaSuggested)
    }
    val afterBedikah = status.separatedBy == null && status.bedikahFirst != null
    if (afterBedikah) second(StatusLine.BedikahFirst)
    // The pending shailah; day 1 or 7 she is asked about, until she answers, as mikvah night and preparing for it wait
    // on it, and on mikvah night with a caution about that night, both; preparing; a caution; else the bedikah.
    val caution = Caution.of(status.warnings)
    val tonight =
        cycle?.mikvahNight?.takeIf { status.mikvahTonight }?.let { Caution.aboutTonight(status.warnings, it) }
    val preparation = cycle?.preparationOn(today)
    val missing = status.missingBedikah
    when {
        shailah != null -> {
            if (standing != shailah) second(shailah)
        }

        (missing?.asked == true || missing?.checkFirst == true) && tonight != null -> {
            lines.clear()
            lines += StatusLine.BedikahMissing(missing)
            lines += StatusLine.Cautioned(tonight)
        }

        missing?.asked == true || missing?.checkFirst == true -> {
            second(StatusLine.BedikahMissing(missing))
        }

        preparation != null -> {
            second(preparation)
        }

        caution != null -> {
            second(StatusLine.Cautioned(caution))
        }

        missing != null -> {
            second(StatusLine.BedikahMissing(missing))
        }
    }
    return TodayView(
        action,
        ring,
        lines.take(MAX_LINES),
        permittedDays.takeUnless { afterBedikah },
        afterBedikah,
        standing,
        askRav = status.ravQuestions.isNotEmpty(),
    )
}

/**
 * The line to prepare on [date] for a mikvah night on Shabbos or Yom Tov or after one, unless a sighting ended the
 * cycle.
 */
internal fun Cycle.preparationOn(date: LocalDate): StatusLine.PrepareMikvah? =
    preparation?.takeIf { it.date == date && !endedBySighting }?.let(StatusLine::PrepareMikvah)

/**
 * "Mikvah tonight" on the day of mikvah night, with its time, or on any day with the one [entered] for tonight; before
 * that, [otherwise] and when it is.
 */
private fun mikvahLines(
    status: Status,
    otherwise: StatusLine,
    entered: StatusLine.MikvahEntered?,
): List<StatusLine> {
    if (entered != null) return listOf(StatusLine.MikvahTonight, entered)
    val night = status.cycle?.mikvahNight ?: return listOf(otherwise)
    val date = checkNotNull(status.cycle.mikvahNightDate)
    return if (status.mikvahTonight) {
        listOf(StatusLine.MikvahTonight, StatusLine.AfterNightfall(night.roundedLater(), date))
    } else {
        listOf(otherwise, StatusLine.MikvahNight(date))
    }
}

/** The share of the time from [from] to [to] still left at [now], between 0 and 1. */
internal fun fractionRemaining(
    from: Instant,
    to: Instant,
    now: Instant,
): Float {
    val total = (to - from).inWholeSeconds
    if (total <= 0) return 0f
    val left = (to - now).inWholeSeconds
    return (left.toFloat() / total).coerceIn(0f, 1f)
}

/** The reason to name on the Today screen, the first of [OnahReason]'s order among those that keep the onah. */
private fun mainReason(onah: VesesOnah): OnahReason? =
    onah.reasons.filterNot(Reason::asksOnlyForABedikah).minOfOrNull(::kindOf)

private fun kindOf(reason: Reason): OnahReason =
    when (reason) {
        is Reason.KavuaOnah -> OnahReason.VESES_KAVUA

        is Reason.OnahBeinonis -> OnahReason.ONAH_BEINONIS

        is Reason.Haflagah -> OnahReason.HAFLAGAH

        is Reason.YomHachodesh -> OnahReason.YOM_HACHODESH

        is Reason.OrZarua -> OnahReason.OR_ZARUA

        is Reason.BedikahOnah -> OnahReason.BEDIKAH_ONAH

        // Periods' reasons never name an onah.
        is Reason.FromEntry, is Reason.SevenDaysEnded, Reason.NoEntries -> OnahReason.ONAH_BEINONIS
    }

private const val MAX_LINES = 2

/** What people call the day at a moment: the calendar's weekday, except on Shabbos and Yom Tov and the night after. */
sealed interface DayName {
    data class Weekday(
        val day: DayOfWeek,
    ) : DayName

    /** From candle lighting until havdalah. */
    data object Shabbos : DayName

    data object YomTov : DayName

    /** From havdalah at the end of Shabbos until midnight; never where havdalah is after it. */
    data object MotzeiShabbos : DayName

    data object MotzeiYomTov : DayName
}

/** The latest stretch of Shabbos and Yom Tov to end before [now], where it ended today or the day before. */
internal fun HalachicClock.restEndedBefore(
    now: Instant,
    place: Place,
): RestWindow? {
    val date = place.dateOf(now)
    return restWindows(date.plusDays(-1), date, place).lastOrNull { it.end <= now }
}

/** What people call the day at [now] at [place]: a weekday changes at midnight, as people speak (owner, 2026-12-20). */
internal fun dayName(
    now: Instant,
    place: Place,
    clock: HalachicClock,
): DayName {
    val date = place.dateOf(now)
    clock.restWindows(date, date, place).firstOrNull { now in it }?.let { w ->
        val day = clock.classify(now, place).dayDate
        val rest = w.days.firstOrNull { it.date == day } ?: w.days.first()
        return if (rest.isShabbos) DayName.Shabbos else DayName.YomTov
    }
    val ended = clock.restEndedBefore(now, place)?.takeIf { it.last == date }
    return when {
        ended == null -> DayName.Weekday(date.dayOfWeek)
        ended.days.last().isShabbos -> DayName.MotzeiShabbos
        else -> DayName.MotzeiYomTov
    }
}
