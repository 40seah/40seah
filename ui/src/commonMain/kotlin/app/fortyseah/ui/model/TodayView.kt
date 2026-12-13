package app.fortyseah.ui.model

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.BedikahOnOnah
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.MikvahPreparation
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.VesesOnah
import app.fortyseah.engine.time.Onah
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** What the round button records next. Its fill color is the entry type's color. */
enum class Action(
    /** The entry type the button records, preselected on the entry screen. */
    val type: EntryType,
) {
    SIGHTING(EntryType.SIGHTING),
    HEFSEK(EntryType.HEFSEK),
    MIKVAH(EntryType.MIKVAH),

    /** A shailah is waiting for its answer; the button opens it. */
    SHAILAH(EntryType.SHAILAH),
}

/** Status colors of the ring and the calendar tints. */
enum class Tone {
    NIDDAH,
    SEVEN_DAYS,
    ONAH,
    PERMITTED,

    /**
     * A shailah asked while permitted waits for its answer and, with
     * [app.fortyseah.engine.rules.SeparationRules.separatedWhileShailahPending] off, the app makes no ruling: neither
     * permitted nor separated.
     */
    PENDING,

    /**
     * A shailah asked while permitted waits for its answer and keeps her separated meanwhile (the booklet, p. 24):
     * the quiet ring of [PENDING] with the word Separated.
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

/** Which rule an onah comes from, for the short reason on the Today screen. */
enum class OnahReason {
    ONAH_BEINONIS,
    HAFLAGAH,
    YOM_HACHODESH,
    VESES_KAVUA,
    OR_ZARUA,
}

/**
 * One line of status under the button. The screen turns each into text in the user's language. Whether she is
 * permitted or separated is not a line: the status word above the button says it, from [Ring.tone].
 */
sealed interface StatusLine {
    /** Separated, Hebrew day [day] of the niddah days. */
    data class Separated(
        val day: Int,
    ) : StatusLine

    data class EarliestHefsek(
        val date: LocalDate,
    ) : StatusLine

    data object HefsekToday : StatusLine

    /** The hefsek must be done by [deadline] today: sunset, or candle lighting before Shabbos or Yom Tov. */
    data class HefsekBy(
        val deadline: Instant,
    ) : StatusLine

    /** "Day n of 7". Never "clean". */
    data class DayOfSeven(
        val day: Int,
    ) : StatusLine

    data class MikvahNight(
        val night: Instant,
    ) : StatusLine

    data object MikvahTonight : StatusLine

    data class AfterNightfall(
        val at: Instant,
    ) : StatusLine

    /** After mikvah night, before a mikvah is entered. */
    data object BeforeMikvah : StatusLine

    /** An onah is in effect now. */
    data class OnahNow(
        val onah: Onah,
    ) : StatusLine

    data class OnahTimes(
        val start: Instant,
        val end: Instant,
        val reason: OnahReason?,
    ) : StatusLine

    /** The next onah begins later today. */
    data class NextOnahToday(
        val onah: Onah,
        val start: Instant,
    ) : StatusLine

    /** The next onah begins on the evening or day of [date], a day or more from now. */
    data class NextOnah(
        val onah: Onah,
        val date: LocalDate,
    ) : StatusLine

    data object ShailahPending : StatusLine

    /** Pregnancy, birth or miscarriage: predictions are paused; ask a rav. */
    data object PredictionsPaused : StatusLine

    /** An onah that needs a bedikah ended with none recorded: separated until one is. */
    data object BedikahNeeded : StatusLine

    /** Mikvah night is on Shabbos or Yom Tov, or after one: today is the day to prepare for it. */
    data class PrepareMikvah(
        val preparation: MikvahPreparation,
    ) : StatusLine

    /** Day [day] of the seven days, 1 or 7, had no bedikah recorded: ask a rav, on the day after it. */
    data class BedikahMissing(
        val day: Int,
    ) : StatusLine

