package app.fortyseah.ui.model

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.BedikahOnOnah
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.FlagKind
import app.fortyseah.engine.rules.MikvahPreparation
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.VesesOnah
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.dayNumberOn
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.reason_bedikah_onah
import app.fortyseah.ui.res.reason_haflagah
import app.fortyseah.ui.res.reason_onah_beinonis
import app.fortyseah.ui.res.reason_or_zarua
import app.fortyseah.ui.res.reason_veses_kavua
import app.fortyseah.ui.res.reason_yom_hachodesh
import app.fortyseah.ui.res.status_caution_bein_hashmashos
import app.fortyseah.ui.res.status_caution_day_31_on_mikvah_night
import app.fortyseah.ui.res.status_caution_hefsek_again
import app.fortyseah.ui.res.status_caution_hefsek_late
import app.fortyseah.ui.res.status_caution_hefsek_too_early
import app.fortyseah.ui.res.status_caution_mikvah_early
import app.fortyseah.ui.res.status_caution_missing_entries
import app.fortyseah.ui.res.status_caution_moved_for_onah
import app.fortyseah.ui.res.status_caution_moved_onto_day_31
import app.fortyseah.ui.res.status_caution_onah_on_mikvah_night
import app.fortyseah.ui.res.status_caution_or_zarua_bedikah
import app.fortyseah.ui.res.status_caution_tisha_bav_on_mikvah_night
import app.fortyseah.ui.res.status_caution_vest_on_mikvah_night
import app.fortyseah.ui.res.status_caution_vest_on_mikvah_night_ask_rav
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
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
 * An engine flag of the period in progress that Today names, most needing a rav first, with its flags and text;
 * [together] when it needs all its flags at once.
 */
