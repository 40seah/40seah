package app.fortyseah.ui.model

import app.fortyseah.calendar.ui.model.MonthGrid
import app.fortyseah.calendar.ui.model.spanGrid
import app.fortyseah.design.model.Palette
import app.fortyseah.engine.facts.DayTints
import app.fortyseah.engine.facts.Shade
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.calendar_key_niddah
import app.fortyseah.ui.res.calendar_key_onah
import app.fortyseah.ui.res.calendar_key_seven_days
import app.fortyseah.ui.res.status_awaiting_hefsek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

/**
 * The light tints of the calendar, in the order they happen, each a shade of the color of an entry or of an onah,
 * with its name in the calendar's key.
 */
enum class Tint(
    private val by: SeparatedBy,
    val keyName: StringResource,
    private val inColors: (StatusColors) -> Int,
    private val outlineInColors: ((StatusColors) -> Int)? = null,
) {
    NIDDAH(SeparatedBy.NIDDAH, Res.string.calendar_key_niddah, StatusColors::niddahTint),
    AWAITING_HEFSEK(
        SeparatedBy.AWAITING_HEFSEK,
        Res.string.status_awaiting_hefsek,
        StatusColors::awaitingHefsekTint,
        StatusColors::awaitingHefsekOutline,
    ),
    SEVEN_DAYS(SeparatedBy.SEVEN_DAYS, Res.string.calendar_key_seven_days, StatusColors::sevenDaysTint),
    ONAH(SeparatedBy.ONAH, Res.string.calendar_key_onah, StatusColors::onahTint),
    ;

    fun rgb(p: Palette): Int = inColors(p.status)

    /** The line around a tint too pale to show without one; null for the rest. */
    fun outline(p: Palette): Int? = outlineInColors?.invoke(p.status)

    companion object {
        /** The tint of a stretch separated [by] that; none for a pending shailah, which is hatched instead. */
        fun of(by: SeparatedBy): Tint? = entries.firstOrNull { it.by == by }
    }
}

/** A shade's colour and key: a shailah's wait is hatched, never a shade. */
val Shade.tint: Tint get() = checkNotNull(Tint.of(by)) { "A shailah is hatched, not tinted" }

/** Whether a tint's band is rounded where it starts and where it ends, in the reading direction. */
data class BandEnds(
    val start: Boolean,
    val end: Boolean,
)

/**
 * How the band of [shade], one of a square's [shades], ends: rounded where its stretch begins or stops inside the
 * day and at the edge of the week, square where it runs on into the next day or meets another tint.
 */
fun bandEnds(
    shades: List<Shade>,
    shade: Shade,
    weekStart: Boolean,
    weekEnd: Boolean,
): BandEnds {
    fun meets(
        a: Float,
        b: Float,
    ) = kotlin.math.abs(a - b) < SAME_MOMENT
    return BandEnds(
        start =
            if (shade.start <
                SAME_MOMENT
            ) {
                weekStart
            } else {
                shades.none { it !== shade && meets(it.end, shade.start) }
            },
        end =
            if (shade.end > 1 - SAME_MOMENT) {
                weekEnd
            } else {
                shades.none {
                    it !== shade &&
                        meets(
                            it.start,
                            shade.end,
                        )
                }
            },
    )
}

/** Two shades closer than this share of a day (under two minutes) touch. */
private const val SAME_MOMENT = 0.001f

/** The month running over [days] as the calendar draws it, by what [snapshot] says of each day. */
fun tintedGrid(
    days: ClosedRange<LocalDate>,
    snapshot: Snapshot,
): MonthGrid<DayTints> =
    spanGrid(days, snapshot.dayInProgress, snapshot::calendarDay, snapshot::restTime, snapshot::tints)