    /** A pattern looks like a veses kavua and waits for her answer, in Settings. */
    data object KavuaSuggested : StatusLine
}

/**
 * The day a line points ahead to, which tapping it opens in the calendar: the hefsek, mikvah night or next onah.
 * Null for a line about how things stand now.
 */
fun StatusLine.day(tz: TimeZone): LocalDate? =
    when (this) {
        is StatusLine.EarliestHefsek -> date

        is StatusLine.HefsekBy -> deadline.toLocalDateTime(tz).date

        is StatusLine.MikvahNight -> night.toLocalDateTime(tz).date

        is StatusLine.AfterNightfall -> at.toLocalDateTime(tz).date

        is StatusLine.NextOnahToday -> start.toLocalDateTime(tz).date

        is StatusLine.NextOnah -> date

        is StatusLine.Separated, StatusLine.HefsekToday, is StatusLine.DayOfSeven, StatusLine.MikvahTonight,
        StatusLine.BeforeMikvah, is StatusLine.OnahNow, is StatusLine.OnahTimes, StatusLine.ShailahPending,
        StatusLine.PredictionsPaused, StatusLine.BedikahNeeded, StatusLine.KavuaSuggested, is StatusLine.PrepareMikvah,
        is StatusLine.BedikahMissing,
        -> null
    }

/** Everything the Today screen shows below the date line. */
data class TodayView(
    val action: Action,
    val ring: Ring,
    /** At most two lines. */
    val lines: List<StatusLine>,
    /** Days left until the next onah, under the word "Permitted"; null when separated or none is due. */
    val permittedDays: Int? = null,
) {
    /** The status word and the glow behind the button: permitted, or separated in the color of why. */
    val tone: Tone get() = ring.tone

    /**
     * The one line for a day card: the first line, or for a shailah asked while permitted, which has no line on
     * Today because the status word says it, that it is pending.
     */
    val dayLine: StatusLine? get() = lines.firstOrNull() ?: StatusLine.ShailahPending.takeIf { tone == Tone.PENDING }
}

/**
 * Turns the engine's [status] at [now] at [place] into the Today screen: the button's action, the ring and up to
 * two status lines. [lastOnahEnd] is when the latest onah before [now] ended, if any, so the green ring counts
 * down from there rather than from the start of the permitted time.
 */
fun todayView(
    status: Status,
    place: Place,
    now: Instant,
    lastOnahEnd: Instant? = null,
): TodayView {
    val tz = place.timeZone
    val today = now.toLocalDateTime(tz).date
    val cycle = status.cycle
    val action =
        when (status.next) {
            is NextEntry.Sighting -> Action.SIGHTING
            is NextEntry.Hefsek -> Action.HEFSEK
            is NextEntry.Mikvah -> Action.MIKVAH
            is NextEntry.Shailah -> Action.SHAILAH
        }

    var ring: Ring
    var permittedDays: Int? = null
    val lines = mutableListOf<StatusLine>()
    when (status.kind) {
        PeriodKind.NIDDAH -> {
            val day = status.niddahDay ?: 1
            val segments = cycle?.let { hefsekSegments(it) } ?: DEFAULT_NIDDAH_SEGMENTS
            ring = Ring.Segments(Tone.NIDDAH, segments, day.coerceIn(0, segments))
            val next = status.next as? NextEntry.Hefsek
            if (next?.deadlineToday != null) {
                lines += StatusLine.HefsekToday
                lines += StatusLine.HefsekBy(next.deadlineToday!!)
            } else {
                lines += StatusLine.Separated(day)
                next?.let { lines += StatusLine.EarliestHefsek(it.earliestDate) }
            }
        }

        PeriodKind.SEVEN_DAYS -> {
            val day = status.sevenDaysDay ?: 1
            ring = Ring.Segments(Tone.SEVEN_DAYS, SEVEN, day.coerceIn(0, SEVEN))
            lines += mikvahLines(cycle?.mikvahNight, tz, today, StatusLine.DayOfSeven(day))
        }

        PeriodKind.BEFORE_MIKVAH -> {
            ring = Ring.Segments(Tone.SEVEN_DAYS, SEVEN, SEVEN)
            lines += mikvahLines(cycle?.mikvahNight, tz, today, StatusLine.BeforeMikvah)
        }

        PeriodKind.PERMITTED -> {
            val onah = status.onah
            val next = status.nextOnah
            val shailah = status.next as? NextEntry.Shailah
            when {
                onah != null -> {
                    ring = Ring.Solid(Tone.ONAH)
                    lines += StatusLine.OnahNow(onah.slot.onah)
                    lines += StatusLine.OnahTimes(onah.start, onah.end, mainReason(onah))
                }

                status.bedikahNeeded?.bedikah == BedikahOnOnah.REQUIRED -> {
                    ring = Ring.Solid(Tone.ONAH)
                    lines += StatusLine.BedikahNeeded
                }

                shailah != null -> {
                    // Separated until the rav answers, or, by the settings, no ruling while the answer is awaited.
                    ring = Ring.Solid(if (shailah.separates) Tone.SHAILAH_HELD else Tone.PENDING)
                }

                status.vestosPaused || next == null -> {
                    ring = Ring.Countdown(1f)
                    if (status.vestosPaused) lines += StatusLine.PredictionsPaused
                }

                else -> {
                    val from = listOfNotNull(status.period.start, lastOnahEnd).max()
                    ring = Ring.Countdown(fractionRemaining(from, next.start, now))
                    val startDate = next.start.toLocalDateTime(tz).date
                    val days = today.daysUntil(startDate)
                    if (days <= 0) {
                        lines += StatusLine.NextOnahToday(next.slot.onah, next.start)
                    } else {
                        permittedDays = days
                        lines += StatusLine.NextOnah(next.slot.onah, startDate)
                    }
                }
            }
        }
    }

    /** Keeps the first line and shows [line] second, in place of any detail line. */
    fun second(line: StatusLine) {
        if (lines.size > 1) lines.subList(1, lines.size).clear()
        lines += line
    }
    if (status.kind == PeriodKind.PERMITTED && status.kavuaSuggestions.isNotEmpty()) {
        // Her answer is needed before the onahs can be right.
        second(StatusLine.KavuaSuggested)
    }
    // The pending shailah matters more than the detail line, unless the neutral status word already says it; then,
    // before candle lighting, preparing for mikvah night; then, the day after it, a day of the seven with no bedikah.
    val preparation = cycle?.preparationOn(today)
    val missing = status.missingBedikahDay
    when {
        action == Action.SHAILAH -> if (ring.tone != Tone.PENDING) second(StatusLine.ShailahPending)
        preparation != null -> second(preparation)
        missing != null -> second(StatusLine.BedikahMissing(missing))
    }
    return TodayView(action, ring, lines.take(MAX_LINES), permittedDays)
}

/**
 * The line to prepare on [date] for a mikvah night on Shabbos or Yom Tov or after one, unless a sighting ended the
 * cycle.
 */
fun Cycle.preparationOn(date: LocalDate): StatusLine.PrepareMikvah? =
    preparation?.takeIf { it.date == date && !endedBySighting }?.let(StatusLine::PrepareMikvah)

/** "Mikvah tonight" with its time on the day of mikvah [night]; before that, [otherwise] and when the night is. */
private fun mikvahLines(
    night: Instant?,
    tz: TimeZone,
    today: LocalDate,
    otherwise: StatusLine,
): List<StatusLine> =
    when {
        night == null -> listOf(otherwise)
        night.toLocalDateTime(tz).date == today -> listOf(StatusLine.MikvahTonight, StatusLine.AfterNightfall(night))
        else -> listOf(otherwise, StatusLine.MikvahNight(night))
    }

/** Segments in the niddah ring: one per day from the sighting's day to the earliest hefsek day. */
internal fun hefsekSegments(cycle: Cycle): Int =
    (cycle.startSlot.dayDate.daysUntil(cycle.earliestHefsekDate) + 1).coerceIn(1, MAX_NIDDAH_SEGMENTS)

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

/** The reason to name on the Today screen: a fixed veses first, then the others in the order a rav lists them. */
internal fun mainReason(onah: VesesOnah): OnahReason? =
    onah.reasons.map { kindOf(it) }.minByOrNull { REASON_ORDER.indexOf(it) }

private fun kindOf(reason: Reason): OnahReason =
    when (reason) {
        is Reason.OnahBeinonis -> OnahReason.ONAH_BEINONIS

        is Reason.Haflagah -> OnahReason.HAFLAGAH

        is Reason.YomHachodesh -> OnahReason.YOM_HACHODESH

        is Reason.KavuaHaflagah, is Reason.KavuaHachodesh, is Reason.Kavua -> OnahReason.VESES_KAVUA

        is Reason.OrZarua -> OnahReason.OR_ZARUA

        // Periods' reasons never name an onah.
        is Reason.FromEntry, is Reason.SevenDaysEnded, Reason.NoEntries -> OnahReason.ONAH_BEINONIS
    }

private val REASON_ORDER =
    listOf(
        OnahReason.VESES_KAVUA,
        OnahReason.ONAH_BEINONIS,
        OnahReason.HAFLAGAH,
        OnahReason.YOM_HACHODESH,
        OnahReason.OR_ZARUA,
    )

private const val SEVEN = 7
private const val DEFAULT_NIDDAH_SEGMENTS = 5
private const val MAX_NIDDAH_SEGMENTS = 14
private const val MAX_LINES = 2