enum class Caution(
    val text: StringResource,
    vararg val flags: FlagKind,
    val together: Boolean = false,
) {
    MIKVAH_EARLY(Res.string.status_caution_mikvah_early, FlagKind.MIKVAH_EARLY),
    HEFSEK_AGAIN(Res.string.status_caution_hefsek_again, FlagKind.HEFSEK_AGAIN),
    HEFSEK_LATE(
        Res.string.status_caution_hefsek_late,
        FlagKind.HEFSEK_AFTER_DEADLINE,
        FlagKind.HEFSEK_AFTER_CANDLE_LIGHTING,
    ),
    MOVED_ONTO_DAY_31(
        Res.string.status_caution_moved_onto_day_31,
        FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH,
        FlagKind.DAY_31_ON_MIKVAH_NIGHT,
        together = true,
    ),
    DAY_31_ON_MIKVAH_NIGHT(Res.string.status_caution_day_31_on_mikvah_night, FlagKind.DAY_31_ON_MIKVAH_NIGHT),
    ONAH_ON_MIKVAH_NIGHT(Res.string.status_caution_onah_on_mikvah_night, FlagKind.ONAH_ON_MIKVAH_NIGHT),
    OR_ZARUA_BEDIKAH(Res.string.status_caution_or_zarua_bedikah, FlagKind.OR_ZARUA_ON_MIKVAH_NIGHT_BEDIKAH),
    VEST_ON_MIKVAH_NIGHT(Res.string.status_caution_vest_on_mikvah_night, FlagKind.VEST_ON_MIKVAH_NIGHT),
    VEST_ON_MIKVAH_NIGHT_ASK_RAV(
        Res.string.status_caution_vest_on_mikvah_night_ask_rav,
        FlagKind.VEST_ON_MIKVAH_NIGHT_ASK_RAV,
    ),
    TISHA_BAV_ON_MIKVAH_NIGHT(Res.string.status_caution_tisha_bav_on_mikvah_night, FlagKind.TISHA_BAV_ON_MIKVAH_NIGHT),
    MOVED_FOR_ONAH(Res.string.status_caution_moved_for_onah, FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH),
    HEFSEK_TOO_EARLY(Res.string.status_caution_hefsek_too_early, FlagKind.HEFSEK_TOO_EARLY),
    BEIN_HASHMASHOS(Res.string.status_caution_bein_hashmashos, FlagKind.BEIN_HASHMASHOS_SIGHTING),
    MISSING_ENTRIES(Res.string.status_caution_missing_entries, FlagKind.MISSING_ENTRIES),
    ;

    companion object {
        /** The first caution, in this order, that [flags] call for. */
        fun of(flags: List<Flag>): Caution? {
            val kinds = flags.map { it.kind }
            return entries.firstOrNull { c ->
                if (c.together) c.flags.all(kinds::contains) else c.flags.any(kinds::contains)
            }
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
     * A shailah asked while permitted waits for its answer and keeps her separated meanwhile (the booklet, p. 24):
     * a quiet ring with the word Apart.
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
enum class OnahReason(
    val text: StringResource,
) {
    VESES_KAVUA(Res.string.reason_veses_kavua),
    ONAH_BEINONIS(Res.string.reason_onah_beinonis),
    HAFLAGAH(Res.string.reason_haflagah),
    YOM_HACHODESH(Res.string.reason_yom_hachodesh),
    OR_ZARUA(Res.string.reason_or_zarua),
    BEDIKAH_ONAH(Res.string.reason_bedikah_onah),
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

    /** After the hefsek, until day 1 begins at sunset. */
    data object SevenDaysBegin : StatusLine

    /** Day [day] of the seven clean days, from the sunset that begins day 1 until nightfall after day 7. */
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

    /** A pattern looks like a vest kavua and waits for her answer, in Settings. */
    data object KavuaSuggested : StatusLine

    /** Something in the entries of this period she may need to fix or ask about. */
    data class Cautioned(
        val caution: Caution,
    ) : StatusLine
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

        is StatusLine.Separated, StatusLine.HefsekToday, StatusLine.SevenDaysBegin, is StatusLine.DayOfSeven,
        StatusLine.MikvahTonight,
        StatusLine.BeforeMikvah, is StatusLine.OnahNow, is StatusLine.OnahTimes, StatusLine.ShailahPending,
        StatusLine.PredictionsPaused, StatusLine.BedikahNeeded, StatusLine.KavuaSuggested, is StatusLine.PrepareMikvah,
        is StatusLine.BedikahMissing, is StatusLine.Cautioned,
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
    /** Where things stand, before a note took its place: the day card's line. */
    val standing: StatusLine? = lines.firstOrNull(),
) {
    /** The status word and the glow behind the button: permitted, or separated in the color of why. */
    val tone: Tone get() = ring.tone
}

/**
 * [lastOnahEnd] lets the green ring count down from the latest onah's end rather than the start of the permitted
 * time.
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
                next?.let { lines += StatusLine.EarliestHefsek(it.nextDate) }
            }
        }

        PeriodKind.SEVEN_DAYS -> {
            val day = status.sevenDaysDay
            ring = Ring.Segments(Tone.SEVEN_DAYS, SEVEN, (day ?: SEVEN).coerceIn(0, SEVEN))
            val count =
                when (day) {
                    null -> StatusLine.BeforeMikvah
                    0 -> StatusLine.SevenDaysBegin
                    else -> StatusLine.DayOfSeven(day)
                }
            lines += mikvahLines(cycle?.mikvahNight, tz, today, count)
        }

        PeriodKind.BEFORE_MIKVAH -> {
            ring = Ring.Segments(Tone.SEVEN_DAYS, SEVEN, SEVEN)
            lines += mikvahLines(cycle?.mikvahNight, tz, today, StatusLine.BeforeMikvah)
        }

        PeriodKind.PERMITTED -> {
            val onah = status.onah
            val next = status.nextOnah
            val shailah = status.pendingShailah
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
                    // Separated until the rav answers.
                    ring = Ring.Solid(Tone.SHAILAH_HELD)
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

    val standing = lines.firstOrNull()

    /** Shows [line] in place of the detail line, or of the first line when the detail is today's deadline or time. */
    fun second(line: StatusLine) {
        val detail = lines.getOrNull(1)
        if (detail is StatusLine.HefsekBy || detail is StatusLine.AfterNightfall) {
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
    // The pending shailah; before candle lighting, preparing for mikvah night; the day after it, a day of the seven
    // with no bedikah; else something to ask about.
    val caution = Caution.of(status.warnings)
    val preparation = cycle?.preparationOn(today)
    val missing = status.missingBedikahDay
    when {
        status.pendingShailah != null -> {
            second(StatusLine.ShailahPending)
        }

        preparation != null -> {
            second(preparation)
        }

        missing != null -> {
            second(StatusLine.BedikahMissing(missing))
        }

        caution != null -> {
            second(StatusLine.Cautioned(caution))
        }
    }
    return TodayView(action, ring, lines.take(MAX_LINES), permittedDays, standing)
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
    cycle.firstDay
        .dayNumberOn(cycle.earliestHefsekDate)
        .coerceIn(1, MAX_NIDDAH_SEGMENTS)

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

/** The reason to name on the Today screen, the first of [OnahReason]'s order. */
internal fun mainReason(onah: VesesOnah): OnahReason? = onah.reasons.minOfOrNull { kindOf(it) }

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

private const val SEVEN = 7
private const val DEFAULT_NIDDAH_SEGMENTS = 5
private const val MAX_NIDDAH_SEGMENTS = 14
private const val MAX_LINES = 2
