package app.fortyseah.ui.today

import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.parts.Chip
import app.fortyseah.design.parts.ChipsBlock
import app.fortyseah.design.parts.ChoiceDialog
import app.fortyseah.design.parts.Section
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.color
import app.fortyseah.engine.rules.BedikahAfterSunset
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.SeparationRules
import app.fortyseah.ui.entry.ShailahPill
import app.fortyseah.ui.model.BedikahDay
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.model.status
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.bedikah_after_sunset
import app.fortyseah.ui.res.bedikah_week
import app.fortyseah.ui.res.bedikah_week_day
import app.fortyseah.ui.res.entry_today
import app.fortyseah.ui.res.missing_bedikah_checked
import app.fortyseah.ui.res.missing_bedikah_missed
import app.fortyseah.ui.res.missing_bedikah_moves
import app.fortyseah.ui.res.missing_bedikah_note
import app.fortyseah.ui.res.missing_bedikah_recount
import app.fortyseah.ui.res.missing_bedikah_recount_by_other_days
import app.fortyseah.ui.res.missing_bedikah_title
import app.fortyseah.ui.settings.textNamed
import app.fortyseah.ui.text.slotName
import app.fortyseah.ui.text.textInPlace
import app.fortyseah.ui.text.typeName
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * One bedikah as a chip: open, checked off (filled, with its time and city), or held by a shailah about it. Today and
 * the week page both use it, so a tick looks the same wherever it is.
 */
@Composable
fun BedikahChip(
    tick: BedikahTick,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Chip(
        text = dateLineText(listOfNotNull(slotName(tick), tickValue(tick))),
        onClick = onClick,
        filled = tick.state == TickState.DONE,
        tint = color(p.status.shailah),
        onTint = color(p.status.onShailah),
        icon =
            when (tick.state) {
                TickState.OPEN -> LineIcon.OPEN
                TickState.DONE -> LineIcon.CHECK
                TickState.QUESTION -> LineIcon.QUESTION
            },
    )
}

/**
 * Where a tick stands, beside its name: the time it was checked off, with "after sunset" when that was too late for
 * it to count, and its city; "Shailah" while one holds it; else null.
 */
@Composable
fun tickValue(tick: BedikahTick): String? {
    val entry = tick.entry ?: return null
    return when (tick.state) {
        TickState.OPEN -> {
            null
        }

        TickState.DONE -> {
            val time = timeText(entry.at, entry.place.timeZone)
            val early = tick.fact?.timing?.tooEarly
            val text =
                when {
                    tick.fact?.timing?.tooLate == true -> {
                        stringResource(Res.string.bedikah_after_sunset, time)
                    }

                    early != null -> {
                        stringResource(textNamed("bedikah_before_${early.name.lowercase()}"), time)
                    }

                    else -> {
                        time
                    }
                }
            textInPlace(text, entry.place)
        }

        TickState.QUESTION -> {
            typeName(EntryType.SHAILAH)
        }
    }
}

/**
 * The week page (spec, "Check-off screens"): each day of the seven days so far with its bedikos, to fill in a
 * missed one or fix one, and on each day a Shailah chip to ask about one that is not clear.
 */
@Composable
fun BedikahWeekScreen(
    days: List<BedikahDay>,
    onTick: (LocalDate, BedikahTick) -> Unit,
    onAsk: (BedikahDay) -> Unit,
    onBack: () -> Unit,
) {
    CardPage(stringResource(Res.string.bedikah_week), onBack) {
        Section(null) {
            days.asReversed().forEach { day ->
                // The latest day comes first.
                val date = if (day.isToday) stringResource(Res.string.entry_today) else shortDateText(day.date)
                ChipsBlock(
                    stringResource(Res.string.bedikah_week_day, day.number.toString(), date),
                    choices = false,
                ) {
                    day.ticks.forEach { tick -> BedikahChip(tick) { onTick(day.date, tick) } }
                    // Not sure about one of the day's bedikos: a shailah about it.
                    ShailahPill(typeName(EntryType.SHAILAH), { onAsk(day) }, icon = LineIcon.QUESTION)
                }
            }
        }
    }
}

/**
 * Asks whether she checked on a day of the seven days with no bedikah recorded; null when she does not answer. Its
 * note says when a bedikah counts and what a missed one does, by [rules].
 */
@Composable
fun MissingBedikahDialog(
    missing: MissingBedikah,
    rules: SeparationRules,
    onDone: (Boolean?) -> Unit,
) = ChoiceDialog<Boolean?>(
    stringResource(Res.string.missing_bedikah_title, missing.day),
    listOf(
        true to stringResource(Res.string.missing_bedikah_checked),
        false to stringResource(Res.string.missing_bedikah_missed),
    ),
    null,
    note =
        listOfNotNull(
            stringResource(Res.string.missing_bedikah_note),
            stringResource(textNamed("missing_bedikah_from_${rules.bedikahFrom.name.lowercase()}")),
            rules.bedikahAfterSunset
                .takeUnless { it == BedikahAfterSunset.TOO_LATE }
                ?.let { stringResource(textNamed("missing_bedikah_${it.name.lowercase()}")) },
            stringResource(
                when {
                    !missing.startsAgain -> Res.string.missing_bedikah_moves
                    missing.byOtherDays -> Res.string.missing_bedikah_recount_by_other_days
                    else -> Res.string.missing_bedikah_recount
                },
            ),
        ).joinToString(" "),
    onDone = onDone,
)
